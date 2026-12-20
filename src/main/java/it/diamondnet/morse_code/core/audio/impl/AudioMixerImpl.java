package it.diamondnet.morse_code.core.audio.impl;

import it.diamondnet.morse_code.core.audio.AudioMixer;
import it.diamondnet.morse_code.core.audio.SoundClip;
import it.diamondnet.morse_code.core.exception.MorseException;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import ws.schild.jave.Encoder;
import ws.schild.jave.MultimediaObject;
import ws.schild.jave.encode.AudioAttributes;
import ws.schild.jave.encode.EncodingAttributes;

/**
 * {@link AudioMixer} backed by JAVE2 and its bundled FFmpeg build.
 *
 * <p>It decodes each clip's classpath MP3 to 16-bit, 44.1&nbsp;kHz, mono PCM (resampling to the
 * target rate so clips recorded at different sample rates line up), concatenates the samples in
 * play order, and encodes the combined stream to MP3 with the LAME codec. Because every clip is
 * decoded once per mix, the timing rules live entirely inside the source clips.</p>
 *
 * <p>Each {@link Encoder} and every scratch file is created and discarded for a single
 * {@link #mix(List)} call, so an instance is safe to share across threads. The bundled FFmpeg
 * binary is resolved through JAVE2's locator, so no system FFmpeg is required.</p>
 *
 * @see AudioMixer
 * @see SoundClip
 */
@Component
public class AudioMixerImpl implements AudioMixer {

    /** Sample rate of the combined audio, in Hz. */
    private static final int SAMPLE_RATE = 44100;

    /** Number of channels (mono) for the combined audio. */
    private static final int CHANNELS = 1;

    /** Bit depth of the combined PCM, in bits. */
    private static final int PCM_BITS_PER_SAMPLE = 16;

    /** Bytes per PCM sample: {@code PCM_BITS_PER_SAMPLE / 8}. */
    private static final int BYTES_PER_SAMPLE = 2;

    /** RIFF header size before the first {@code data} chunk, in bytes. */
    private static final int WAV_RIFF_HEADER_SIZE = 36;

    /** Size of the {@code fmt} chunk of a PCM WAV file, in bytes. */
    private static final int WAV_FORMAT_CHUNK_SIZE = 16;

    /** {@code audioFormat} field of a PCM {@code fmt} chunk. */
    private static final short WAV_FORMAT_PCM = 1;

    /** Bit rate of the output MP3, in bits per second. */
    private static final int MP3_BIT_RATE = 192_000;

    /** Length in bytes of a WAV chunk identifier (for example {@code data}). */
    private static final int CHUNK_ID_LENGTH = 4;

    /** Size in bytes of a WAV chunk header: a 4-byte identifier plus a 32-bit size. */
    private static final int CHUNK_HEADER_SIZE = 8;

    /** Mask keeping the lowest 8 bits when writing a little-endian byte. */
    private static final int MASK_8BIT = 0xFF;

    /** Bit shifts for the second, third and fourth little-endian bytes of a 32-bit value. */
    private static final int SHIFT_8 = 8;
    private static final int SHIFT_16 = 16;
    private static final int SHIFT_24 = 24;

    /** {@inheritDoc} */
    @Override
    public byte[] mix(List<SoundClip> sequence) {
        int totalSamples = 0;
        int[] offsets = new int[sequence.size()];
        short[][] decodedClips = new short[sequence.size()][];
        for (int index = 0; index < sequence.size(); index++) {
            offsets[index] = totalSamples;
            decodedClips[index] = decodePcm(sequence.get(index));
            totalSamples += decodedClips[index].length;
        }
        short[] combined = new short[totalSamples];
        for (int index = 0; index < sequence.size(); index++) {
            short[] pcm = decodedClips[index];
            System.arraycopy(pcm, 0, combined, offsets[index], pcm.length);
        }
        File wav = null;
        File mp3 = null;
        try {
            wav = File.createTempFile("morse-mix", ".wav");
            mp3 = File.createTempFile("morse-out", ".mp3");
            wav.deleteOnExit();
            mp3.deleteOnExit();
            writeWav(wav, combined);
            encodeMp3(wav, mp3);
            return Files.readAllBytes(mp3.toPath());
        } catch (IOException e) {
            throw new MorseException("Failed to mix Morse audio", HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Decodes {@param clip} to 16-bit, 44.1&nbsp;kHz, mono PCM samples.
     *
     * <p>The MP3 is decoded with JAVE2 into a temporary WAV file, whose {@code data} chunk is read
     * back. The target rate resamples any clip recorded at a different sample rate to
     * {@code 44100&nbsp;Hz} so all clips line up.</p>
     *
     * <p>Package-private so the calibration test can measure decoded durations through the exact
     * path {@link #mix(List)} uses.</p>
     *
     * @param clip the clip to decode
     * @return the little-endian signed 16-bit samples (never {@code null})
     * @throws MorseException if the clip cannot be decoded
     */
    short[] decodePcm(SoundClip clip) {
        AudioAttributes audio = new AudioAttributes();
        audio.setCodec("pcm_s16le");
        audio.setSamplingRate(SAMPLE_RATE);
        audio.setChannels(CHANNELS);
        EncodingAttributes attributes = new EncodingAttributes();
        attributes.setOutputFormat("wav");
        attributes.setAudioAttributes(audio);
        File wav = null;
        File source = null;
        try {
            wav = File.createTempFile("morse-dec", ".wav");
            source = File.createTempFile("morse-src", ".mp3");
            wav.deleteOnExit();
            source.deleteOnExit();
            try (InputStream input = getClass().getResourceAsStream(clip.classpath())) {
                if (input == null) {
                    throw new MorseException("Missing clip " + clip.classpath(), HttpStatus.INTERNAL_SERVER_ERROR);
                }
                Files.write(source.toPath(), input.readAllBytes());
            }
            new Encoder().encode(new MultimediaObject(source), wav, attributes);
            return readPcmFromWav(Files.readAllBytes(wav.toPath()));
        } catch (Exception e) {
            throw new MorseException("Failed to decode " + clip.filename(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Extracts the signed 16-bit samples from the {@code data} chunk of {@param bytes}.
     *
     * <p>Iterates the WAV chunks so the optional {@code LIST} metadata chunk emitted by FFmpeg
     * between {@code fmt} and {@code data} is skipped. The audio is little-endian.</p>
     *
     * @param bytes the decoded WAV bytes
     * @return the samples (never {@code null})
     * @throws MorseException if the {@code data} chunk is missing
     */
    private short[] readPcmFromWav(byte[] bytes) {
        ByteBuffer buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
        buffer.position(WAV_RIFF_HEADER_SIZE);
        while (buffer.position() + CHUNK_HEADER_SIZE <= buffer.limit()) {
            String id = readChunkId(buffer);
            int size = buffer.getInt();
            if ("data".equals(id)) {
                short[] samples = new short[size / BYTES_PER_SAMPLE];
                buffer.asShortBuffer().get(samples);
                return samples;
            }
            buffer.position(buffer.position() + size + (size & 1));
        }
        throw new MorseException("Decoded WAV has no data chunk", HttpStatus.INTERNAL_SERVER_ERROR);
    }

    /**
     * Reads the four-character identifier of the chunk at the buffer position, advancing the
     * position past it.
     *
     * @param buffer the buffer positioned at the chunk identifier
     * @return the chunk identifier, for example {@code data}
     */
    private String readChunkId(ByteBuffer buffer) {
        byte[] idBytes = new byte[CHUNK_ID_LENGTH];
        buffer.get(idBytes);
        return new String(idBytes, StandardCharsets.US_ASCII);
    }

    /**
     * Writes {@param samples} to {@param file} as a little-endian PCM WAV file.
     *
     * @param file the destination file
     * @param samples the 16-bit mono samples to write
     * @throws IOException if writing fails
     */
    private void writeWav(File file, short[] samples) throws IOException {
        int dataSize = samples.length * BYTES_PER_SAMPLE;
        int byteRate = SAMPLE_RATE * CHANNELS * BYTES_PER_SAMPLE;
        try (OutputStream output = Files.newOutputStream(file.toPath())) {
            writeAscii(output, "RIFF");
            writeInt32(output, WAV_RIFF_HEADER_SIZE + dataSize);
            writeAscii(output, "WAVE");
            writeAscii(output, "fmt ");
            writeInt32(output, WAV_FORMAT_CHUNK_SIZE);
            writeShort(output, WAV_FORMAT_PCM);
            writeShort(output, (short) CHANNELS);
            writeInt32(output, SAMPLE_RATE);
            writeInt32(output, byteRate);
            writeShort(output, (short) (CHANNELS * BYTES_PER_SAMPLE));
            writeShort(output, (short) PCM_BITS_PER_SAMPLE);
            writeAscii(output, "data");
            writeInt32(output, dataSize);
            ByteBuffer pcm = ByteBuffer.wrap(new byte[samples.length * BYTES_PER_SAMPLE]).order(ByteOrder.LITTLE_ENDIAN);
            pcm.asShortBuffer().put(samples);
            output.write(pcm.array());
        }
    }

    /**
     * Encodes {@param source} to MP3 with the LAME codec at {@link #MP3_BIT_RATE} kbps.
     *
     * @param source the source WAV file
     * @param target the destination MP3 file
     * @throws MorseException if encoding fails
     */
    private void encodeMp3(File source, File target) {
        AudioAttributes audio = new AudioAttributes();
        audio.setCodec("libmp3lame");
        audio.setBitRate(MP3_BIT_RATE);
        audio.setSamplingRate(SAMPLE_RATE);
        audio.setChannels(CHANNELS);
        EncodingAttributes attributes = new EncodingAttributes();
        attributes.setOutputFormat("mp3");
        attributes.setAudioAttributes(audio);
        try {
            new Encoder().encode(new MultimediaObject(source), target, attributes);
        } catch (Exception e) {
            throw new MorseException("Failed to encode MP3", HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Writes {@param text} to {@param output} as ASCII, little-endian.
     *
     * @param output the destination stream
     * @param text the four-character chunk identifier to write
     * @throws IOException if writing fails
     */
    private static void writeAscii(OutputStream output, String text) throws IOException {
        output.write(text.getBytes(StandardCharsets.US_ASCII));
    }

    /**
     * Writes {@param value} as a little-endian 32-bit integer.
     *
     * @param output the destination stream
     * @param value the value to write
     * @throws IOException if writing fails
     */
    private static void writeInt32(OutputStream output, int value) throws IOException {
        output.write(value & MASK_8BIT);
        output.write((value >> SHIFT_8) & MASK_8BIT);
        output.write((value >> SHIFT_16) & MASK_8BIT);
        output.write((value >> SHIFT_24) & MASK_8BIT);
    }

    /**
     * Writes {@param value} as a little-endian 16-bit integer.
     *
     * @param output the destination stream
     * @param value the value to write
     * @throws IOException if writing fails
     */
    private static void writeShort(OutputStream output, short value) throws IOException {
        output.write(value & MASK_8BIT);
        output.write((value >> SHIFT_8) & MASK_8BIT);
    }
}
