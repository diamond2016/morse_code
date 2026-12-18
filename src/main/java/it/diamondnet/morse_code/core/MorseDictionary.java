package it.diamondnet.morse_code.core;

import java.io.IOException;
import java.io.InputStream;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

import lombok.Getter;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

/**
 * Immutable lookup table that maps a single symbol (letter, digit or punctuation)
 * to its Morse code representation, and vice versa.
 *
 * <p>The table is loaded once from {@code morse.json} on the classpath, preserving
 * the file's key order. Preserving order matters for decoding: when two symbols
 * share the same Morse code, the first entry in the file wins. This matches the
 * behaviour of the original Python implementation, which returns the first matching
 * key from an insertion-ordered dictionary.</p>
 */
@Component
public class MorseDictionary {

    /** Path of the Morse table on the classpath. */
    private static final String MORSE_RESOURCE = "/morse.json";

    /**
     * -- GETTER --
     *  Returns the insertion-ordered, unmodifiable symbol-to-code table.
     *
     * @return the canonical Morse symbol map
     */
    @Getter
    private final Map<String, String> codeBySymbol;
    private final Map<String, String> symbolByCode;

    /**
     * Loads and indexes the Morse table from {@code morse.json}.
     */
    public MorseDictionary() {
        Map<String, String> loaded = load();
        this.codeBySymbol = Collections.unmodifiableMap(loaded);
        this.symbolByCode = buildReverseIndex(loaded);
    }

    /**
     * Loads the raw symbol-to-code map from the classpath resource.
     *
     * @return the parsed, insertion-ordered map
     * @throws IllegalStateException if the resource is missing or empty
     */
    private Map<String, String> load() {
        try (InputStream is = getClass().getResourceAsStream(MORSE_RESOURCE)) {
            if (is == null) {
                throw new IllegalStateException("Missing " + MORSE_RESOURCE + " on the classpath");
            }
            Map<String, String> parsed = new ObjectMapper().readValue(is, new TypeReference<LinkedHashMap<String, String>>() {});
            if (parsed.isEmpty()) {
                throw new IllegalStateException(MORSE_RESOURCE + " contains no entries");
            }
            return parsed;
        } catch (IOException e) {
            throw new IllegalStateException("Unable to load " + MORSE_RESOURCE, e);
        }
    }

    /**
     * Builds the code-to-symbol reverse index. The first symbol wins for a given code,
     * so symbols that share a code keep the file's precedence order.
     *
     * @param codeBySymbol the forward map
     * @return an unmodifiable reverse index
     */
    private Map<String, String> buildReverseIndex(Map<String, String> codeBySymbol) {
        Map<String, String> reverse = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : codeBySymbol.entrySet()) {
            reverse.putIfAbsent(entry.getValue(), entry.getKey());
        }
        return Collections.unmodifiableMap(reverse);
    }

    /**
     * Looks up the Morse code for a symbol.
     *
     * @param symbol a single character, already upper-cased by the caller
     * @return the Morse representation, or {@link Optional#empty()} when unsupported
     */
    public Optional<String> codeFor(String symbol) {
        return Optional.ofNullable(codeBySymbol.get(symbol));
    }

    /**
     * Looks up the symbol for a Morse token.
     *
     * @param morse a Morse token made of dots and dashes
     * @return the matching symbol, or {@link Optional#empty()} when unknown
     */
    public Optional<String> symbolFor(String morse) {
        return Optional.ofNullable(symbolByCode.get(morse));
    }

    /**
     * @return the number of supported symbols
     */
    public int size() {
        return codeBySymbol.size();
    }
}
