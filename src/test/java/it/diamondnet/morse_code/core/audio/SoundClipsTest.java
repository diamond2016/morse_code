package it.diamondnet.morse_code.core.audio;

import java.util.List;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Integration tests for {@link SoundClips} against the real clips on the classpath,
 * proving the {@code /sounds/*.mp3} paths resolve and survive the decode/encode pipeline.
 */
class SoundClipsTest {

    private final SoundClips clips = new SoundClips();

    @Test
    void loadsAllFiveClips() {
        assertThat(clips.dot()).isNotEmpty();
        assertThat(clips.dash()).isNotEmpty();
        assertThat(clips.pauseSymbol()).isNotEmpty();
        assertThat(clips.pauseLetter()).isNotEmpty();
        assertThat(clips.pauseWord()).isNotEmpty();
    }

    @Test
    void mixRealDotClip() {
        // "." is the Morse for 'E'; the encoder sequences the dot clip and the mixer encodes it.
        List<SoundClip> sequence = new MorseSoundEncoder().sequence(".");
        assertThat(new it.diamondnet.morse_code.core.audio.impl.AudioMixerImpl().mix(sequence)).isNotEmpty();
    }
}
