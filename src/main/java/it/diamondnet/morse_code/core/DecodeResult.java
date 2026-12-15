package it.diamondnet.morse_code.core;

/**
 * Outcome of a decode operation: the decoded text plus any Morse tokens that could
 * not be mapped back to a symbol.
 *
 * @param text        the decoded text
 * @param skippedTokens Morse tokens that were not recognised and were skipped
 */
public record DecodeResult(String text, java.util.List<String> skippedTokens) {
}
