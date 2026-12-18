package it.diamondnet.morse_code.web.controller;

import it.diamondnet.morse_code.core.DecodeResult;
import it.diamondnet.morse_code.core.MorseDictionary;
import it.diamondnet.morse_code.core.service.MorseService;
import it.diamondnet.morse_code.core.service.MorseSoundService;
import it.diamondnet.morse_code.web.dto.DecodeRequest;
import it.diamondnet.morse_code.web.dto.DecodeResponse;
import it.diamondnet.morse_code.web.dto.EncodeRequest;
import it.diamondnet.morse_code.web.dto.EncodeResponse;

import jakarta.validation.Valid;
import java.util.Map;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoints exposing the Morse encoder/decoder.
 */
@RestController
@RequestMapping("/api")
public class MorseController {

    private final MorseDictionary morseDictionary;
    private final MorseService morseService;
    private final MorseSoundService morseSoundService;

    /**
     * Creates a controller for the Morse API endpoints.
     *
     * @param morseDictionary    the canonical symbol-to-code table
     * @param morseService       the encode/decode service
     * @param morseSoundService  the Morse audio service
     */
    public MorseController(MorseDictionary morseDictionary, MorseService morseService, MorseSoundService morseSoundService) {
        this.morseDictionary = morseDictionary;
        this.morseService = morseService;
        this.morseSoundService = morseSoundService;
    }

    /**
     * Returns the canonical symbol-to-code table used by the encoder and decoder.
     *
     * @return the insertion-ordered, unmodifiable Morse dictionary
     */
    @GetMapping("/dictionary")
    @Operation(summary = "Get the Morse dictionary")
    @ApiResponse(responseCode = "200", description = "The symbol-to-Morse-code map")
    public Map<String, String> dictionary() {
        return morseDictionary.getCodeBySymbol();
    }

    /**
     * Encodes plain text into Morse code.
     *
     * @param request the text to encode
     * @return the Morse representation
     */
    @PostMapping("/encode")
    @Operation(summary = "Encode text to Morse code")
    @ApiResponse(responseCode = "200", description = "The Morse code", content = @Content(schema = @Schema(implementation = EncodeResponse.class)))
    public EncodeResponse encode(@Valid @RequestBody EncodeRequest request) {
        String morse = morseService.encode(request.getText());
        return new EncodeResponse(morse);
    }

    /**
     * Encodes plain text into Morse audio as a raw MP3 byte stream.
     *
     * @param request the text to encode
     * @return the MP3 bytes, served with the {@code audio/mpeg} content type
     */
    @PostMapping(value = "/encode-sound", produces = "audio/mpeg")
    @Operation(summary = "Encode text to Morse audio (MP3)")
    @ApiResponse(responseCode = "200", description = "MP3 audio",
            content = @Content(mediaType = "audio/mpeg", schema = @Schema(type = "string", format = "binary")))
    public byte[] encodeSound(@Valid @RequestBody EncodeRequest request) {
        return morseSoundService.encodeSound(request.getText());
    }

    /**
     * Decodes Morse code back into plain text.
     *
     * @param request the Morse code to decode
     * @return the decoded text and any skipped tokens
     */
    @PostMapping("/decode")
    @Operation(summary = "Decode Morse code to text")
    @ApiResponse(responseCode = "200", description = "The decoded text", content = @Content(schema = @Schema(implementation = DecodeResponse.class)))
    public DecodeResponse decode(@Valid @RequestBody DecodeRequest request) {
        DecodeResult result = morseService.decode(request.getMorse());
        return new DecodeResponse(result.text(), result.skippedTokens());
    }
}
