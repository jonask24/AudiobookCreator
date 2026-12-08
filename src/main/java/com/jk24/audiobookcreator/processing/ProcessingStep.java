package com.jk24.audiobookcreator.processing;

/**
 * The steps that processing an audiobook goes through, in this order.
 */
public enum ProcessingStep {

    /** Reading the length and format of every audio file, and deciding the format of the audiobook. */
    READING_FILES,

    /** The files are ready to be encoded, but every encoding thread is busy with other files. */
    WAITING_FOR_THREAD,

    /** Encoding the audio files to AAC. */
    ENCODING,

    /** Joining the encoded files into the M4B file and writing the metadata and the cover into it. */
    WRITING_FILE
}
