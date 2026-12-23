package it.diamondnet.morse_code.core.audio.impl;

import it.diamondnet.morse_code.core.audio.MorseAudioPreprocessor;
import it.diamondnet.morse_code.core.audio.MorseEnvelopeDetector;
import it.diamondnet.morse_code.core.audio.PcmReader;
import it.diamondnet.morse_code.core.exception.MorseException;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.UnsupportedAudioFileException;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/**
 * Converts the cleaned 8 kHz mono 16-bit PCM WAV into a binary tone envelope.
 *
 * <p>The detector validates Step 1's output format, computes non-overlapping 10 ms RMS windows,
 * and uses hysteresis to reduce threshold chatter. It is stateless and safe to share as a Spring
 * component.</p>
 *
 * @see MorseAudioPreprocessor
 * @see MorseEnvelopeDetector
 * @see PcmReader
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

    /** Window length in samples for the RMS energy estimate (10 ms at 8 kHz). */
    private static final int WINDOW_SAMPLES = 80;

    /** Rise threshold as a fraction of the reference level at which silence becomes a tone. */
    private static final double RISE_FRACTION = 0.20;

    /** Fall threshold as a fraction of the reference level at which a tone becomes silence. */
    private static final double FALL_FRACTION = 0.08;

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
        for (double energy : rms) {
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

    private double[] rmsEnvelope(short[] samples) {
        int windows = samples.length / WINDOW_SAMPLES;
        double[] rms = new double[windows];
        for (int index = 0; index < windows; index++) {
            rms[index] = PcmReader.calculateRms(samples, index * WINDOW_SAMPLES, WINDOW_SAMPLES);
        }
        return rms;
    }

    private double loudestRms(double[] rms) {
        double max = 0.0;
        for (double energy : rms) {
            max = Math.max(max, energy);
        }
        return max;
    }

    private void verifyFormat(AudioFormat format) {
        if (format.getEncoding() != AudioFormat.Encoding.PCM_SIGNED
                || format.getSampleRate() != EXPECTED_RATE
                || format.getFrameRate() != EXPECTED_RATE
                || format.getChannels() != EXPECTED_CHANNELS
                || format.getSampleSizeInBits() != EXPECTED_BITS
                || format.getFrameSize() != EXPECTED_FRAME_SIZE
                || format.isBigEndian()) {
            throw new MorseException("Unexpected WAV format produced by Step 1: " + format,
                    HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
}
