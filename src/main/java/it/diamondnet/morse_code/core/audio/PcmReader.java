package it.diamondnet.morse_code.core.audio;


import java.nio.ByteBuffer;
import java.nio.ByteOrder;

public class PcmReader {

    public static short[] decode(byte[] pcmBytes) {

        if (pcmBytes.length % 2 != 0) {
            throw new IllegalArgumentException(
                "Invalid PCM data length"
            );
        }

        ByteBuffer buffer = ByteBuffer
                .wrap(pcmBytes)
                .order(ByteOrder.LITTLE_ENDIAN);

        short[] samples =
                new short[pcmBytes.length / 2];

        for (int i = 0; i < samples.length; i++) {
            samples[i] = buffer.getShort();
        }

        return samples;
    }

    public static double calculateRms(
        short[] samples,
        int start,
        int length
    ) {
    if (length <= 0
            || start < 0
            || start > samples.length
            || length > samples.length - start) {
        throw new IllegalArgumentException(
                "Invalid sample window"
        );
    }

    double sum = 0;

    for (int i = start; i < start + length; i++) {

        double value = samples[i] / 32768.0;

        sum += value * value;
    }

    return Math.sqrt(sum / length);
}
}