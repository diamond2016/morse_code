package it.diamondnet.morse_code.core.service;

import it.diamondnet.morse_code.core.DecodeResult;
import it.diamondnet.morse_code.core.MorseDictionary;
import it.diamondnet.morse_code.core.exception.MorseException;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/**
 * Encodes text to Morse code and decodes Morse code back to text.
 *
 * <p>The rules mirror the original Python implementation:</p>
 * <ul>
 *     <li>input text is upper-cased; unknown symbols are skipped;</li>
 *     <li>dots and dashes within a letter are joined directly; letters are separated by a single space;</li>
 *     <li>words are separated by four spaces;</li>
 *     <li>multiple whitespace runs are collapsed to a single space before encoding.</li>
 * </ul>
 *
 * <p>Decoding is the inverse: words are split on runs of four or more spaces and letters on runs of one or more
 * spaces. Tokens that map to no symbol are skipped and reported in the {@link DecodeResult}.</p>
 */
@Service
public class MorseService {

    /** Single space separating two letters within a word. */
    private static final String LETTER_SEPARATOR = " ";

    /** Four spaces separating two words. */
    private static final String WORD_SEPARATOR = "    ";

    /** Empty string constant, reused to avoid allocating on hot paths. */
    private static final String EMPTY = "";

    private final MorseDictionary dictionary;

    /**
     * @param dictionary the Morse lookup table
     */
    public MorseService(MorseDictionary dictionary) {
        this.dictionary = dictionary;
    }

    /**
     * Encodes text into Morse code.
     *
     * <p>Text is trimmed and any run of whitespace is collapsed to a single space. Characters that are not present in
     * the Morse table are skipped. Words are joined with four spaces.</p>
     *
     * @param text the plain-text input
     * @return the Morse representation, or an empty string when the text has no supported characters
     * @throws MorseException if {@param text} is {@code null}
     */
    public String encode(String text) {
        if (text == null) {
            throw new MorseException("text must not be null", HttpStatus.BAD_REQUEST);
        }
        String normalized = text.trim().replaceAll("\\s+", " ");
        if (normalized.isEmpty()) {
            return EMPTY;
        }

        StringBuilder encoded = new StringBuilder();
        for (String word : normalized.split(" ")) {
            StringBuilder wordMorse = new StringBuilder();
            for (int index = 0; index < word.length(); index++) {
                String symbol = String.valueOf(Character.toUpperCase(word.charAt(index)));
                Optional<String> code = dictionary.codeFor(symbol);
                if (code.isPresent()) {
                    if (wordMorse.length() > 0) {
                        wordMorse.append(LETTER_SEPARATOR);
                    }
                    wordMorse.append(code.get());
                }
            }
            appendWord(encoded, wordMorse, WORD_SEPARATOR);
        }
        return encoded.toString();
    }

    /**
     * Decodes Morse code back into text.
     *
     * <p>Words are separated by runs of four or more spaces; letters within a word by runs of one or more spaces.
     * Unrecognised tokens are skipped and returned in the {@link DecodeResult#skippedTokens()} list.</p>
     *
     * @param morse the Morse input
     * @return the decoded text together with any skipped tokens
     * @throws MorseException if {@param morse} is {@code null}
     */
    public DecodeResult decode(String morse) {
        if (morse == null) {
            throw new MorseException("morse must not be null", HttpStatus.BAD_REQUEST);
        }
        String normalized = morse.trim();
        if (normalized.isEmpty()) {
            return new DecodeResult(EMPTY, List.of());
        }

        StringBuilder decoded = new StringBuilder();
        List<String> skipped = new ArrayList<>();
        for (String word : normalized.split("\\s{4,}")) {
            StringBuilder wordText = new StringBuilder();
            for (String token : word.split("\\s+")) {
                Optional<String> symbol = dictionary.symbolFor(token);
                if (symbol.isPresent()) {
                    wordText.append(symbol.get());
                } else {
                    skipped.add(token);
                }
            }
            appendWord(decoded, wordText, LETTER_SEPARATOR);
        }
        return new DecodeResult(decoded.toString(), skipped);
    }

    /**
     * Appends a word to the accumulator, adding the given separator beforehand (unless this is the first word).
     *
     * @param result     the accumulator being built
     * @param word       the word text (may be empty when every symbol was unsupported)
     * @param separator  the text to insert before the word when the accumulator already holds content
     */
    private void appendWord(StringBuilder result, StringBuilder word, String separator) {
        if (word.length() == 0) {
            return;
        }
        if (result.length() > 0) {
            result.append(separator);
        }
        result.append(word);
    }
}
