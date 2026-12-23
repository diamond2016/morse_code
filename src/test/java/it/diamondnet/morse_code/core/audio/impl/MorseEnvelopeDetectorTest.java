package it.diamondnet.morse_code.core.audio.impl;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Path;
import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.assertj.core.api.Assertions.assertThat;

class MorseEnvelopeDetectorTest {

    private static final int SAMPLE_RATE_HZ = 8000;
    private static final int WINDOW_SAMPLES = 80;
    private static final int WINDOW_COUNT = 4;
    private static final int TONE_WINDOW_START = WINDOW_SAMPLES;
    private static final int TONE_WINDOW_END = TONE_WINDOW_START + WINDOW_SAMPLES;
    private static final int LOWER_TONE_WINDOW_START = TONE_WINDOW_END;
    private static final int LOWER_TONE_WINDOW_END = LOWER_TONE_WINDOW_START + WINDOW_SAMPLES;
    private static final int SAMPLE_SIZE_BITS = 16;
    private static final int CHANNEL_COUNT = 1;
    private static final int FRAME_SIZE_BYTES = 2;
    private static final short TONE_AMPLITUDE = 10000;
    private static final short LOWER_TONE_AMPLITUDE = 1000;
    private static final AudioFormat WAV_FORMAT = new AudioFormat(
            AudioFormat.Encoding.PCM_SIGNED, SAMPLE_RATE_HZ, SAMPLE_SIZE_BITS, CHANNEL_COUNT, FRAME_SIZE_BYTES,
            SAMPLE_RATE_HZ, false);

    @TempDir
    private Path tempDir;

    @Test
    void silenceProducesOnlyOffStates() throws IOException {
        short[] silence = new short[WINDOW_SAMPLES * WINDOW_COUNT];
        File wavFile = writeWav(silence, "silence.wav");

        assertThat(new MorseEnvelopeDetectorImpl().analyze(wavFile)).containsExactly(0, 0, 0, 0);
    }

    @Test
    void toneAndLowerEnergyToneRemainOnUntilSilence() throws IOException {
        short[] samples = new short[WINDOW_SAMPLES * WINDOW_COUNT];
        for (int index = TONE_WINDOW_START; index < TONE_WINDOW_END; index++) {
            samples[index] = TONE_AMPLITUDE;
        }
        for (int index = LOWER_TONE_WINDOW_START; index < LOWER_TONE_WINDOW_END; index++) {
            samples[index] = LOWER_TONE_AMPLITUDE;
        }
        File wavFile = writeWav(samples, "tone.wav");

        assertThat(new MorseEnvelopeDetectorImpl().analyze(wavFile)).containsExactly(0, 1, 1, 0);
    }

    private File writeWav(short[] samples, String filename) throws IOException {
        byte[] pcm = new byte[samples.length * Short.BYTES];
        ByteBuffer.wrap(pcm).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().put(samples);
        File wavFile = tempDir.resolve(filename).toFile();
        try (AudioInputStream audio = new AudioInputStream(
                new ByteArrayInputStream(pcm), WAV_FORMAT, samples.length)) {
            AudioSystem.write(audio, AudioFileFormat.Type.WAVE, wavFile);
        }
        return wavFile;
    }
}
