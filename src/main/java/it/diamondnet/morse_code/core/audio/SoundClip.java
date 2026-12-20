package it.diamondnet.morse_code.core.audio;

/**
 * The five pre-recorded audio clips that make up the Morse synthesizer, each addressed by the
 * MP3 filename that backs it under the {@code /sounds/} classpath root.
 *
 * <p>Every constant maps to a tone or pause clip with a fixed duration in Morse time units:
 * {@link #DOT} and {@link #PAUSE_SYMBOL} last one unit, {@link #DASH} and {@link #PAUSE_LETTER}
 * last three units, and {@link #PAUSE_WORD} lasts seven units (dot = 1 unit, 100&nbsp;ms). The
 * enum carries the clip identity, its classpath location, and its length in time units
 * ({@link #units()}); decoding, resampling, and mixing the underlying MP3s is the responsibility
 * of {@link AudioMixer}.</p>
 *
 * @see MorseSoundEncoder
 * @see AudioMixer
 */
public enum SoundClip {

    /** Tone for a Morse dot, lasting one time unit. */
    DOT("1_dot.mp3", 1),

    /** Tone for a Morse dash, lasting three time units. */
    DASH("2_dash.mp3", 3),

    /** Intra-symbol pause between two symbols of the same letter, lasting one time unit. */
    PAUSE_SYMBOL("3_pause_symbol.mp3", 1),

    /** Inter-letter pause between two letters, lasting three time units. */
    PAUSE_LETTER("4_pause_letter.mp3", 3),

    /** Inter-word pause between two words, lasting seven time units. */
    PAUSE_WORD("5_pause_word.mp3", 7);

    /** MP3 filename of this clip under {@code /sounds/}. */
    private final String filename;

    /** Duration of this clip in Morse time units. */
    private final int units;

    /**
     * @param filename the MP3 filename of this clip under {@code /sounds/}
     * @param units    the duration of this clip in Morse time units
     */
    SoundClip(String filename, int units) {
        this.filename = filename;
        this.units = units;
    }

    /**
     * @return the duration of this clip in Morse time units (dot = 1, dash = 3, intra-symbol
     *         pause = 1, inter-letter pause = 3, inter-word pause = 7)
     */
    public int units() {
        return units;
    }

    /**
     * @return the MP3 filename of this clip, for example {@code 1_dot.mp3}
     */
    public String filename() {
        return filename;
    }

    /**
     * @return the absolute classpath location of this clip, for example {@code /sounds/1_dot.mp3}
     */
    public String classpath() {
        return "/sounds/" + filename;
    }
}
