package it.diamondnet.morse_code.core.audio.impl;

import it.diamondnet.morse_code.core.MorseDictionary;
import it.diamondnet.morse_code.core.audio.MorseSoundEncoder;
import it.diamondnet.morse_code.core.service.MorseAudioDecoderService;
import it.diamondnet.morse_code.core.service.MorseService;
import it.diamondnet.morse_code.core.service.MorseSoundService;
import it.diamondnet.morse_code.web.dto.DecodeResult;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.assertj.core.api.Assertions.assertThat;

class MorseAudioDecoderServiceImplTest {

    private static final int TONE_FREQUENCY_HZ = 600;

    @TempDir
    private Path tempDir;

    @Test
    void decodesAppGeneratedAbMp3At600Hz() throws IOException {
        MorseService morseService = new MorseService(new MorseDictionary());
        MorseSoundService soundService = new MorseSoundService(
                morseService, new MorseSoundEncoder(), new AudioMixerImpl());
        Path mp3 = tempDir.resolve("ab.mp3");
        Files.write(mp3, soundService.encodeSound("AB"));

        MorseAudioDecoderService decoder = new MorseAudioDecoderServiceImpl(
                new MorseAudioPreprocessorImpl(), new MorseEnvelopeDetectorImpl(), morseService);

        DecodeResult result = decoder.decodeAudio(mp3.toFile(), TONE_FREQUENCY_HZ);

        assertThat(result.text()).isEqualTo("AB");
        assertThat(result.skippedTokens()).isEmpty();
    }
}