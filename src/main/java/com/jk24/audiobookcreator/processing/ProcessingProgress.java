package com.jk24.audiobookcreator.processing;

/**
 * How far the processing of an audiobook has come.
 *
 * @param step the step that is under way
 * @param fraction the share of the whole work that is done, from 0.0 to 1.0
 * @param filesEncoded how many of the audio files are encoded
 * @param fileCount how many audio files the audiobook has
 */
public record ProcessingProgress(ProcessingStep step, double fraction, int filesEncoded, int fileCount) {
}
