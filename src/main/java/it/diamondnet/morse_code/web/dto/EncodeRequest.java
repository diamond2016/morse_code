package it.diamondnet.morse_code.web.dto;

import jakarta.validation.constraints.NotBlank;

import lombok.Data;

/**
 * Request body for {@code POST /api/encode}.
 */
@Data
public class EncodeRequest {

    /** Plain text to encode. Must not be blank. */
    @NotBlank(message = "text is required")
    private String text;
}
