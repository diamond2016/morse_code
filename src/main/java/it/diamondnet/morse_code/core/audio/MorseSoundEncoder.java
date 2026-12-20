package it.diamondnet.morse_code.core.audio;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Component;

/**
 * Purely sequences a Morse string into an ordered list of {@link SoundClip} values, applying the
 * Morse timing rules without touching any audio bytes.
 *
 * <p>The Morse string produced by {@link it.diamondnet.morse_code.core.service.MorseService} uses
 * a single space to separate letters within a word and four spaces to separate words. Each element
 * maps to a clip: {@code .} to {@link SoundClip#DOT}, {@code -} to {@link SoundClip#DASH}, the
 * gap between two symbols of the same letter to {@link SoundClip#PAUSE_SYMBOL}, the gap between two
 * letters to {@link SoundClip#PAUSE_LETTER}, and the gap between two words to
 * {@link SoundClip#PAUSE_WORD}.</p>
 *
 * <p>The first element of any kind emits no leading gap, so a leading word or letter gap is never
 * emitted. Characters other than {@code .} and {@code -} are skipped. This class is stateless and
 * thread-safe, and never retains the supplied input.</p>
 *
 * <p>{@link #timeline(String)} is the single traversal over the input: it returns each clip
 * together with the position of the following tone, and {@link #sequence(String)} delegates to it
 * and discards the positions. The returned lists are freshly allocated on every call and are
 * mutable; callers that need an immutable view should wrap them.</p>
 *
 * @see SoundClip
 * @see AudioMixer
 * @see it.diamondnet.morse_code.core.service.MorseService
 */
@Component
public class MorseSoundEncoder {

    /** Four spaces separating two words in the Morse representation. */
    private static final String WORD_SEPARATOR = "    ";

    /** Single space separating two letters within a word. */
    private static final String LETTER_SEPARATOR = " ";

    /**
     * Sequences {@param morse} into the ordered list of {@link SoundClip} values that must play in
     * order, applying the Morse timing rules for symbol, letter, and word gaps.
     *
     * <p>Each {@code .} and {@code -} becomes {@link SoundClip#DOT} or {@link SoundClip#DASH}; the
     * gap between two symbols of the same letter becomes {@link SoundClip#PAUSE_SYMBOL}; the gap
     * between two letters becomes {@link SoundClip#PAUSE_LETTER}; the gap between two words becomes
     * {@link SoundClip#PAUSE_WORD}. The first element of each kind emits no leading gap, and
     * characters other than {@code .} and {@code -} are skipped. This delegates to
     * {@link #timeline(String)}, discarding the position of each clip.</p>
     *
     * @param morse the Morse string made of {@code .}, {@code -}, single spaces (letter gaps) and
     *              four-space runs (word gaps)
     * @return the freshly allocated clip list in play order (mutable, never {@code null})
     * @throws IllegalArgumentException if {@param morse} is {@code null}
     */
    public List<SoundClip> sequence(String morse) {
        List<SoundClip> sequence = new ArrayList<>();
        for (TimedClip timedClip : timeline(morse)) {
            sequence.add(timedClip.clip());
        }
        return sequence;
    }

    /**
     * Sequences {@param morse} into the ordered list of {@link TimedClip} values that must play in
     * order, applying the Morse timing rules for symbol, letter, and word gaps.
     *
     * <p>Each entry carries the position of the tone that follows it: {@link SoundClip#PAUSE_SYMBOL}
     * carries the index of the next symbol of the same letter, while {@link SoundClip#PAUSE_LETTER}
     * and {@link SoundClip#PAUSE_WORD} carry {@code symbolIndex} 0, the first symbol of the next
     * letter. The first element of each kind emits no leading gap, and characters other than
     * {@code .} and {@code -} are skipped (they emit no tone and do not advance
     * {@code symbolIndex}).</p>
     *
     * @param morse the Morse string made of {@code .}, {@code -}, single spaces (letter gaps) and
     *              four-space runs (word gaps)
     * @return the freshly allocated clip list in play order (mutable, never {@code null})
     * @throws IllegalArgumentException if {@param morse} is {@code null}
     */
    public List<TimedClip> timeline(String morse) {
        if (morse == null) {
            throw new IllegalArgumentException("morse must not be null");
        }
        List<TimedClip> timeline = new ArrayList<>();
        String[] words = morse.split(WORD_SEPARATOR, -1);
        for (int wordIndex = 0; wordIndex < words.length; wordIndex++) {
            String word = words[wordIndex];
            if (word.isEmpty()) {
                continue;
            }
            addGap(timeline, wordIndex == 0, SoundClip.PAUSE_WORD, wordIndex, 0);
            String[] letters = word.split(LETTER_SEPARATOR, -1);
            for (int letterIndex = 0; letterIndex < letters.length; letterIndex++) {
                String letter = letters[letterIndex];
                if (letter.isEmpty()) {
                    continue;
                }
                addGap(timeline, letterIndex == 0, SoundClip.PAUSE_LETTER, wordIndex, letterIndex);
                addSymbols(timeline, letter, wordIndex, letterIndex);
            }
        }
        return timeline;
    }

    /**
     * Appends the clip for each symbol of a single letter, inserting {@link SoundClip#PAUSE_SYMBOL}
     * between consecutive characters.
     *
     * <p>The pause carries the index of the tone that follows it, so its {@code symbolIndex} is the
     * number of tones emitted so far in this letter; skipped characters emit no tone and do not
     * advance that count.</p>
     *
     * @param timeline    the list being built
     * @param letter      a single letter's Morse representation
     * @param wordIndex   zero-based index of the word containing this letter
     * @param letterIndex zero-based index of this letter within its word
     */
    private void addSymbols(List<TimedClip> timeline, String letter, int wordIndex, int letterIndex) {
        int toneCount = 0;
        for (int index = 0; index < letter.length(); index++) {
            if (index > 0) {
                timeline.add(new TimedClip(SoundClip.PAUSE_SYMBOL, wordIndex, letterIndex, toneCount));
            }
            char symbol = letter.charAt(index);
            if (symbol == '.') {
                timeline.add(new TimedClip(SoundClip.DOT, wordIndex, letterIndex, toneCount));
                toneCount++;
            } else if (symbol == '-') {
                timeline.add(new TimedClip(SoundClip.DASH, wordIndex, letterIndex, toneCount));
                toneCount++;
            }
        }
    }

    /**
     * Appends {@param gap} before the following tone when {@param isFirst} is {@code false}, so the
     * first element of its kind emits no leading gap. A gap carries {@code symbolIndex} 0, the
     * first symbol of the element that follows it.
     *
     * @param timeline   the list being built
     * @param isFirst    whether this element is the first of its kind (no preceding gap)
     * @param gap        the gap clip to emit before the tone, or nothing when {@param isFirst}
     * @param wordIndex  zero-based index of the word containing the following tone
     * @param letterIndex zero-based index of the letter containing the following tone
     */
    private void addGap(List<TimedClip> timeline, boolean isFirst, SoundClip gap, int wordIndex, int letterIndex) {
        if (!isFirst) {
            timeline.add(new TimedClip(gap, wordIndex, letterIndex, 0));
        }
    }
}
