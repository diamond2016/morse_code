## Decode Morse from an audio file
*Attached to GitHub issue #3.*

This document describes the audio-to-text pipeline currently implemented in the backend and records the remaining controller work. The caller supplies the CW tone frequency; automatic frequency detection is not implemented.

The pipeline is:

1. **Preprocess the source audio:** Run the bundled FFmpeg executable to bandpass around the supplied tone frequency, apply a compand noise gate, and write mono 16-bit PCM WAV at 8 kHz.
2. **Detect the tone envelope:** Validate the cleaned WAV format and calculate RMS for each complete, non-overlapping 10 ms window. Adaptive hysteresis converts those values into tone (`1`) and silence (`0`) states.
3. **Segment and decode:** Convert state runs to a Morse string with the current run-length heuristics, then pass it to `MorseService.decode(...)` to produce text and skipped tokens.

The frequency filtering and envelope detection are intentionally separate: FFmpeg handles source-format conversion and filtering, while Java handles PCM inspection and Morse timing.

---

### Integration with the App's Tech Stack (JAVE2 & Spring Boot)

The backend uses **Spring Boot**, **Java 25**, and JAVE2 (`ws.schild:jave-core` plus the platform-specific native binary dependency) to locate the bundled FFmpeg executable.

Following the architectural division of labor:
- **FFmpeg (invoked directly):** Decodes supported source formats and converts them to the cleaned PCM WAV. JAVE2 4.x cannot express the custom `-af` chain through its `Encoder` API, so `MorseAudioPreprocessorImpl` locates the bundled executable and starts it using `ProcessBuilder` with an argument list (no shell).
- **Pure Java:** `MorseEnvelopeDetectorImpl` validates and reads the WAV, while `MorseAudioDecoderServiceImpl` segments the binary states and delegates Morse-text decoding to `MorseService`.

---

### Current implementation

#### Step 1: Filter & Standardize Audio (direct FFmpeg)

> **Implementation detail:** JAVE2 4.x no longer exposes an API to attach arbitrary audio filters.
> `AudioAttributes` only ever maps the built-in volume control onto FFmpeg's `-af` option, and
> the `AudioFilter` helper used by older JAVE2 releases has been removed. The `Encoder` hardcodes
> `-af` to the volume filter, so a custom bandpass/compand chain cannot be expressed through it.
> The implementation therefore locates the FFmpeg executable bundled with
> `jave-nativebin-linux64` (via `ws.schild.jave.process.ffmpeg.DefaultFFMPEGLocator`) and drives it
> directly through `ProcessBuilder`.

In one pass, FFmpeg performs:
1. **Downmix & Resample:** Convert to 1 channel (mono) at `8000 Hz` (sufficient for ~600 Hz CW tones and makes Java buffer iteration 2x faster than 16 kHz).
2. **Narrow Bandpass Filtering:** Apply cascaded bandpass filters centered on `targetFreqHz` with width `100 Hz`.
3. **Hard Noise Gate (Compand):** Crush background static below threshold while keeping clear beeps.
4. **Uncompressed PCM Output:** Export as 16-bit little-endian WAV (`pcm_s16le`).

```java
package it.diamondnet.morse_code.core.audio.impl;

import it.diamondnet.morse_code.core.audio.MorseAudioPreprocessor;
import it.diamondnet.morse_code.core.exception.MorseException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import ws.schild.jave.process.ffmpeg.DefaultFFMPEGLocator;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Default {@link MorseAudioPreprocessor} that isolates the Morse CW tone from noisy source audio
 * in a single FFmpeg pass.
 *
 * <p>JAVE2 4.x no longer exposes an API to attach arbitrary audio filters. This implementation
 * therefore locates the FFmpeg executable bundled with {@code jave-nativebin} and drives it
 * directly, which is the only way to apply the cascaded bandpass plus compand noise-gate chain
 * required before the pure-Java envelope detector runs.
 *
 * @see MorseAudioPreprocessor
 * @see PcmReader
 */
@Slf4j
@Component
public class MorseAudioPreprocessorImpl implements MorseAudioPreprocessor {

    /** Output sampling rate in Hz for the cleaned PCM WAV. */
    static final int TARGET_SAMPLING_RATE_HZ = 8000;

    /** Bandwidth in Hz of each cascaded bandpass stage. */
    static final int BANDPASS_WIDTH_HZ = 100;

    /** Channel count of the cleaned output (mono). */
    static final int MONO_CHANNELS = 1;

    @Override
    public void cleanAudio(File source, File targetWav, int targetFreqHz) {
        if (targetFreqHz <= 0) {
            throw new IllegalArgumentException("targetFreqHz must be positive, was: " + targetFreqHz);
        }
        if (source == null || !source.isFile()) {
            throw new IllegalArgumentException("Source audio file does not exist: " + source);
        }

        String ffmpeg = new DefaultFFMPEGLocator().getExecutablePath();

        List<String> command = new ArrayList<>();
        command.add(ffmpeg);
        command.add("-y");
        command.add("-i");
        command.add(source.getAbsolutePath());
        command.add("-af");
        command.add(buildFilterChain(targetFreqHz));
        command.add("-ac");
        command.add(String.valueOf(MONO_CHANNELS));
        command.add("-ar");
        command.add(String.valueOf(TARGET_SAMPLING_RATE_HZ));
        command.add("-codec:a");
        command.add("pcm_s16le");
        command.add(targetWav.getAbsolutePath());

        int exitCode = runFfmpeg(command);

        if (exitCode != 0 || !targetWav.isFile() || targetWav.length() == 0L) {
            throw new MorseException("FFmpeg failed to clean the audio file", HttpStatus.INTERNAL_SERVER_ERROR);
        }

        log.debug("Cleaned audio written to {} (FFmpeg exit {})", targetWav.getAbsolutePath(), exitCode);
    }

    /**
     * Builds the FFmpeg filter graph: two cascaded bandpasses around the target tone followed by a
     * compand noise gate. The pipe characters inside the compand points are escaped so FFmpeg does
     * not read them as parallel filtergraph branches.
     *
     * @param targetFreqHz the center frequency of the Morse tone in Hz (positive)
     * @return the FFmpeg {@code -af} filter graph string
     */
    private static String buildFilterChain(int targetFreqHz) {
        return String.format(
                "bandpass=f=%d:w=%d,bandpass=f=%d:w=%d,"
                        + "compand=attacks=0:decays=0.01:points=-80/-90\\|-30.1/-90\\|-30/-10\\|0/0",
                targetFreqHz, BANDPASS_WIDTH_HZ, targetFreqHz, BANDPASS_WIDTH_HZ);
    }

    /**
     * Launches FFmpeg with the given argument list, captures the combined output, and returns the
     * process exit code.
     *
     * @param command the full FFmpeg invocation, including the executable as the first element
     * @return the process exit code
     * @throws MorseException if FFmpeg cannot be launched, is interrupted, or the filesystem rejects
     *                        the request
     */
    private int runFfmpeg(List<String> command) {
        ProcessBuilder builder = new ProcessBuilder(command);
        builder.redirectErrorStream(true);

        Process process;
        try {
            process = builder.start();
        } catch (IOException ex) {
            throw new MorseException("Failed to launch FFmpeg: " + ex.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }

        String output;
        try {
            output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new MorseException("Failed to read FFmpeg output: " + ex.getMessage(),
                    HttpStatus.INTERNAL_SERVER_ERROR);
        }

        int exitCode;
        try {
            exitCode = process.waitFor();
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new MorseException("FFmpeg execution was interrupted", HttpStatus.INTERNAL_SERVER_ERROR);
        }

        if (output != null && !output.isEmpty()) {
            log.debug("FFmpeg finished with exit code {}:\n{}", exitCode, output);
        }

        return exitCode;
    }
}
```

> **Filter-graph escaping note:** the `|` inside the compand `points` must be written as `\|`.
> FFmpeg treats an unescaped `|` as a filtergraph input separator, which would split the graph
> into parallel branches instead of listing amplitude points. Because `ProcessBuilder` receives
> the arguments as a list (no shell), no additional shell escaping is required.

#### Step 2: Envelope detection and segmentation in Java

`MorseEnvelopeDetector` is the contract in `core.audio`; `MorseEnvelopeDetectorImpl` is its single
Spring component implementation. It accepts Step 1's signed, little-endian, mono 16-bit PCM WAV at
8 kHz. A sample rate, frame rate, channel count, bit depth, frame size, or byte-order mismatch
raises `MorseException` rather than returning an invalid envelope.

The detector computes RMS over full, non-overlapping 80-sample windows (10 ms at 8 kHz); trailing
partial windows are discarded. The loudest window is the reference level. The rising threshold is
20% of that level and the falling threshold is 8%, providing hysteresis. An all-zero recording
produces only silence states; a recording shorter than one full window produces an empty list.

`MorseAudioDecoderServiceImpl` collapses those states into runs. Its current heuristics estimate one
timing unit from the shortest tone run of at least three windows, classify a tone run of at least
two units as a dash, and use silence runs of at least two or four units as letter or word separators.
These are the implementation's current thresholds, not a complete or exact ITU timing decoder.
An empty envelope becomes an empty Morse string. The service passes the resulting string to
`MorseService.decode(...)`, which returns a `DecodeResult` containing decoded text and skipped tokens.

```java
package it.diamondnet.morse_code.core.audio;

import it.diamondnet.morse_code.core.exception.MorseException;

import java.io.File;
import java.util.List;

/** Extracts a binary tone envelope from the cleaned audio produced by Step 1. */
public interface MorseEnvelopeDetector {
    /**
     * Reads a cleaned WAV file and returns its binary tone envelope.
     *
     * @param wavFile the cleaned 8 kHz mono 16-bit PCM WAV file
     * @return ordered states, where 1 indicates tone and 0 indicates silence
     * @throws MorseException if the file is missing, unreadable, unsupported, or has an unexpected format
     */
    List<Integer> analyze(File wavFile);
}
```

```java
package it.diamondnet.morse_code.core.audio.impl;

import it.diamondnet.morse_code.core.audio.MorseAudioPreprocessor;
import it.diamondnet.morse_code.core.audio.MorseEnvelopeDetector;
import it.diamondnet.morse_code.core.audio.PcmReader;
import it.diamondnet.morse_code.core.exception.MorseException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.UnsupportedAudioFileException;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Converts a cleaned 8&nbsp;kHz mono 16-bit PCM WAV into a binary envelope (0 = silence, 1 = tone).
 *
 * <p>The detector reuses {@link PcmReader} for PCM decoding and RMS calculation, verifies that the
 * WAV matches the format produced by Step 1, and applies a Schmitt-style hysteresis so the 0/1
 * boundary does not chatter around the noise floor. The detector is a stateless Spring component
 * and its thresholds can be tuned without touching global state.</p>
 *
 * @see PcmReader
 * @see MorseAudioPreprocessor
 */
@Slf4j
@Component
public class MorseEnvelopeDetectorImpl implements MorseEnvelopeDetector {

    /** Expected sample rate of the cleaned WAV, matching Step 1's {@code -ar 8000}. */
    private static final int EXPECTED_RATE = 8000;

    /** Expected channel count of the cleaned WAV (mono). */
    private static final int EXPECTED_CHANNELS = 1;

    /** Expected bits per sample of the cleaned WAV (16-bit PCM). */
    private static final int EXPECTED_BITS = 16;

    /** Expected PCM frame size in bytes for mono 16-bit audio. */
    private static final int EXPECTED_FRAME_SIZE = 2;

    /** Window length in samples for the RMS energy estimate (10&nbsp;ms at 8&nbsp,kHz). */
    private static final int WINDOW_SAMPLES = 80;

    /** Rise threshold as a fraction of the reference level at which silence becomes a tone. */
    private static final double RISE_FRACTION = 0.20;

    /** Fall threshold as a fraction of the reference level at which a tone becomes silence. */
    private static final double FALL_FRACTION = 0.08;

    /**
     * Reads the WAV file, verifies it is 16-bit mono 8&nbsp,kHz PCM, and returns the binary
     * envelope, one state per 10&nbsp,ms window.
     *
     * <p>An adaptive Schmitt threshold is derived from the loudest window, and hysteresis prevents
     * boundary chatter. A zero-energy file produces only silence states.</p>
     *
     * @param wavFile the cleaned WAV produced by Step 1 (must exist and be readable)
     * @return a list of {@code 0}/{@code 1} states; the list may be empty for sub-window files
     * @throws MorseException if the file is missing, unreadable, or not the expected PCM format
     */
    @Override
    public List<Integer> analyze(File wavFile) {
        if (wavFile == null || !wavFile.isFile()) {
            throw new MorseException("Cleaned WAV file does not exist: " + wavFile,
                    HttpStatus.INTERNAL_SERVER_ERROR);
        }

        short[] samples;
        try (AudioInputStream ais = AudioSystem.getAudioInputStream(wavFile)) {
            verifyFormat(ais.getFormat());
            samples = PcmReader.decode(ais.readAllBytes());
        } catch (UnsupportedAudioFileException ex) {
            throw new MorseException("Unsupported WAV file: " + ex.getMessage(),
                    HttpStatus.INTERNAL_SERVER_ERROR);
        } catch (IOException ex) {
            throw new MorseException("Failed to read cleaned WAV: " + ex.getMessage(),
                    HttpStatus.INTERNAL_SERVER_ERROR);
        }

        double[] rms = rmsEnvelope(samples);
        double reference = loudestRms(rms);
        double rise = reference * RISE_FRACTION;
        double fall = reference * FALL_FRACTION;

        List<Integer> states = new ArrayList<>();
        boolean tone = false;
        for (int idx = 0; idx < rms.length; idx++) {
            double energy = rms[idx];
            if (!tone && reference > 0.0 && energy >= rise) {
                tone = true;
            } else if (tone && energy <= fall) {
                tone = false;
            }
            states.add(tone ? 1 : 0);
        }
        log.debug("Envelope produced {} states from {} samples", states.size(), samples.length);
        return states;
    }

    /**
     * Computes one RMS energy value per full window, reusing {@link PcmReader#calculateRms}.
     *
     * @param samples the decoded little-endian 16-bit samples
     * @return one RMS value per complete window, dropping any trailing partial window
     */
    private double[] rmsEnvelope(short[] samples) {
        int windows = samples.length / WINDOW_SAMPLES;
        double[] rms = new double[windows];
        for (int i = 0; i < windows; i++) {
            rms[i] = PcmReader.calculateRms(samples, i * WINDOW_SAMPLES, WINDOW_SAMPLES);
        }
        return rms;
    }

    /**
     * Returns the maximum RMS across all windows as the reference signal level.
     *
     * @param rms the per-window RMS values produced by {@link #rmsEnvelope}
     * @return the loudest window RMS, or {@code 0.0} when there are no windows
     */
    private double loudestRms(double[] rms) {
        double max = 0.0;
        for (double energy : rms) {
            max = Math.max(max, energy);
        }
        return max;
    }

    /**
     * Ensures the WAV header matches the 16-bit mono 8&nbsp,kHz PCM contract of Step 1.
     *
     * @param format the {@link AudioFormat} read from the WAV header
     * @throws MorseException if the encoding, sample/frame rate, channels, byte order, or bit depth differ from expected
     */
    private void verifyFormat(AudioFormat format) {
        if (format.getEncoding() != AudioFormat.Encoding.PCM_SIGNED
                || format.getSampleRate() != EXPECTED_RATE
                || format.getFrameRate() != EXPECTED_RATE
                || format.getChannels() != EXPECTED_CHANNELS
                || format.getSampleSizeInBits() != EXPECTED_BITS
                || format.getFrameSize() != EXPECTED_FRAME_SIZE
                || format.isBigEndian()) {
            throw new MorseException("Unexpected WAV format produced by Step 1: " + format.toString(),
                    HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
}
```

> **Why instance components:** Step 1 (`MorseAudioPreprocessor#cleanAudio`) and Step 2 are both
> instance methods. The detector is a stateless Spring component injected into
> `MorseAudioDecoderServiceImpl`; its thresholds are kept in one implementation without global state.
> Timing segmentation
> (runs of `1`s into dits and dahs via ITU ratios) and the final `MorseService.decode(...)` call
> live in that service.

```java
package it.diamondnet.morse_code.core.audio.impl;

import it.diamondnet.morse_code.core.DecodeResult;
import it.diamondnet.morse_code.core.audio.MorseAudioPreprocessor;
import it.diamondnet.morse_code.core.audio.MorseEnvelopeDetector;
import it.diamondnet.morse_code.core.exception.MorseException;
import it.diamondnet.morse_code.core.service.MorseAudioDecoderService;
import it.diamondnet.morse_code.core.service.MorseService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/**
 * Orchestrates the audio-to-text decode pipeline: clean the audio (Step 1), extract the binary
 * envelope (Step 2), segment it into dits and dahs using run-length heuristics, and decode with
 * {@link MorseService}.
 *
 * <p>Both collaborators are instance beans, so this service holds them as constructor-injected
 * fields and never touches global state.</p>
 *
 * @see MorseAudioPreprocessor
 * @see MorseEnvelopeDetector
 * @see MorseService
 */
@Service
@Slf4j
public class MorseAudioDecoderServiceImpl implements MorseAudioDecoderService {

    /** Minimum tone-run length (in 10&nbsp;ms windows) counted as a real mark rather than noise. */
    private static final int MIN_MARK_WINDOWS = 3;

    /** A tone run of at least this many units renders as a dash rather than a dot. */
    private static final int DASH_MIN_UNITS = 2;

    /** Silence run length (in units) that separates two letters of the same word. */
    private static final int LETTER_GAP_UNITS = 2;

    /** Silence run length (in units) that separates two words. */
    private static final int WORD_GAP_UNITS = 4;

    private final MorseAudioPreprocessor preprocessor;
    private final MorseEnvelopeDetector detector;
    private final MorseService morseService;

    /**
     * @param preprocessor   Step 1 audio cleaner
     * @param detector       Step 2 envelope extractor
     * @param morseService   Morse string to text decoder
     */
    public MorseAudioDecoderServiceImpl(MorseAudioPreprocessor preprocessor,
                                        MorseEnvelopeDetector detector,
                                        MorseService morseService) {
        this.preprocessor = preprocessor;
        this.detector = detector;
        this.morseService = morseService;
    }

    /**
     * Decodes a Morse audio file into text.
     *
     * <p>The cleaned WAV is written to a temp file, passed through Step 1 and Step 2, and the
     * resulting Morse string is decoded with {@link MorseService#decode(String)}.</p>
     *
     * @param source       the source audio file (WAV/MP3/OGG)
     * @param targetFreqHz the CW tone center frequency in Hz (positive)
     * @return the decoded text together with any skipped tokens
     * @throws MorseException if cleaning, envelope extraction, or decoding fails
     */
    public DecodeResult decodeAudio(File source, int targetFreqHz) {
        try {
            File wav = Files.createTempFile("morse-clean", ".wav").toFile();
            wav.deleteOnExit();

            preprocessor.cleanAudio(source, wav, targetFreqHz);
            List<Integer> envelope = detector.analyze(wav);
            String morse = segment(envelope);

            log.debug("Segmented envelope into morse \"{}\" from {}", morse, source.getName());
            return morseService.decode(morse);
        } catch (IOException ex) {
            throw new MorseException("Morse audio decoding failed: " + ex.getMessage(),
                    HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Converts the 0/1 envelope into a Morse string using the current run-length thresholds.
     *
     * <p>The time unit is estimated from the shortest detectable tone run (at least three windows).
     * Tone runs render as {@code .} or {@code -}; silence runs render as the inter-letter or
     * inter-word separator according to the current thresholds.</p>
     *
     * @param envelope the binary states from {@link MorseEnvelopeDetector#analyze(File)}
     * @return a Morse string of {@code .}, {@code -}, a single space (letter), or four spaces (word)
     */
    String segment(List<Integer> envelope) {
        List<int[]> runs = computeRuns(envelope);
        if (runs.isEmpty()) {
            return "";
        }
        int unit = estimateUnit(runs);
        return render(runs, unit);
    }

    /**
     * Collapses consecutive equal states into runs of {@code {value, length}} pairs.
     *
     * @param envelope the binary states
     * @return the ordered runs, or an empty list when the envelope is empty
     */
    private List<int[]> computeRuns(List<Integer> envelope) {
        List<int[]> runs = new ArrayList<>();
        int value = -1;
        int length = 0;
        for (int state : envelope) {
            if (state == value) {
                length++;
            } else if (length > 0) {
                runs.add(new int[]{value, length});
                value = state;
                length = 1;
            } else {
                value = state;
                length = 1;
            }
        }
        if (length > 0) {
            runs.add(new int[]{value, length});
        }
        return runs;
    }

    /**
     * Estimates the unit length (in windows) from the shortest tone run, which corresponds to a dot.
     *
     * @param runs the envelope runs
     * @return the unit in windows, or {@code 1} when no mark is present
     */
    private int estimateUnit(List<int[]> runs) {
        int unit = Integer.MAX_VALUE;
        for (int[] run : runs) {
            if (run[0] == 1 && run[1] >= MIN_MARK_WINDOWS) {
                unit = Math.min(unit, run[1]);
            }
        }
        return unit == Integer.MAX_VALUE ? 1 : unit;
    }

    /**
     * Renders the runs as a Morse string, applying the current gap thresholds.
     *
     * @param runs  the envelope runs
     * @param unit  the estimated unit length in windows
     * @return the Morse string
     */
    private String render(List<int[]> runs, int unit) {
        StringBuilder morse = new StringBuilder();
        for (int[] run : runs) {
            if (run[0] == 1) {
                morse.append(run[1] >= DASH_MIN_UNITS * unit ? '-' : '.');
            } else if (run[1] / unit >= WORD_GAP_UNITS) {
                morse.append("    ");
            } else if (run[1] / unit >= LETTER_GAP_UNITS) {
                morse.append(' ');
            }
        }
        return morse.toString();
    }
}
```

---

### Next session: expose audio decoding through the controller

The service pipeline exists, but `MorseController` does not yet expose it. The next session should
add a `POST /api/decode-sound` endpoint (the controller is already mapped under `/api`) that calls
the existing `MorseAudioDecoderService.decodeAudio(File source, int targetFreqHz)` method.

The endpoint should accept an uploaded audio file and the target CW frequency, stage the upload as a
temporary `File` for the service, and return the decoded text and skipped tokens. The existing
`DecodeResponse` has those fields and may be reused. Decide and document the multipart parameter
names, frequency default/validation, and temporary-upload cleanup policy when implementing the
controller. Do not treat this endpoint as implemented: it is planned work for the next session.

The decoder currently creates a cleaned intermediate WAV with `Files.createTempFile(...)` and
marks it for deletion on JVM exit. The controller's upload file is a separate resource and should
be cleaned up according to its chosen lifecycle policy.

Keep new controller code aligned with the repository's Javadoc, validation, and Checkstyle guidance
in `AGENTS.md`.
