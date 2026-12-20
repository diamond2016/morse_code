package it.diamondnet.morse_code.core.service;

import it.diamondnet.morse_code.core.MorseDictionary;
import it.diamondnet.morse_code.core.audio.MorseSoundEncoder;
import it.diamondnet.morse_code.core.audio.SoundClip;
import it.diamondnet.morse_code.core.exception.MorseException;
import it.diamondnet.morse_code.web.dto.EncodeSyncResponse;
import it.diamondnet.morse_code.web.dto.TimedEvent;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Unit tests for {@link MorseSyncService} wiring the real {@link MorseService} and
 * {@link MorseSoundEncoder}, verifying the timeline built for text matches the clip sequence
 * used to build the audio.
 */
class MorseSyncServiceTest {

    private MorseSyncService service() {
        return new MorseSyncService(new MorseService(new MorseDictionary()), new MorseSoundEncoder());
    }

    @Test
    void encodeSyncHi() {
        EncodeSyncResponse response = service().encodeSync("HI");

        assertThat(response.getMorse()).isEqualTo(".... ..");
        assertThat(response.getUnitMs()).isEqualTo(100);
        assertThat(response.getDurationMs()).isEqualTo(1300);
        assertThat(response.getEvents()).hasSize(11);
        assertEvent(response.getEvents().get(0), SoundClip.DOT, ".", 0, 100, 0, 0, 0);
        assertEvent(response.getEvents().get(1), SoundClip.PAUSE_SYMBOL, null, 100, 200, 0, 0, 1);
        assertEvent(response.getEvents().get(6), SoundClip.DOT, ".", 600, 700, 0, 0, 3);
        assertEvent(response.getEvents().get(7), SoundClip.PAUSE_LETTER, null, 700, 1000, 0, 1, 0);
        assertEvent(response.getEvents().get(8), SoundClip.DOT, ".", 1000, 1100, 0, 1, 0);
        assertEvent(response.getEvents().get(10), SoundClip.DOT, ".", 1200, 1300, 0, 1, 1);
        for (int index = 1; index < response.getEvents().size(); index++) {
            assertThat(response.getEvents().get(index).getStartMs())
                    .as("event %d startMs equals previous endMs", index)
                    .isEqualTo(response.getEvents().get(index - 1).getEndMs());
        }
    }

    @Test
    void encodeSyncSingleLetter() {
        EncodeSyncResponse response = service().encodeSync("E");

        assertThat(response.getMorse()).isEqualTo(".");
        assertThat(response.getDurationMs()).isEqualTo(100);
        assertThat(response.getEvents()).hasSize(1);
        assertEvent(response.getEvents().get(0), SoundClip.DOT, ".", 0, 100, 0, 0, 0);
    }

    @Test
    void encodeSyncWordGap() {
        // "E E": the word pause lasts seven units and advances wordIndex.
        EncodeSyncResponse response = service().encodeSync("E E");

        assertThat(response.getMorse()).isEqualTo(".    .");
        assertThat(response.getDurationMs()).isEqualTo(900);
        assertThat(response.getEvents()).hasSize(3);
        assertEvent(response.getEvents().get(0), SoundClip.DOT, ".", 0, 100, 0, 0, 0);
        assertEvent(response.getEvents().get(1), SoundClip.PAUSE_WORD, null, 100, 800, 1, 0, 0);
        assertEvent(response.getEvents().get(2), SoundClip.DOT, ".", 800, 900, 1, 0, 0);
    }

    @Test
    void encodeSyncRejectsNull() {
        assertThatThrownBy(() -> service().encodeSync(null))
                .isInstanceOf(MorseException.class);
    }

    @Test
    void encodeSyncRejectsNoEncodableCharacters() {
        assertThatThrownBy(() -> service().encodeSync("~~~"))
                .isInstanceOf(MorseException.class);
    }

    private static void assertEvent(TimedEvent event, SoundClip kind, String symbol, int startMs,
                                    int endMs, int wordIndex, int letterIndex, int symbolIndex) {
        assertThat(event.getKind()).isEqualTo(kind);
        assertThat(event.getSymbol()).isEqualTo(symbol);
        assertThat(event.getStartMs()).isEqualTo(startMs);
        assertThat(event.getEndMs()).isEqualTo(endMs);
        assertThat(event.getWordIndex()).isEqualTo(wordIndex);
        assertThat(event.getLetterIndex()).isEqualTo(letterIndex);
        assertThat(event.getSymbolIndex()).isEqualTo(symbolIndex);
    }
}
