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

    @Test
    void timelineDot() {
        assertThat(encoder.timeline("."))
                .containsExactly(new TimedClip(SoundClip.DOT, 0, 0, 0));
    }

    @Test
    void timelineIntraLetterGap() {
        // ".-": the pause carries the index of the following dash.
        assertThat(encoder.timeline(".-"))
                .containsExactly(
                        new TimedClip(SoundClip.DOT, 0, 0, 0),
                        new TimedClip(SoundClip.PAUSE_SYMBOL, 0, 0, 1),
                        new TimedClip(SoundClip.DASH, 0, 0, 1));
    }

    @Test
    void timelineSymbolIndexProgression() {
        // "....": symbolIndex runs 0..3 and each pause carries the next tone's index.
        assertThat(encoder.timeline("...."))
                .containsExactly(
                        new TimedClip(SoundClip.DOT, 0, 0, 0),
                        new TimedClip(SoundClip.PAUSE_SYMBOL, 0, 0, 1),
                        new TimedClip(SoundClip.DOT, 0, 0, 1),
                        new TimedClip(SoundClip.PAUSE_SYMBOL, 0, 0, 2),
                        new TimedClip(SoundClip.DOT, 0, 0, 2),
                        new TimedClip(SoundClip.PAUSE_SYMBOL, 0, 0, 3),
                        new TimedClip(SoundClip.DOT, 0, 0, 3));
    }

    @Test
    void timelineInterLetterGap() {
        // ". ..": PAUSE_LETTER advances letterIndex and resets symbolIndex.
        assertThat(encoder.timeline(". .."))
                .containsExactly(
                        new TimedClip(SoundClip.DOT, 0, 0, 0),
                        new TimedClip(SoundClip.PAUSE_LETTER, 0, 1, 0),
                        new TimedClip(SoundClip.DOT, 0, 1, 0),
                        new TimedClip(SoundClip.PAUSE_SYMBOL, 0, 1, 1),
                        new TimedClip(SoundClip.DOT, 0, 1, 1));
    }

    @Test
    void timelineInterWordGap() {
        // ".    ..": PAUSE_WORD advances wordIndex and resets letterIndex and symbolIndex.
        assertThat(encoder.timeline(".    .."))
                .containsExactly(
                        new TimedClip(SoundClip.DOT, 0, 0, 0),
                        new TimedClip(SoundClip.PAUSE_WORD, 1, 0, 0),
                        new TimedClip(SoundClip.DOT, 1, 0, 0),
                        new TimedClip(SoundClip.PAUSE_SYMBOL, 1, 0, 1),
                        new TimedClip(SoundClip.DOT, 1, 0, 1));
    }

    @Test
    void timelineRejectsNull() {
        assertThatThrownBy(() -> encoder.timeline(null))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
