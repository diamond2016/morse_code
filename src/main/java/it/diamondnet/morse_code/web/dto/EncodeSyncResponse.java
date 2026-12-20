package it.diamondnet.morse_code.web.dto;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Response body for {@code POST /api/encode-sync}: the Morse encoding of the requested text plus
 * the timed playback timeline that synchronizes highlighting with the MP3 returned by
 * {@code POST /api/encode-sound}.
 *
 * <p>Both endpoints share the same clip sequence, so the timeline describes exactly what the
 * audio plays. Intervals are half-open and contiguous: {@code events} is empty only when no clip
 * is emitted, and {@code durationMs} equals the last event's {@code endMs}.</p>
 */
@Getter
@AllArgsConstructor
public class EncodeSyncResponse {

    /** The Morse code representation of the requested text. */
    private final String morse;

    /** Duration of one Morse time unit in milliseconds; fixed at 100. */
    private final int unitMs;

    /** Total playback duration in milliseconds, equal to the last event's {@code endMs}. */
    private final int durationMs;

    /** The timed events in play order. */
    private final List<TimedEvent> events;
}
