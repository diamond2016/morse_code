package it.diamondnet.morse_code.core.audio.impl;

import it.diamondnet.morse_code.web.dto.DecodeResult;
import it.diamondnet.morse_code.core.audio.MorseAudioPreprocessor;
import it.diamondnet.morse_code.core.audio.MorseEnvelopeDetector;
import it.diamondnet.morse_code.core.exception.MorseException;
import it.diamondnet.morse_code.core.service.MorseAudioDecoderService;
import it.diamondnet.morse_code.core.service.MorseService;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/**
 * Orchestrates the audio-to-text decode pipeline: clean the audio (Step 1), extract the binary
 * envelope (Step 2), segment it into dits and dahs using ITU timing, and decode with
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
     * Converts the 0/1 envelope into a Morse string using ITU timing ratios.
     *
     * <p>The time unit is estimated from the shortest detectable tone run (a dot), so the decoder
     * adapts to the playback speed of the source audio. Tone runs render as {@code .} or {@code -};
     * silence runs render as the inter-letter or inter-word separator.</p>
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
     * Renders the runs as a Morse string, applying ITU gap ratios.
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
