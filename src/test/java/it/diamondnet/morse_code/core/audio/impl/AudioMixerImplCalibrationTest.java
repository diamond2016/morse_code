package it.diamondnet.morse_code.core.audio.impl;

import it.diamondnet.morse_code.core.audio.SoundClip;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Calibration of decoded clip durations against nominal Morse timing, measured through the exact
 * decode path {@link AudioMixerImpl#mix(java.util.List)} uses ({@link AudioMixerImpl#decodePcm}).
 *
 * <p>Measured sample counts at 44.1 kHz (2026-12-20): {@link SoundClip#DOT} 4409 (99.977 ms),
 * {@link SoundClip#DASH} 13229 (299.977 ms), {@link SoundClip#PAUSE_SYMBOL} 4408 (99.955 ms),
 * {@link SoundClip#PAUSE_LETTER} 13228 (299.955 ms), {@link SoundClip#PAUSE_WORD} 30868
 * (699.955 ms). Each clip decodes 1–2 samples short of nominal, so even a 10-second message of
 * roughly 100 clips accumulates at most ~5 ms of drift — well within the ±50 ms tolerance the
 * synchronized timeline allows. This is the evidence for shipping nominal
 * {@code unitMs * SoundClip#units()} timing instead of measured per-clip durations.</p>
 */
class AudioMixerImplCalibrationTest {

    /** Milliseconds per Morse time unit (dot = 1 unit = 100 ms). */
    private static final int UNIT_MS = 100;

    /** Sample rate {@link AudioMixerImpl} decodes to, in Hz. */
    private static final int SAMPLE_RATE = 44100;

    /** Milliseconds of decoded-duration deviation from nominal that the timeline tolerates. */
    private static final double MAX_DEVIATION_MS = 1.0;

    private final AudioMixerImpl mixer = new AudioMixerImpl();

    @Test
    void decodedClipDurationsMatchNominalTiming() {
        for (SoundClip clip : SoundClip.values()) {
            double nominalMs = clip.units() * UNIT_MS;
            double decodedMs = mixer.decodePcm(clip).length * 1000.0 / SAMPLE_RATE;
            assertThat(Math.abs(decodedMs - nominalMs))
                    .as("decoded duration of %s", clip)
                    .isLessThanOrEqualTo(MAX_DEVIATION_MS);
        }
    }
}
