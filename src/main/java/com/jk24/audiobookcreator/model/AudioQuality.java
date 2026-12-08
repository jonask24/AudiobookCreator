package com.jk24.audiobookcreator.model;

/**
 * The audio quality presets a user can choose between.
 * <p>
 * A preset is an upper limit, not a target. Where the source files are below
 * the limit the audiobook follows the source files, since a higher bit rate
 * or sampling rate than the source has would only make the file larger.
 */
public enum AudioQuality {

    /** Up to 128 kbit/s and 44.1 kHz, which keeps the quality of nearly every source of speech. */
    BEST("Best", 128_000, 44_100),

    /** Up to 64 kbit/s and 22.05 kHz: smaller files that still sound good for speech. */
    BALANCED("Balanced", 64_000, 22_050);

    private final String displayName;
    private final int maxBitRate;
    private final int maxSamplingRate;

    AudioQuality(String displayName, int maxBitRate, int maxSamplingRate) {
        this.displayName = displayName;
        this.maxBitRate = maxBitRate;
        this.maxSamplingRate = maxSamplingRate;
    }

    /**
     * Returns the highest bit rate this preset writes, in bits per second.
     */
    public int getMaxBitRate() {
        return maxBitRate;
    }

    /**
     * Returns the highest sampling rate this preset writes, in Hz.
     */
    public int getMaxSamplingRate() {
        return maxSamplingRate;
    }

    /**
     * Returns the name shown to the user.
     */
    @Override
    public String toString() {
        return displayName;
    }
}
