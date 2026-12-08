package com.jk24.audiobookcreator.processing;

import java.util.concurrent.atomic.AtomicIntegerArray;

/**
 * Combined progress of several files that are encoded at the same time.
 * Each file keeps its own progress, so the total never moves backwards no
 * matter in which order the files report or finish. The files are weighted,
 * so that a long file counts for more than a short one.
 */
final class EncodingProgress {
    private static final int DONE = 1000;

    private final long[] weights;
    private final long totalWeight;
    private final AtomicIntegerArray filePermil;

    /**
     * Creates the progress of a number of files, none of which has been started.
     *
     * @param fileWeights one weight per file, for example the lengths of the files
     */
    EncodingProgress(long[] fileWeights) {
        weights = new long[fileWeights.length];
        long total = 0;
        for (int i = 0; i < fileWeights.length; i++) {
            weights[i] = Math.max(1, fileWeights[i]); // an empty file still counts as one step
            total += weights[i];
        }
        totalWeight = total;
        filePermil = new AtomicIntegerArray(fileWeights.length);
    }

    /**
     * Records how far one file has come, in thousandths. A lower value than
     * one already recorded for the file is ignored.
     */
    void update(int fileIndex, int permil) {
        int clamped = Math.max(0, Math.min(DONE, permil));
        filePermil.accumulateAndGet(fileIndex, clamped, Math::max);
    }

    /**
     * Marks one file as fully encoded.
     */
    void complete(int fileIndex) {
        filePermil.set(fileIndex, DONE);
    }

    /**
     * Returns how many files are fully encoded.
     */
    int completedCount() {
        int completed = 0;
        for (int i = 0; i < weights.length; i++) {
            if (filePermil.get(i) == DONE) {
                completed++;
            }
        }
        return completed;
    }

    /**
     * Returns the total progress of all files, from 0.0 to 1.0.
     */
    double fraction() {
        if (totalWeight == 0) {
            return 0;
        }
        double done = 0;
        for (int i = 0; i < weights.length; i++) {
            done += (double) weights[i] * filePermil.get(i);
        }
        return done / ((double) totalWeight * DONE);
    }
}
