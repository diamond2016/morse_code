package it.diamondnet.morse_code.web.dto;

import jakarta.validation.constraints.NotBlank;

import lombok.Data;

/**
 * Request body for {@code POST /api/decode}.
 */
@Data
public class DecodeRequest {

    /** Morse code to decode. Must not be blank. */
    @NotBlank(message = "morse is required")
    private String morse;
}
