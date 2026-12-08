package com.jk24.audiobookcreator.processing;

import com.jk24.audiobookcreator.model.AudioQuality;

import java.util.List;

/**
 * Sampling rate, channel count and bit rate of an audio stream.
 * A value of zero or less means that it is unknown.
 */
record AudioFormat(int samplingRate, int channels, int bitRate) {

    /** The format of audio that nothing is known about. */
    static final AudioFormat UNKNOWN = new AudioFormat(0, 0, 0);

    /**
     * Sampling rates up to 48 kHz that the AAC encoder accepts, in ascending order. The audio quality presets
     * never ask for more.
     */
    private static final int[] AAC_SAMPLING_RATES = {8000, 11025, 12000, 16000, 22050, 24000, 32000, 44100, 48000};

    /**
     * Lowest bit rate ever written. AAC at the same bit rate as a very low
     * bit rate source sounds clearly worse than the source, and a bit rate
     * this low is more often a misread file than a real one.
     */
    static final int MIN_BIT_RATE = 32000;

    /**
     * Chooses the output format for an audiobook.
     * <p>
     * The quality preset sets the upper limit. Below it the output follows the best of the input files, since
     * a higher bit rate or sampling rate than the source has would only make the file larger. Two things take
     * the output slightly above a source: the bit rate is at least {@link #MIN_BIT_RATE}, and a sampling rate
     * the encoder does not accept is raised to the next one that it does. The output is mono when every
     * input is mono and stereo otherwise.
     * <p>
     * An input whose value is unknown may be better than the others, so it counts as reaching the limit of
     * the preset: a file without a known bit rate, such as FLAC, is not brought down to the bit rate of an
     * MP3 file beside it.
     *
     * @param inputs the formats of the input files
     */
    static AudioFormat forOutput(AudioQuality quality, List<AudioFormat> inputs) {
        int bitRate = MIN_BIT_RATE;
        int samplingRate = 0;
        boolean allMono = !inputs.isEmpty();
        for (AudioFormat input : inputs) {
            bitRate = Math.max(bitRate, input.bitRate() > 0 ? input.bitRate() : quality.getMaxBitRate());
            samplingRate = Math.max(samplingRate,
                    input.samplingRate() > 0 ? input.samplingRate() : quality.getMaxSamplingRate());
            allMono &= input.channels() == 1;
        }
        if (inputs.isEmpty()) {
            bitRate = quality.getMaxBitRate();
            samplingRate = quality.getMaxSamplingRate();
        }

        return new AudioFormat(
                acceptedSamplingRate(Math.min(samplingRate, quality.getMaxSamplingRate())),
                allMono ? 1 : 2,
                Math.min(bitRate, quality.getMaxBitRate()));
    }

    /**
     * Returns the lowest sampling rate the encoder accepts that is not below the wanted one.
     *
     * @param wanted a sampling rate no higher than the limit of an audio quality preset; the encoder accepts
     *        every such limit, so there is always a rate to return
     */
    private static int acceptedSamplingRate(int wanted) {
        for (int rate : AAC_SAMPLING_RATES) {
            if (rate >= wanted) {
                return rate;
            }
        }
        throw new IllegalArgumentException("No sampling rate of " + wanted + " Hz or more is accepted");
    }
}
