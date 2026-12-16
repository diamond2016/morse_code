package it.diamondnet.morse_code.core.service;

import it.diamondnet.morse_code.core.audio.MorseSoundEncoder;
import it.diamondnet.morse_code.core.exception.MorseException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/**
 * Orchestrates the text-to-Morse-audio pipeline.
 *
 * <p>Turns plain text into Morse code with {@link MorseService} and then into a concatenated
 * MP3 stream with {@link MorseSoundEncoder}. The service performs validation and orchestration
 * only; the actual byte assembly lives in the pure, stateless encoder.</p>
 *
 * @see MorseService
 * @see MorseSoundEncoder
 */
@Service
public class MorseSoundService {

    private final MorseService morseService;
    private final MorseSoundEncoder encoder;

    /**
     * @param morseService the text-to-Morse encoder
     * @param encoder      the Morse-to-audio encoder
     */
    public MorseSoundService(MorseService morseService, MorseSoundEncoder encoder) {
        this.morseService = morseService;
        this.encoder = encoder;
    }

    /**
     * Encodes plain text into a Morse audio (MP3) byte stream.
     *
     * <p>The text is first encoded to Morse with {@link MorseService#encode(String)} and then
     * translated to audio. Text that contains no encodable characters is rejected with a
     * {@link MorseException} carrying {@link HttpStatus#BAD_REQUEST} rather than producing an
     * empty stream, since playing silence is not useful.</p>
     *
     * @param text the plain-text input
     * @return the concatenated MP3 bytes (never {@code null})
     * @throws MorseException if {@param text} is {@code null} or has no encodable characters
     */
    public byte[] encodeSound(String text) {
        if (text == null) {
            throw new MorseException("text must not be null", HttpStatus.BAD_REQUEST);
        }
        String morse = morseService.encode(text);
        if (morse.isEmpty()) {
            throw new MorseException("text contains no encodable characters", HttpStatus.BAD_REQUEST);
        }
        return encoder.translate(morse);
    }
}
