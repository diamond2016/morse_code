package it.diamondnet.morse_code.web.controller;

import it.diamondnet.morse_code.core.MorseDictionary;
import it.diamondnet.morse_code.core.exception.MorseException;
import it.diamondnet.morse_code.core.service.MorseAudioDecoderService;
import it.diamondnet.morse_code.core.service.MorseService;
import it.diamondnet.morse_code.core.service.MorseSoundService;
import it.diamondnet.morse_code.core.service.MorseSyncService;
import it.diamondnet.morse_code.web.dto.DecodeRequest;
import it.diamondnet.morse_code.web.dto.DecodeResponse;
import it.diamondnet.morse_code.web.dto.DecodeResult;
import it.diamondnet.morse_code.web.dto.DecodeSoundRequest;
import it.diamondnet.morse_code.web.dto.EncodeRequest;
import it.diamondnet.morse_code.web.dto.EncodeResponse;
import it.diamondnet.morse_code.web.dto.EncodeSyncResponse;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import jakarta.validation.Valid;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoints exposing the Morse encoder/decoder.
 */
@Slf4j
@RequiredArgsConstructor
@RestController
@RequestMapping("/api")
public class MorseController {

    private static final int DEFAULT_TARGET_FREQUENCY_HZ = 600;
    private static final int MAX_TARGET_FREQUENCY_HZ = 3950;

    private final MorseDictionary morseDictionary;
    private final MorseService morseService;
    private final MorseSoundService morseSoundService;
    private final MorseSyncService morseSyncService;
    private final MorseAudioDecoderService morseAudioDecoderService;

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
     * Encodes plain text into a synchronized Morse playback timeline.
     *
     * <p>The timeline describes the same clip sequence played by {@code POST /api/encode-sound},
     * so a client can fetch both in parallel and highlight the Morse text while the audio plays.
     * The time unit is fixed at 100 ms; a speed parameter is not supported yet, since the
     * pre-recorded clips have fixed durations.</p>
     *
     * @param request the text to encode
     * @return the Morse representation and its timed playback events
     */
    @PostMapping("/encode-sync")
    @Operation(summary = "Encode text to a synchronized Morse audio timeline",
            description = "Returns the Morse code and the timed events that synchronize text highlighting "
                    + "with the MP3 from POST /api/encode-sound. The time unit is fixed at 100 ms; "
                    + "a speed parameter is not supported yet.")
    @ApiResponse(responseCode = "200", description = "The synchronized timeline",
            content = @Content(schema = @Schema(implementation = EncodeSyncResponse.class)))
    public EncodeSyncResponse encodeSync(@Valid @RequestBody EncodeRequest request) {
        return morseSyncService.encodeSync(request.getText());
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

    /**
     * Decodes the uploaded audio using the requested tone frequency.
     *
     * <p>The multipart {@code source} is staged as a temporary file for the service and deleted
     * after decoding, including when decoding fails. An omitted {@code targetFreqHz} defaults to
     * 600 Hz; accepted frequencies range from 1 to 3950 Hz.</p>
     *
     * @param request the multipart upload and optional target tone frequency
     * @return the decoded text and any skipped tokens
     * @throws IOException if the upload cannot be staged or its temporary file cannot be deleted
     */
    @PostMapping(value = "/decode-sound", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Decode Morse code from an audio file",
            description = "Accepts multipart field 'source' and optional 'targetFreqHz' (default 600 Hz; range 1–3950 Hz). "
                    + "The staged upload is deleted after decoding.")
    @ApiResponse(responseCode = "200", description = "The decoded text",
            content = @Content(schema = @Schema(implementation = DecodeResponse.class)))
    public DecodeResponse decodeSound(@ModelAttribute DecodeSoundRequest request) throws IOException {
        if (request.source() == null || request.source().isEmpty()) {
            throw new MorseException("source audio file is required", HttpStatus.BAD_REQUEST);
        }

        int targetFreqHz = request.targetFreqHz() == null
                ? DEFAULT_TARGET_FREQUENCY_HZ
                : request.targetFreqHz();
        if (targetFreqHz < 1 || targetFreqHz > MAX_TARGET_FREQUENCY_HZ) {
            throw new MorseException("targetFreqHz must be between 1 and "
                    + MAX_TARGET_FREQUENCY_HZ + " Hz", HttpStatus.BAD_REQUEST);
        }

        Path uploadedFile = Files.createTempFile("morse-upload-", ".audio");
        try {
            request.source().transferTo(uploadedFile);
            DecodeResult result = morseAudioDecoderService.decodeAudio(uploadedFile.toFile(), targetFreqHz);
            log.info("Decoded text: {}, skipped tokens: {}", result.text(), result.skippedTokens());
            return new DecodeResponse(result.text(), result.skippedTokens());
        } finally {
            Files.deleteIfExists(uploadedFile);
        }
    }
}
