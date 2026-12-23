package it.diamondnet.morse_code.core.audio;

import it.diamondnet.morse_code.core.exception.MorseException;

import java.io.File;
import java.util.List;

/**
 * Extracts a binary tone envelope from the cleaned audio produced by Step 1.
 *
 * <p>Implementations accept the mono 16-bit PCM WAV at 8 kHz produced by
 * {@link MorseAudioPreprocessor#cleanAudio(File, File, int)} and return one state per 10 ms window.</p>
 */
public interface MorseEnvelopeDetector {

    /**
     * Reads a cleaned WAV file and returns its binary tone envelope.
     *
     * @param wavFile the cleaned PCM WAV file produced by Step 1; must not be {@code null}
     * @return the ordered envelope states, where {@code 1} indicates tone and {@code 0} indicates
     *         silence; the list is mutable and may be empty when the file is shorter than one window
     * @throws MorseException if the file is missing, unreadable, unsupported, or has an unexpected format
     */
    List<Integer> analyze(File wavFile);
}
