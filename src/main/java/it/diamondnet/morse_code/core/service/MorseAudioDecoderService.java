package it.diamondnet.morse_code.core.service;

import it.diamondnet.morse_code.web.dto.DecodeResult;

import java.io.File;

public interface MorseAudioDecoderService {
    public DecodeResult decodeAudio(File source, int targetFreqHz);
}
