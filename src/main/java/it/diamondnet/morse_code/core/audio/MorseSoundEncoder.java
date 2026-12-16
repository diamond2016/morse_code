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
 * <p>The returned list is freshly allocated on every call and is mutable; callers that need an
 * immutable view should wrap it.</p>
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
     * characters other than {@code .} and {@code -} are skipped.</p>
     *
     * @param morse the Morse string made of {@code .}, {@code -}, single spaces (letter gaps) and
     *              four-space runs (word gaps)
     * @return the freshly allocated clip list in play order (mutable, never {@code null})
     * @throws IllegalArgumentException if {@param morse} is {@code null}
     */
    public List<SoundClip> sequence(String morse) {
        if (morse == null) {
            throw new IllegalArgumentException("morse must not be null");
        }
        List<SoundClip> sequence = new ArrayList<>();
        String[] words = morse.split(WORD_SEPARATOR, -1);
        for (int wordIndex = 0; wordIndex < words.length; wordIndex++) {
            String word = words[wordIndex];
            if (word.isEmpty()) {
                continue;
            }
            addGap(sequence, wordIndex == 0, SoundClip.PAUSE_WORD);
            String[] letters = word.split(LETTER_SEPARATOR, -1);
            for (int letterIndex = 0; letterIndex < letters.length; letterIndex++) {
                String letter = letters[letterIndex];
                if (letter.isEmpty()) {
                    continue;
                }
                addGap(sequence, letterIndex == 0, SoundClip.PAUSE_LETTER);
                addSymbols(sequence, letter);
            }
        }
        return sequence;
    }

    /**
     * Appends the clip for each symbol of a single letter, inserting {@link SoundClip#PAUSE_SYMBOL}
     * between consecutive symbols.
     *
     * @param sequence the list being built
     * @param letter   a single letter's Morse representation
     */
    private void addSymbols(List<SoundClip> sequence, String letter) {
        for (int index = 0; index < letter.length(); index++) {
            char symbol = letter.charAt(index);
            if (index > 0) {
                sequence.add(SoundClip.PAUSE_SYMBOL);
            }
            addTone(sequence, symbol);
        }
    }

    /**
     * Appends {@link SoundClip#DOT} for {@code .} or {@link SoundClip#DASH} for {@code -},
     * skipping any other character.
     *
     * @param sequence the list being built
     * @param symbol   the Morse symbol to play
     */
    private void addTone(List<SoundClip> sequence, char symbol) {
        if (symbol == '.') {
            sequence.add(SoundClip.DOT);
        } else if (symbol == '-') {
            sequence.add(SoundClip.DASH);
        }
    }

    /**
     * Appends {@param gap} before the following tone when {@param isFirst} is {@code false}, so the
     * first element of its kind emits no leading gap.
     *
     * @param sequence the list being built
     * @param isFirst  whether this element is the first of its kind (no preceding gap)
     * @param gap      the gap clip to emit before the tone, or nothing when {@param isFirst}
     */
    private void addGap(List<SoundClip> sequence, boolean isFirst, SoundClip gap) {
        if (!isFirst) {
            sequence.add(gap);
        }
    }
}
