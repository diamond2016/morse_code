package it.diamondnet.morse_code.web.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Response body for {@code POST /api/encode}.
 */
@Getter
@AllArgsConstructor
public class EncodeResponse {

    /** The Morse code representation of the requested text. */
    private final String morse;
}
