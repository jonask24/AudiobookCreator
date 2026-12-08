package com.jk24.audiobookcreator.ui;

import com.jk24.audiobookcreator.model.Audiobook;
import com.jk24.audiobookcreator.processing.ProcessingProgress;
import com.jk24.audiobookcreator.processing.ProcessingStep;
import javafx.beans.property.ReadOnlyLongProperty;
import javafx.beans.property.ReadOnlyLongWrapper;

import java.io.File;

/**
 * One audiobook in the processing list: what is being created, how far it
 * has come and how it ended. It is only used on the JavaFX application thread.
 * <p>
 * Whoever shows the item follows {@link #changesProperty()}, which changes
 * whenever anything the item shows changes.
 */
final class ProcessingItem {

    /**
     * The states an item goes through.
     */
    enum Status {
        PENDING, PROCESSING, COMPLETED, FAILED
    }

    private final Audiobook audiobook;
    private final File outputFile;
    private double progress;
    private Status status = Status.PENDING;
    private ProcessingProgress lastProgress;
    private String explanation;

    // Counts the changes, so that whoever shows the item can follow it
    private final ReadOnlyLongWrapper changes = new ReadOnlyLongWrapper();

    ProcessingItem(Audiobook audiobook, File outputFile) {
        this.audiobook = audiobook;
        this.outputFile = outputFile;
    }

    /**
     * A number that goes up whenever the progress, the status or anything else the item shows changes.
     */
    ReadOnlyLongProperty changesProperty() {
        return changes.getReadOnlyProperty();
    }

    private void announceChange() {
        changes.set(changes.get() + 1);
    }

    Audiobook getAudiobook() {
        return audiobook;
    }

    File getOutputFile() {
        return outputFile;
    }

    /**
     * Returns the name of the file that is being created.
     */
    String getFileName() {
        return outputFile.getName();
    }

    /**
     * Returns the name of the folder the file is saved in. A folder without a name, such as the top of a
     * drive, is named by its path; a file without a folder gives an empty text.
     */
    String getFolderName() {
        File folder = outputFile.getAbsoluteFile().getParentFile();
        if (folder == null) {
            return "";
        }
        return folder.getName().isEmpty() ? folder.getPath() : folder.getName();
    }

    /**
     * Returns the progress from 0.0 to 1.0.
     */
    double getProgress() {
        return progress;
    }

    Status getStatus() {
        return status;
    }

    /**
     * Returns what to show as the status: the step that is under way while the item is processing, the
     * step it failed in if it has failed, and otherwise the state it is in.
     */
    String getStatusText() {
        return switch (status) {
            case PENDING -> "Pending";
            case PROCESSING -> describe(lastProgress);
            case COMPLETED -> explanation == null ? "Completed" : "Completed with a warning";
            case FAILED -> lastProgress == null ? "Error" : "Error while " + describeFailedStep(lastProgress.step());
        };
    }

    /**
     * Returns what there is to tell beyond the status: why processing failed, or what the user should know
     * about a completed audiobook. Null if there is nothing to tell.
     */
    String getExplanation() {
        return explanation;
    }

    /**
     * Records how far processing has come and which step it is at, and
     * marks the item as processing. A fraction outside 0.0 to 1.0 is
     * adjusted to that range, and one lower than the current progress is
     * ignored. Nothing changes once the item is completed or has failed.
     */
    void update(ProcessingProgress newProgress) {
        if (status == Status.COMPLETED || status == Status.FAILED) {
            return;
        }
        progress = Math.max(progress, Math.min(Math.max(newProgress.fraction(), 0.0), 1.0));
        status = Status.PROCESSING;
        lastProgress = newProgress;
        announceChange();
    }

    /**
     * Records that the audiobook was created.
     *
     * @param warning what the user should know about the finished audiobook, or null if there is nothing
     */
    void markCompleted(String warning) {
        progress = 1.0;
        status = Status.COMPLETED;
        explanation = warning;
        announceChange();
    }

    /**
     * Records that processing failed. The progress stays where it was, which shows how far processing came.
     *
     * @param reason why it failed
     */
    void markFailed(String reason) {
        status = Status.FAILED;
        explanation = reason;
        announceChange();
    }

    /**
     * Puts a failed item back in its initial state so that it can be processed again.
     */
    void resetForRetry() {
        progress = 0.0;
        status = Status.PENDING;
        lastProgress = null;
        explanation = null;
        announceChange();
    }

    /**
     * Names the step that is under way, with the number of encoded files while the files are encoded.
     */
    private static String describe(ProcessingProgress progress) {
        return switch (progress.step()) {
            case READING_FILES -> "Reading file info";
            case WAITING_FOR_THREAD -> "Waiting for a free thread";
            case ENCODING -> "Encoding to AAC · " + progress.filesEncoded() + " of " + progress.fileCount()
                    + (progress.fileCount() == 1 ? " file" : " files");
            case WRITING_FILE -> "Joining files and writing metadata";
        };
    }

    /**
     * Names the work of a step after "while". Reading the files is the first part of the preparations, which also
     * check that there is room for the temporary files, so a failure in it is a failure while preparing. An
     * encoding that fails has always started, so a failure while waiting for a thread is one while encoding.
     */
    private static String describeFailedStep(ProcessingStep step) {
        return switch (step) {
            case READING_FILES -> "preparing";
            case WAITING_FOR_THREAD, ENCODING -> "encoding to AAC";
            case WRITING_FILE -> "joining files and writing metadata";
        };
    }
}
