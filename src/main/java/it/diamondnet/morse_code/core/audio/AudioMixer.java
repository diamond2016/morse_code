package it.diamondnet.morse_code.core.audio;

import java.util.List;

/**
 * Mixes an ordered list of {@link SoundClip} references into a single MP3 byte stream.
 *
 * <p>The mixer owns all audio work: it decodes each referenced clip, concatenates the raw samples
 * with the timing that the source clips already encode, and encodes the result to MP3. The sequence
 * passed to {@link #mix(List)} only names the clips in play order; every timing rule (dot, dash,
 * and the one-, three-, and seven-unit pauses) lives inside the clips themselves.</p>
 *
 * <p>Implementations may allocate scratch files or external resources while mixing; callers should
 * treat the returned array as an owned, immutable result.</p>
 *
 * @see MorseSoundEncoder
 * @see it.diamondnet.morse_code.core.audio.impl.AudioMixerImpl
 */
public interface AudioMixer {

    /**
     * Mixes {@param sequence} into a single MP3 byte stream.
     *
     * <p>Decodes every clip in {@param sequence}, concatenates the decoded samples in order, and
     * encodes the combined stream to MP3. Each clip is decoded once per mix, so a clip appearing
     * several times in the sequence is decoded several times.</p>
     *
     * @param sequence the ordered clip list to mix, as produced by
     *                 {@link MorseSoundEncoder#sequence(String)}
     * @return the MP3 bytes (never {@code null})
     * @throws it.diamondnet.morse_code.core.exception.MorseException if a clip cannot be decoded
     * or encoded
     */
    byte[] mix(List<SoundClip> sequence);
}
