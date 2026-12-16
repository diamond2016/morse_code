package it.diamondnet.morse_code.core.audio;

import java.io.IOException;
import java.io.InputStream;

import org.springframework.stereotype.Component;

/**
 * Loads the five pre-recorded MP3 clips from the classpath exactly once and exposes them
 * as immutable {@code byte[]} holders.
 *
 * <p>The clips live in {@code src/main/resources/sounds} and are addressed with absolute
 * classpath paths (for example {@code /sounds/1_dot.mp3}); the loading mirrors
 * {@link it.diamondnet.morse_code.core.MorseDictionary}, which loads {@code /morse.json}.
 * The instance is immutable after construction, which makes it safe to share across threads.</p>
 *
 * @see MorseSoundEncoder
 */
@Component
public class SoundClips {

    /** Name of the dot clip, lasting one time unit. */
    private static final String DOT = "/sounds/1_dot.mp3";

    /** Name of the dash clip, lasting three time units. */
    private static final String DASH = "/sounds/2_dash.mp3";

    /** Name of the symbol pause clip, lasting one time unit. */
    private static final String PAUSE_SYMBOL = "/sounds/3_pause_symbol.mp3";

    /** Name of the letter pause clip, lasting three time units. */
    private static final String PAUSE_LETTER = "/sounds/4_pause_letter.mp3";

    /** Name of the word pause clip, lasting seven time units. */
    private static final String PAUSE_WORD = "/sounds/5_pause_word.mp3";

    private final byte[] dot;
    private final byte[] dash;
    private final byte[] pauseSymbol;
    private final byte[] pauseLetter;
    private final byte[] pauseWord;

    /**
     * Loads all five clips from the classpath.
     *
     * @throws IllegalStateException if any clip is missing on the classpath or cannot be read
     */
    public SoundClips() {
        this(load(DOT), load(DASH), load(PAUSE_SYMBOL), load(PAUSE_LETTER), load(PAUSE_WORD));
    }

    /**
     * Wraps the five clips as immutable byte holders, bypassing classpath loading.
     *
     * <p>Intended for tests that need deterministic clips without reading the real audio files.</p>
     *
     * @param dot          the dot clip (one time unit)
     * @param dash         the dash clip (three time units)
     * @param pauseSymbol  the intra-symbol pause clip (one time unit)
     * @param pauseLetter  the inter-letter pause clip (three time units)
     * @param pauseWord    the inter-word pause clip (seven time units)
     */
    public SoundClips(byte[] dot, byte[] dash, byte[] pauseSymbol, byte[] pauseLetter, byte[] pauseWord) {
        this.dot = dot;
        this.dash = dash;
        this.pauseSymbol = pauseSymbol;
        this.pauseLetter = pauseLetter;
        this.pauseWord = pauseWord;
    }

    /**
     * @return the dot clip (one time unit)
     */
    public byte[] dot() {
        return dot;
    }

    /**
     * @return the dash clip (three time units)
     */
    public byte[] dash() {
        return dash;
    }

    /**
     * @return the intra-symbol pause clip (one time unit)
     */
    public byte[] pauseSymbol() {
        return pauseSymbol;
    }

    /**
     * @return the inter-letter pause clip (three time units)
     */
    public byte[] pauseLetter() {
        return pauseLetter;
    }

    /**
     * @return the inter-word pause clip (seven time units)
     */
    public byte[] pauseWord() {
        return pauseWord;
    }

    /**
     * Reads a classpath resource into a byte array.
     *
     * @param path the absolute classpath path of the resource
     * @return the resource bytes
     * @throws IllegalStateException if the resource is missing or cannot be read
     */
    private static byte[] load(String path) {
        try (InputStream is = SoundClips.class.getResourceAsStream(path)) {
            if (is == null) {
                throw new IllegalStateException("Missing " + path + " on the classpath");
            }
            return is.readAllBytes();
        } catch (IOException e) {
            throw new IllegalStateException("Unable to load " + path, e);
        }
    }
}
