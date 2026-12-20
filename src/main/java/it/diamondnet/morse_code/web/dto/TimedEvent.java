package it.diamondnet.morse_code.web.dto;

import it.diamondnet.morse_code.core.audio.SoundClip;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * A single timed entry of the synchronized Morse playback timeline: one {@link SoundClip} and the
 * half-open millisecond interval {@code [startMs, endMs)} during which it sounds.
 *
 * <p>Tones carry the glyph to highlight ({@code "."} or {@code "-"}); pauses carry a {@code null}
 * symbol, since they have no glyph. The position fields identify the tone that follows the entry:
 * {@code wordIndex} and {@code letterIndex} locate it, and {@code symbolIndex} is its zero-based
 * position within its letter.</p>
 */
@Getter
@AllArgsConstructor
public class TimedEvent {

    /** The clip that sounds during this event, serialized as its enum name. */
    private final SoundClip kind;

    /** The glyph to highlight ({@code "."} or {@code "-"}), or {@code null} for pauses. */
    private final String symbol;

    /** Start of the event in milliseconds, inclusive. */
    private final int startMs;

    /** End of the event in milliseconds, exclusive; equals the next event's {@code startMs}. */
    private final int endMs;

    /** Zero-based index of the word containing the following tone. */
    private final int wordIndex;

    /** Zero-based index of the letter containing the following tone. */
    private final int letterIndex;

    /** Zero-based index of the following tone within its letter. */
    private final int symbolIndex;
}
