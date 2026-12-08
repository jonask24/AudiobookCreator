package com.jk24.audiobookcreator.ui;

import com.jk24.audiobookcreator.model.Audiobook;
import com.jk24.audiobookcreator.processing.ProcessingProgress;
import com.jk24.audiobookcreator.processing.ProcessingStep;
import com.jk24.audiobookcreator.ui.ProcessingItem.Status;
import org.junit.jupiter.api.Test;

import java.io.File;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Tests for the progress and status of an item in the processing list.
 */
public class ProcessingItemTests {
    private final ProcessingItem item = new ProcessingItem(new Audiobook(), new File("01 Test Book.m4b"));

    @Test
    public void newItemIsPendingAndNamedAfterItsOutputFile() {
        assertEquals(Status.PENDING, item.getStatus());
        assertEquals("Pending", item.getStatusText());
        assertEquals(0.0, item.getProgress());
        assertEquals("01 Test Book.m4b", item.getFileName());
    }

    @Test
    public void folderNameIsTheNameOfTheFolderTheFileIsSavedIn() {
        ProcessingItem saved = new ProcessingItem(new Audiobook(), new File("/books/Fantasy Series/01 Test Book.m4b"));

        assertEquals("Fantasy Series", saved.getFolderName());
    }

    @Test
    public void firstProgressMarksTheItemAsProcessing() {
        item.update(new ProcessingProgress(ProcessingStep.READING_FILES, 0.0, 0, 8));

        assertEquals(Status.PROCESSING, item.getStatus());
        assertEquals(0.0, item.getProgress());
    }

    @Test
    public void statusTextSaysWhichStepIsUnderWay() {
        item.update(new ProcessingProgress(ProcessingStep.READING_FILES, 0.0, 0, 8));
        assertEquals("Reading file info", item.getStatusText());

        item.update(new ProcessingProgress(ProcessingStep.WAITING_FOR_THREAD, 0.0, 0, 8));
        assertEquals("Waiting for a free thread", item.getStatusText());

        item.update(new ProcessingProgress(ProcessingStep.ENCODING, 0.4, 3, 8));
        assertEquals("Encoding to AAC \u00b7 3 of 8 files", item.getStatusText());

        item.update(new ProcessingProgress(ProcessingStep.WRITING_FILE, 0.95, 8, 8));
        assertEquals("Joining files and writing metadata", item.getStatusText());
    }

    @Test
    public void statusTextCountsASingleFileAsOneFile() {
        item.update(new ProcessingProgress(ProcessingStep.ENCODING, 0.4, 0, 1));

        assertEquals("Encoding to AAC \u00b7 0 of 1 file", item.getStatusText());
    }

    @Test
    public void completedItemWithAWarningSaysSoAndKeepsTheWarning() {
        item.update(encoding(0.4));
        item.markCompleted("Saved without cover: the image cover.png could not be used.");

        assertEquals(Status.COMPLETED, item.getStatus());
        assertEquals("Completed with a warning", item.getStatusText());
        assertEquals("Saved without cover: the image cover.png could not be used.", item.getExplanation());
    }

    @Test
    public void folderWithoutANameIsNamedByItsPath() {
        File root = File.listRoots()[0];
        ProcessingItem saved = new ProcessingItem(new Audiobook(), new File(root, "01 Test Book.m4b"));

        assertEquals(root.getPath(), saved.getFolderName());
    }

    @Test
    public void everyChangeIsAnnounced() {
        long before = item.changesProperty().get();

        item.update(encoding(0.4));
        item.markFailed("Could not encode 'chapter.mp3'");
        item.resetForRetry();
        item.markCompleted(null);

        assertEquals(before + 4, item.changesProperty().get());
    }

    @Test
    public void lateProgressOfAFinishedItemIsNotAnnounced() {
        item.markCompleted(null);
        long before = item.changesProperty().get();

        item.update(encoding(0.5));

        assertEquals(before, item.changesProperty().get());
    }

    @Test
    public void progressNeverMovesBackwards() {
        item.update(encoding(0.5));
        item.update(encoding(0.3));

        assertEquals(0.5, item.getProgress());
    }

    @Test
    public void progressIsKeptWithinZeroToOne() {
        item.update(encoding(-0.5));
        assertEquals(0.0, item.getProgress());

        item.update(encoding(1.5));
        assertEquals(1.0, item.getProgress());
    }

    @Test
    public void fullProgressAloneDoesNotCompleteTheItem() {
        // The item is completed when processing reports that the file is finished, not by the progress value
        item.update(new ProcessingProgress(ProcessingStep.WRITING_FILE, 1.0, 8, 8));
        assertEquals(Status.PROCESSING, item.getStatus());

        item.markCompleted(null);
        assertEquals(Status.COMPLETED, item.getStatus());
        assertEquals("Completed", item.getStatusText());
        assertEquals(1.0, item.getProgress());
    }

    @Test
    public void failedItemKeepsItsErrorAndItsProgressWhenLateProgressArrives() {
        item.update(encoding(0.4));
        item.markFailed("Could not encode 'chapter.mp3'");

        item.update(encoding(0.6));

        assertEquals(Status.FAILED, item.getStatus());
        assertEquals("Error while encoding to AAC", item.getStatusText());
        assertEquals("Could not encode 'chapter.mp3'", item.getExplanation());
        assertEquals(0.4, item.getProgress());
    }

    @Test
    public void failedItemTellsInWhichStepItFailed() {
        assertEquals("Error while preparing", failedIn(ProcessingStep.READING_FILES));
        assertEquals("Error while encoding to AAC", failedIn(ProcessingStep.WAITING_FOR_THREAD));
        assertEquals("Error while encoding to AAC", failedIn(ProcessingStep.ENCODING));
        assertEquals("Error while joining files and writing metadata", failedIn(ProcessingStep.WRITING_FILE));
    }

    @Test
    public void itemThatFailedBeforeAnyStepOnlySaysError() {
        item.markFailed("The audiobook has no audio files");

        assertEquals("Error", item.getStatusText());
    }

    @Test
    public void completedItemIgnoresLateProgress() {
        item.markCompleted(null);

        item.update(encoding(0.5));

        assertEquals(Status.COMPLETED, item.getStatus());
        assertEquals(1.0, item.getProgress());
    }

    @Test
    public void failedItemCanBeResetForRetry() {
        item.update(encoding(0.4));
        item.markFailed("Not enough free space");

        item.resetForRetry();

        assertEquals(Status.PENDING, item.getStatus());
        assertEquals("Pending", item.getStatusText());
        assertEquals(0.0, item.getProgress());
        assertNull(item.getExplanation());
    }

    private static String failedIn(ProcessingStep step) {
        ProcessingItem failed = new ProcessingItem(new Audiobook(), new File("01 Test Book.m4b"));
        failed.update(new ProcessingProgress(step, 0.2, 1, 8));
        failed.markFailed("Something went wrong");
        return failed.getStatusText();
    }

    private static ProcessingProgress encoding(double fraction) {
        return new ProcessingProgress(ProcessingStep.ENCODING, fraction, 1, 8);
    }
}
