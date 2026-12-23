package it.diamondnet.morse_code.core.service;

import it.diamondnet.morse_code.core.DecodeResult;

import java.io.File;

public interface MorseAudioDecoderService {
    public DecodeResult decodeAudio(File source, int targetFreqHz);
}
