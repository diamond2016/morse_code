package it.diamondnet.morse_code.web.dto;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Response body for {@code POST /api/decode}.
 */
@Getter
@AllArgsConstructor
public class DecodeResponse {

    /** The decoded plain text. */
    private final String text;

    /** Morse tokens that could not be mapped to a symbol and were skipped. */
    private final List<String> skippedTokens;
}
