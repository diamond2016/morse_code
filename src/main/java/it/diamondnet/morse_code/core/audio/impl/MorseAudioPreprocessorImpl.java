package it.diamondnet.morse_code.core.audio.impl;

import it.diamondnet.morse_code.core.audio.MorseAudioPreprocessor;
import it.diamondnet.morse_code.core.exception.MorseException;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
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
 * <p>JAVE2 4.x no longer exposes an API to attach arbitrary audio filters: {@code AudioAttributes}
 * only ever maps the built-in volume control onto FFmpeg's {@code -af} option, and the {@code
 * AudioFilter} helper used by older JAVE2 releases has been removed entirely. This implementation
 * therefore locates the FFmpeg executable bundled with {@code jave-nativebin} and drives it
 * directly, which is the only way to apply the cascaded bandpass plus compand noise-gate chain
 * required before the pure-Java envelope detector runs.
 *
 * <p>The chain downmixes and resamples the input to 16-bit mono PCM at 8000 Hz, applies a narrow
 * bandpass centered on the target tone frequency (twice, for a steeper roll-off), and crushes
 * subsignal background static with a compand gate.
 *
 * @see MorseAudioPreprocessor
 */
@Slf4j
@Component
public class MorseAudioPreprocessorImpl implements MorseAudioPreprocessor {

    /**
     * Output sampling rate in Hz for the cleaned PCM WAV. 8000 Hz sits comfortably above the Nyquist
     * frequency of a typical ~600 Hz CW tone while keeping the Java buffer iteration fast.
     */
    static final int TARGET_SAMPLING_RATE_HZ = 8000;

    /**
     * Bandwidth in Hz of each cascaded bandpass stage.
     */
    static final int BANDPASS_WIDTH_HZ = 100;

    /**
     * Channel count of the cleaned output (mono).
     */
    static final int MONO_CHANNELS = 1;

    @Override
    public void cleanAudio(File source, File targetWav, int targetFreqHz) {

        if (targetFreqHz <= 0) {
            throw new IllegalArgumentException("targetFreqHz must be positive, was: " + targetFreqHz);
        }
        List<String> command = getCommand(source, targetWav, targetFreqHz);

        int exitCode = runFfmpeg(command);

        if (exitCode != 0 || !targetWav.isFile() || targetWav.length() == 0L) {
            throw new MorseException("FFmpeg failed to clean the audio file", HttpStatus.INTERNAL_SERVER_ERROR);
        }

        log.debug("Cleaned audio written to {} (FFmpeg exit {})", targetWav.getAbsolutePath(), exitCode);
    }


    private static @NonNull List<String> getCommand(File source, File targetWav, int targetFreqHz) {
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
        return command;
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
                "bandpass=f=%d:width_type=h:w=%d,bandpass=f=%d:width_type=h:w=%d,"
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
