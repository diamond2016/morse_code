package it.diamondnet.morse_code.web.controller;

import tools.jackson.databind.ObjectMapper;
import it.diamondnet.morse_code.web.dto.DecodeRequest;
import it.diamondnet.morse_code.web.dto.EncodeRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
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
                .andExpect(jsonPath("$.status").value(400));
    }
}
