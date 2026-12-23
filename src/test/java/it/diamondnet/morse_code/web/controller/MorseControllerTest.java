package it.diamondnet.morse_code.web.controller;

import it.diamondnet.morse_code.core.service.MorseAudioDecoderService;
import it.diamondnet.morse_code.web.dto.DecodeRequest;
import it.diamondnet.morse_code.web.dto.DecodeResult;
import it.diamondnet.morse_code.web.dto.EncodeRequest;

import java.io.File;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integration tests for {@link MorseController}.
 */
@SpringBootTest
@AutoConfigureMockMvc
class MorseControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private MorseAudioDecoderService morseAudioDecoderService;

    /** HTTP status code returned when a request is rejected as bad. */
    private static final int BAD_REQUEST_STATUS = 400;

    @Test
    void dictionaryReturnsCanonicalSymbolMap() throws Exception {
        mockMvc.perform(get("/api/dictionary"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.A").value(".-"))
                .andExpect(jsonPath("$['?']").value("..--.."));
    }

    @Test
    void encodeReturnsMorse() throws Exception {
        EncodeRequest request = new EncodeRequest();
        request.setText("HI");

        mockMvc.perform(post("/api/encode")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.morse").value(".... .."));
    }

    @Test
    void encodeSoundReturnsMp3() throws Exception {
        EncodeRequest request = new EncodeRequest();
        request.setText("HI");

        mockMvc.perform(post("/api/encode-sound")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.parseMediaType("audio/mpeg")))
                .andExpect(result -> assertThat(result.getResponse().getContentAsByteArray()).isNotEmpty());
    }

    @Test
    void encodeSyncReturnsTimeline() throws Exception {
        EncodeRequest request = new EncodeRequest();
        request.setText("HI");

        mockMvc.perform(post("/api/encode-sync")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.morse").value(".... .."))
                .andExpect(jsonPath("$.unitMs").value(100))
                .andExpect(jsonPath("$.durationMs").value(1300))
                .andExpect(jsonPath("$.events.length()").value(11))
                .andExpect(jsonPath("$.events[0].kind").value("DOT"))
                .andExpect(jsonPath("$.events[0].symbol").value("."))
                .andExpect(jsonPath("$.events[0].startMs").value(0))
                .andExpect(jsonPath("$.events[0].endMs").value(100))
                .andExpect(jsonPath("$.events[1].kind").value("PAUSE_SYMBOL"))
                .andExpect(jsonPath("$.events[1].startMs").value(100))
                .andExpect(jsonPath("$.events[1].endMs").value(200))
                .andExpect(jsonPath("$.events[7].kind").value("PAUSE_LETTER"))
                .andExpect(jsonPath("$.events[7].startMs").value(700))
                .andExpect(jsonPath("$.events[7].endMs").value(1000))
                .andExpect(jsonPath("$.events[10].kind").value("DOT"))
                .andExpect(jsonPath("$.events[10].endMs").value(1300));
    }

    @Test
    void encodeSyncRejectsBlankText() throws Exception {
        EncodeRequest request = new EncodeRequest();
        request.setText("");

        mockMvc.perform(post("/api/encode-sync")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void encodeSyncRejectsNoEncodableCharacters() throws Exception {
        EncodeRequest request = new EncodeRequest();
        request.setText("~~~");

        mockMvc.perform(post("/api/encode-sync")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void encodeSoundRejectsBlankText() throws Exception {
        EncodeRequest request = new EncodeRequest();
        request.setText("");

        mockMvc.perform(post("/api/encode-sound")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void decodeReturnsTextAndSkippedTokens() throws Exception {
        DecodeRequest request = new DecodeRequest();
        request.setMorse(".... .. ..-....");

        mockMvc.perform(post("/api/decode")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.text").value("HI"))
                .andExpect(jsonPath("$.skippedTokens[0]").value("..-...."));
    }

    @Test
    void decodeSoundAcceptsUploadedAudioAndDeletesTemporaryFile() throws Exception {
        byte[] audioBytes = {1, 2, 3};
        MockMultipartFile source = new MockMultipartFile("source", "tone.wav", "audio/wav", audioBytes);
        when(morseAudioDecoderService.decodeAudio(any(File.class), eq(600)))
                .thenAnswer(invocation -> {
                    File uploadedFile = invocation.getArgument(0);
                    assertThat(uploadedFile).exists();
                    assertThat(uploadedFile.length()).isEqualTo(audioBytes.length);
                    return new DecodeResult("HI", List.of("..-...."));
                });

        mockMvc.perform(multipart("/api/decode-sound").file(source))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.text").value("HI"))
                .andExpect(jsonPath("$.skippedTokens[0]").value("..-...."));

        ArgumentCaptor<File> uploadedFile = ArgumentCaptor.forClass(File.class);
        verify(morseAudioDecoderService).decodeAudio(uploadedFile.capture(), eq(600));
        assertThat(uploadedFile.getValue()).doesNotExist();
    }

    @Test
    void decodeSoundRejectsFrequencyOutsideSupportedRange() throws Exception {
        MockMultipartFile source = new MockMultipartFile("source", "tone.wav", "audio/wav", new byte[]{1});

        mockMvc.perform(multipart("/api/decode-sound").file(source).param("targetFreqHz", "0"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void encodeRejectsBlankText() throws Exception {
        EncodeRequest request = new EncodeRequest();
        request.setText("");

        mockMvc.perform(post("/api/encode")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(BAD_REQUEST_STATUS));
    }
}
