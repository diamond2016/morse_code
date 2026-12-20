package it.diamondnet.morse_code.core.service;

import it.diamondnet.morse_code.core.audio.MorseSoundEncoder;
import it.diamondnet.morse_code.core.audio.SoundClip;
import it.diamondnet.morse_code.core.audio.TimedClip;
import it.diamondnet.morse_code.core.exception.MorseException;
import it.diamondnet.morse_code.web.dto.EncodeSyncResponse;
import it.diamondnet.morse_code.web.dto.TimedEvent;

import java.util.ArrayList;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/**
 * Builds the synchronized playback timeline for Morse audio.
 *
 * <p>Turns plain text into Morse code with {@link MorseService}, then walks the same
 * {@link MorseSoundEncoder#timeline(String)} clip sequence used to build the MP3 in
 * {@link MorseSoundService}, accumulating half-open millisecond intervals from each clip's
 * {@link SoundClip#units()}. No audio bytes are produced, so the timeline always describes the
 * same sequence the mixer plays and cannot drift from what is heard.</p>
 *
 * @see MorseService
 * @see MorseSoundEncoder
 * @see MorseSoundService
 */
@Service
public class MorseSyncService {

    /** Duration of one Morse time unit in milliseconds (dot = 1 unit = 100 ms). */
    private static final int UNIT_MS = 100;

    private final MorseService morseService;
    private final MorseSoundEncoder encoder;

    /**
     * @param morseService the text-to-Morse encoder
     * @param encoder      the Morse-to-clip sequencer
     */
    public MorseSyncService(MorseService morseService, MorseSoundEncoder encoder) {
        this.morseService = morseService;
        this.encoder = encoder;
    }

    /**
     * Encodes plain text into a Morse playback timeline.
     *
     * <p>The text is first encoded to Morse with {@link MorseService#encode(String)}, then each
     * {@link TimedClip} becomes a {@link TimedEvent} spanning {@code unitMs * clip.units()}
     * milliseconds, contiguous with the previous event. Text that contains no encodable
     * characters is rejected with a {@link MorseException} carrying
     * {@link HttpStatus#BAD_REQUEST}, mirroring {@link MorseSoundService#encodeSound(String)}.</p>
     *
     * @param text the plain-text input
     * @return the timeline (never {@code null}); {@code unitMs} is always {@value #UNIT_MS}
     * @throws MorseException if {@param text} is {@code null} or has no encodable characters
     */
    public EncodeSyncResponse encodeSync(String text) {
        if (text == null) {
            throw new MorseException("text must not be null", HttpStatus.BAD_REQUEST);
        }
        String morse = morseService.encode(text);
        if (morse.isEmpty()) {
            throw new MorseException("text contains no encodable characters", HttpStatus.BAD_REQUEST);
        }
        List<TimedEvent> events = new ArrayList<>();
        int cursorMs = 0;
        for (TimedClip timedClip : encoder.timeline(morse)) {
            int startMs = cursorMs;
            int endMs = startMs + UNIT_MS * timedClip.clip().units();
            events.add(new TimedEvent(timedClip.clip(), symbolFor(timedClip.clip()), startMs, endMs,
                    timedClip.wordIndex(), timedClip.letterIndex(), timedClip.symbolIndex()));
            cursorMs = endMs;
        }
        return new EncodeSyncResponse(morse, UNIT_MS, cursorMs, events);
    }

    /**
     * Returns the glyph a tone clip highlights, or {@code null} for pauses, which have no glyph.
     *
     * @param clip the clip to map
     * @return {@code "."} for {@link SoundClip#DOT}, {@code "-"} for {@link SoundClip#DASH},
     *         or {@code null} for any pause
     */
    private static String symbolFor(SoundClip clip) {
        if (clip == SoundClip.DOT) {
            return ".";
        } else if (clip == SoundClip.DASH) {
            return "-";
        }
        return null;
    }
}
