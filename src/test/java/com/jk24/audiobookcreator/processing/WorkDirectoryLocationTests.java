package com.jk24.audiobookcreator.processing;

import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for choosing where the work directory of an audiobook is placed.
 */
public class WorkDirectoryLocationTests {
    private static final long MB = 1024L * 1024;
    private static final long GB = 1024 * MB;

    @Test
    public void spaceNeededIsTheAudioWithAMargin() {
        assertEquals(16 * MB, WorkDirectoryLocation.bytesNeeded(0));
        assertEquals(1050 * MB + 16 * MB, WorkDirectoryLocation.bytesNeeded(1000 * MB));
    }

    @Test
    public void usesTheTempDirectoryWhenThePartsFitThere() throws IOException {
        assertEquals(WorkDirectoryLocation.TEMP_DIRECTORY,
                WorkDirectoryLocation.choose(3 * GB, 4 * GB, 100 * GB, false));
        assertEquals(WorkDirectoryLocation.TEMP_DIRECTORY,
                WorkDirectoryLocation.choose(4 * GB, 4 * GB, 4 * GB, false));
    }

    @Test
    public void usesTheOutputDirectoryWhenTheTempDirectoryIsTooSmall() throws IOException {
        // A 10 GB book does not fit in a 4 GB temporary directory kept in RAM
        assertEquals(WorkDirectoryLocation.OUTPUT_DIRECTORY,
                WorkDirectoryLocation.choose(10 * GB, 4 * GB, 100 * GB, false));
        assertEquals(WorkDirectoryLocation.OUTPUT_DIRECTORY,
                WorkDirectoryLocation.choose(10 * GB, 4 * GB, 20 * GB, false));
    }

    @Test
    public void failsWhenTheFinishedFileDoesNotFit() {
        IOException error = assertThrows(IOException.class,
                () -> WorkDirectoryLocation.choose(10 * GB, 50 * GB, 5 * GB, false));

        assertTrue(error.getMessage().contains("Not enough free space"), error.getMessage());
        String message = error.getMessage();
        assertTrue(message.contains("10240 MB") && message.contains("5120 MB"), message);
    }

    @Test
    public void failsWhenNeitherDirectoryHasRoomForTheParts() {
        // The finished file fits where it is saved, but not together with the parts
        assertThrows(IOException.class, () -> WorkDirectoryLocation.choose(10 * GB, 4 * GB, 15 * GB, false));
    }

    @Test
    public void needsTwiceTheSpaceWhenBothDirectoriesShareTheSameDisk() throws IOException {
        assertEquals(WorkDirectoryLocation.TEMP_DIRECTORY,
                WorkDirectoryLocation.choose(10 * GB, 20 * GB, 20 * GB, true));
        assertThrows(IOException.class, () -> WorkDirectoryLocation.choose(10 * GB, 19 * GB, 19 * GB, true));
    }
}
