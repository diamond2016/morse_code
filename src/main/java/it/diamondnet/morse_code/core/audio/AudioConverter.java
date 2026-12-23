package it.diamondnet.morse_code.core.audio;

import ws.schild.jave.Encoder;
import ws.schild.jave.MultimediaObject;
import ws.schild.jave.encode.AudioAttributes;
import ws.schild.jave.encode.EncodingAttributes;

import java.io.File;

public class AudioConverter {

    public void convertToPcm(
            File source,
            File target
    ) throws Exception {

        AudioAttributes audio = new AudioAttributes();

        audio.setCodec("pcm_s16le");
        audio.setChannels(1);
        audio.setSamplingRate(16000);

        EncodingAttributes attrs =
                new EncodingAttributes();

        attrs.setOutputFormat("wav");
        attrs.setAudioAttributes(audio);

        new Encoder().encode(
                new MultimediaObject(source),
                target,
                attrs
        );
    }

    public static void main(String[] args) {
        // Main method implementation
        AudioConverter converter = new AudioConverter();
        try {
            converter.convertToPcm(new File("test.mp3"), new File("test.wav"));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}