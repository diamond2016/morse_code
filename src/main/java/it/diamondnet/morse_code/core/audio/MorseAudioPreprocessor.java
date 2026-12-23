package it.diamondnet.morse_code.core.audio;

import java.io.File;

public interface MorseAudioPreprocessor {
    /**
     * @param source the source audio file (never {@code null})
     * @param targetWav the target WAV file (never {@code null})
     * @param targetFreqHz the target frequency in Hz (must be positive)
     * @throws Exception if an error occurs during the audio processing
     */
    public void cleanAudio(File source, File targetWav, int targetFreqHz);
}
