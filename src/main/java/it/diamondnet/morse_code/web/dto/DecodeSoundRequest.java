package it.diamondnet.morse_code.web.dto;

import org.springframework.web.multipart.MultipartFile;

/**
 * Multipart form values accepted by {@code POST /api/decode-sound}.
 *
 * @param source       the uploaded audio file; it must not be empty
 * @param targetFreqHz the optional CW tone center frequency in Hz; {@code null} selects 600 Hz
 */
public record DecodeSoundRequest(
        MultipartFile source,
        Integer targetFreqHz
) {
}
