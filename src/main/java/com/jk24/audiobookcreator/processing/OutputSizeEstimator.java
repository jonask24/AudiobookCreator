package com.jk24.audiobookcreator.processing;

import com.jk24.audiobookcreator.model.AudioQuality;

import java.io.File;
import java.util.List;

/**
 * Estimates how large the finished audiobook will be. It uses the same rules
 * for the output format as the processing itself, so the estimate follows
 * both the chosen audio quality and the quality of the input files.
 */
public final class OutputSizeEstimator {

    /** The finished file is slightly larger than the audio alone: container data and encoder variation. */
    private static final double CONTAINER_OVERHEAD = 1.03;

    private static final int BITS_PER_BYTE = 8;
    private static final int MILLISECONDS_PER_SECOND = 1000;

    private OutputSizeEstimator() {
    }

    /**
     * Estimates the size of the M4B file that the given input files produce.
     * The files are read to find their length and quality, which takes a
     * moment for files not seen before, so this must not be called on the
     * user interface thread.
     *
     * @return the estimated size in bytes, or 0 if there are no input files
     */
    public static long estimateBytes(List<File> inputFiles, AudioQuality quality) {
        if (inputFiles.isEmpty()) {
            return 0;
        }
        List<AudioFileInfo> inputs = AudioFileInfo.readAll(inputFiles);
        AudioFormat outputFormat = AudioFormat.forOutput(quality, inputs.stream().map(AudioFileInfo::format).toList());
        return (long) (audioBytes(inputs, outputFormat) * CONTAINER_OVERHEAD);
    }

    /**
     * Returns the expected size of the audio once it is encoded in the
     * output format. A file of unknown length counts with its current size.
     */
    static long audioBytes(List<AudioFileInfo> inputs, AudioFormat outputFormat) {
        long bytes = 0;
        for (AudioFileInfo input : inputs) {
            bytes += input.hasKnownDuration()
                    ? input.durationMillis() * outputFormat.bitRate() / (BITS_PER_BYTE * MILLISECONDS_PER_SECOND)
                    : input.file().length();
        }
        return bytes;
    }
}
