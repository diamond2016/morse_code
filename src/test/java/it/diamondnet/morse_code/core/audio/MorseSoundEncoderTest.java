package it.diamondnet.morse_code.core.audio;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Unit tests for {@link MorseSoundEncoder}, verifying the clip sequence produced for a Morse
 * string without touching any audio bytes.
 */
class MorseSoundEncoderTest {

    private final MorseSoundEncoder encoder = new MorseSoundEncoder();

    @Test
    void sequenceDot() {
        assertThat(encoder.sequence(".")).containsExactly(SoundClip.DOT);
    }

    @Test
    void sequenceDash() {
        assertThat(encoder.sequence("-")).containsExactly(SoundClip.DASH);
    }

    @Test
    void sequenceIntraLetterGap() {
        // A = ".-": dot, symbol pause, dash
        assertThat(encoder.sequence(".-"))
                .containsExactly(SoundClip.DOT, SoundClip.PAUSE_SYMBOL, SoundClip.DASH);
    }

    @Test
    void sequenceInterLetterGap() {
        // "E I" = ". ..": dot, letter pause, dot, symbol pause, dot
        assertThat(encoder.sequence(". .."))
                .containsExactly(SoundClip.DOT, SoundClip.PAUSE_LETTER,
                        SoundClip.DOT, SoundClip.PAUSE_SYMBOL, SoundClip.DOT);
    }

    @Test
    void sequenceInterWordGap() {
        // "E F" = ".    ..": dot, word pause, dot, symbol pause, dot
        assertThat(encoder.sequence(".    .."))
                .containsExactly(SoundClip.DOT, SoundClip.PAUSE_WORD,
                        SoundClip.DOT, SoundClip.PAUSE_SYMBOL, SoundClip.DOT);
    }

    @Test
    void sequenceSkipsUnknownCharacters() {
        // 'x' produces no tone; the two dots remain, separated by the symbol pauses around it.
        assertThat(encoder.sequence(".x."))
                .containsExactly(SoundClip.DOT, SoundClip.PAUSE_SYMBOL,
                        SoundClip.PAUSE_SYMBOL, SoundClip.DOT);
    }

    @Test
    void sequenceRejectsNull() {
        assertThatThrownBy(() -> encoder.sequence(null))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
