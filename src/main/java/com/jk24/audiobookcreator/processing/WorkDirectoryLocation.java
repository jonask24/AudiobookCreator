package com.jk24.audiobookcreator.processing;

import java.io.IOException;

/**
 * Where the work directory of an audiobook is placed: the directory that
 * holds its encoded parts while it is processed.
 * <p>
 * The encoded audio is first written as parts and then joined into the
 * finished file, so a book needs about its own size twice. On systems where
 * the temporary directory is kept in RAM a long book may not fit there; the
 * parts are then placed next to the finished file instead.
 */
enum WorkDirectoryLocation {

    /** The system's directory for temporary files. */
    TEMP_DIRECTORY,

    /** The directory the finished file is saved in. */
    OUTPUT_DIRECTORY;

    /** Estimates are padded by 5% plus a fixed amount for container overhead and cover art. */
    private static final double MARGIN_FACTOR = 1.05;
    private static final long MARGIN_BYTES = 16L * 1024 * 1024;

    private static final long MEGABYTE = 1024L * 1024;

    /**
     * Returns the space to allow for the audio of an audiobook: once for its parts and once more for the
     * finished file.
     *
     * @param audioBytes the estimated size of the encoded audio
     */
    static long bytesNeeded(long audioBytes) {
        return (long) (audioBytes * MARGIN_FACTOR) + MARGIN_BYTES;
    }

    /**
     * Chooses the location for an audiobook's work directory, before any work starts.
     *
     * @param bytesNeeded the space to allow for the parts, and once more for the finished file
     * @param tempFree free space in the temporary directory
     * @param outputFree free space in the directory of the finished file
     * @param sameFileStore whether both directories share the same free space
     * @throws IOException if the audiobook does not fit, with a message for the user
     */
    static WorkDirectoryLocation choose(long bytesNeeded, long tempFree, long outputFree, boolean sameFileStore)
            throws IOException {

        if (sameFileStore) {
            if (2 * bytesNeeded <= outputFree) {
                return TEMP_DIRECTORY;
            }
            throw notEnoughSpace(2 * bytesNeeded, outputFree);
        }

        if (bytesNeeded > outputFree) {
            throw notEnoughSpace(bytesNeeded, outputFree);
        }
        if (bytesNeeded <= tempFree) {
            return TEMP_DIRECTORY;
        }
        if (2 * bytesNeeded <= outputFree) {
            return OUTPUT_DIRECTORY;
        }
        throw notEnoughSpace(2 * bytesNeeded, outputFree);
    }

    private static IOException notEnoughSpace(long needed, long available) {
        return new IOException("Not enough free space: about " + needed / MEGABYTE
                + " MB is needed where the audiobook is saved, but only "
                + Math.max(0, available) / MEGABYTE + " MB is free");
    }
}
