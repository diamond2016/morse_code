package it.diamondnet.morse_code.core;

import it.diamondnet.morse_code.core.exception.MorseException;
import it.diamondnet.morse_code.core.service.MorseService;
import it.diamondnet.morse_code.web.dto.DecodeResult;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Unit tests for {@link MorseService}.
 */
class MorseServiceTest {

    private final MorseService service = new MorseService(new MorseDictionary());

    @Test
    void encodeSingleLetter() {
        assertThat(service.encode("E")).isEqualTo(".");
    }

    @Test
    void encodeTextSeparatesWordsWithFourSpaces() {
        // H=....  I=..  (1 space between letters); words joined by 4 spaces.
        assertThat(service.encode("HI THERE")).isEqualTo(".... ..    - .... . .-. .");
    }

    @Test
    void encodeCollapsesMultipleWhitespace() {
        assertThat(service.encode("  HI    THERE  ")).isEqualTo(".... ..    - .... . .-. .");
    }

    @Test
    void encodeSkipsUnknownCharacters() {
        // A=.-  1=.----  (same word, so 1 space between letters; ! unsupported, skipped)
        assertThat(service.encode("A1")).isEqualTo(".- .----");
    }

    @Test
    void encodeReturnsEmptyStringForBlankInput() {
        assertThat(service.encode("   ")).isEmpty();
    }

    @Test
    void encodeRejectsNull() {
        assertThatThrownBy(() -> service.encode(null))
                .isInstanceOf(MorseException.class)
                .satisfies(ex -> assertThat(((MorseException) ex).getStatus())
                        .isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void decodeRoundTrips() {
        DecodeResult result = service.decode(".... ..    - .... . .-. .");
        assertThat(result.text()).isEqualTo("HI THERE");
        assertThat(result.skippedTokens()).isEmpty();
    }

    @Test
    void decodeReportsUnknownTokens() {
        DecodeResult result = service.decode("..-....");
        assertThat(result.skippedTokens()).containsExactly("..-....");
    }

    @Test
    void decodeUsesCorrectedSemicolonCode() {
        // The new table maps ";" to "-.-.-." (the old table used the non-standard "--..--").
        DecodeResult result = service.decode("-.-.-.");
        assertThat(result.text()).isEqualTo(";");
    }

    @Test
    void decodeRejectsNull() {
        assertThatThrownBy(() -> service.decode(null))
                .isInstanceOf(MorseException.class);
    }
}
