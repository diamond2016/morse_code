package it.diamondnet.morse_code.core.service;

import it.diamondnet.morse_code.core.audio.AudioMixer;
import it.diamondnet.morse_code.core.audio.MorseSoundEncoder;
import it.diamondnet.morse_code.core.audio.SoundClip;
import it.diamondnet.morse_code.core.exception.MorseException;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/**
 * Orchestrates the text-to-Morse-audio pipeline.
 *
 * <p>Turns plain text into Morse code with {@link MorseService}, sequences it into an ordered
 * list of {@link SoundClip} references with {@link MorseSoundEncoder}, and mixes that sequence
 * into an MP3 byte stream with {@link AudioMixer}. The service performs validation and
 * orchestration only; the sequencing and audio mixing are delegated to the collaborators.</p>
 *
 * @see MorseService
 * @see MorseSoundEncoder
 * @see AudioMixer
 */
@Service
public class MorseSoundService {

    private final MorseService morseService;
    private final MorseSoundEncoder encoder;
    private final AudioMixer mixer;

    /**
     * @param morseService the text-to-Morse encoder
     * @param encoder      the Morse-to-clip sequencer
     * @param mixer        the clip-to-MP3 mixer
     */
    public MorseSoundService(MorseService morseService, MorseSoundEncoder encoder, AudioMixer mixer) {
        this.morseService = morseService;
        this.encoder = encoder;
        this.mixer = mixer;
    }

    /**
     * Encodes plain text into a Morse audio (MP3) byte stream.
     *
     * <p>The text is first encoded to Morse with {@link MorseService#encode(String)}, then
     * sequenced into {@link SoundClip} references, and finally mixed into an MP3. Text that
     * contains no encodable characters is rejected with a {@link MorseException} carrying
     * {@link HttpStatus#BAD_REQUEST} rather than producing an empty stream, since playing silence
     * is not useful.</p>
     *
     * @param text the plain-text input
     * @return the MP3 bytes (never {@code null})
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
        List<SoundClip> sequence = encoder.sequence(morse);
        return mixer.mix(sequence);
    }
}
