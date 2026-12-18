package it.diamondnet.morse_code.web.controller;

import it.diamondnet.morse_code.web.dto.DecodeRequest;
import it.diamondnet.morse_code.web.dto.EncodeRequest;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
