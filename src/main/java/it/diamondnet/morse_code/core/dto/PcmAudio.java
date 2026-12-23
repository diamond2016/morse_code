package it.diamondnet.morse_code.core.dto;

public record PcmAudio(
    short[] samples,
    int sampleRate
) {}  

