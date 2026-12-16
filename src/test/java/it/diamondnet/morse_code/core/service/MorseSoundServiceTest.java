package it.diamondnet.morse_code.core.service;

import it.diamondnet.morse_code.core.MorseDictionary;
import it.diamondnet.morse_code.core.audio.AudioMixer;
import it.diamondnet.morse_code.core.audio.MorseSoundEncoder;
import it.diamondnet.morse_code.core.exception.MorseException;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link MorseSoundService} wiring the real {@link MorseService} to a
 * {@link MorseSoundEncoder} and a mocked {@link AudioMixer}, so no real audio files are required.
 */
class MorseSoundServiceTest {

    /** Fixed MP3 payload returned by the mocked mixer. */
    private static final byte[] AUDIO = {1, 2, 3};

    private MorseSoundService service(AudioMixer mixer) {
        return new MorseSoundService(
                new MorseService(new MorseDictionary()),
                new MorseSoundEncoder(),
                mixer);
    }

    @Test
    void encodeSoundRejectsNull() {
        assertThatThrownBy(() -> service(mock(AudioMixer.class)).encodeSound(null))
                .isInstanceOf(MorseException.class);
    }

    @Test
    void encodeSoundRejectsNoEncodableCharacters() {
        assertThatThrownBy(() -> service(mock(AudioMixer.class)).encodeSound("   "))
                .isInstanceOf(MorseException.class);
    }

    @Test
    void encodeSoundSequencesThenMixes() {
        AudioMixer mixer = mock(AudioMixer.class);
        when(mixer.mix(anyList())).thenReturn(AUDIO);
        assertThat(service(mixer).encodeSound("E")).isEqualTo(AUDIO);
        verify(mixer).mix(anyList());
    }
}
