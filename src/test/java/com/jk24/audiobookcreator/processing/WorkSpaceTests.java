package com.jk24.audiobookcreator.processing;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests for the room that audiobooks are promised for their temporary files and their finished files.
 */
public class WorkSpaceTests {

    @TempDir
    Path tempDir;

    @Test
    public void roomPromisedToOneAudiobookIsNotGivenToAnother() throws IOException {
        WorkSpace workSpace = new WorkSpace(tempDir);
        // Parts and finished file lie on the same disk here, so an audiobook needs its size twice:
        // about 0.7 of the free space for each of these audiobooks
        long audioBytes = audioBytesForShareOfFreeSpace(0.35);

        WorkSpace.Room first = workSpace.claim(audioBytes, tempDir);

        assertThrows(IOException.class, () -> workSpace.claim(audioBytes, tempDir));
        first.close();
        assertDoesNotThrow(() -> workSpace.claim(audioBytes, tempDir).close());
    }

    @Test
    public void roomForThePartsIsGivenBackWhenTheyAreWritten() throws IOException {
        WorkSpace workSpace = new WorkSpace(tempDir);
        long audioBytes = audioBytesForShareOfFreeSpace(0.3);

        try (WorkSpace.Room first = workSpace.claim(audioBytes, tempDir)) {
            // 0.6 is promised to the first audiobook; the second needs another 0.6
            assertThrows(IOException.class, () -> workSpace.claim(audioBytes, tempDir));

            first.partsWritten();

            // Only 0.3 is still promised, for the finished file of the first audiobook
            assertDoesNotThrow(() -> workSpace.claim(audioBytes, tempDir).close());
        }
    }

    @Test
    public void workDirectoryGoesToTheTempDirectoryWhenThereIsRoom() throws IOException {
        Path temp = Files.createDirectory(tempDir.resolve("temp"));
        Path output = Files.createDirectory(tempDir.resolve("output"));

        try (WorkSpace.Room room = new WorkSpace(temp).claim(1000, output)) {
            assertEquals(temp, room.workDirectoryParent());
        }
    }

    @Test
    public void audiobookThatDoesNotFitIsRefused() {
        WorkSpace workSpace = new WorkSpace(tempDir);

        assertThrows(IOException.class, () -> workSpace.claim(audioBytesForShareOfFreeSpace(0.6), tempDir));
    }

    /**
     * Returns the size of audio whose needed space, margin included, is the given share of the free space.
     */
    private long audioBytesForShareOfFreeSpace(double share) throws IOException {
        long free = Files.getFileStore(tempDir).getUsableSpace();
        long target = (long) (free * share);
        long audioBytes = target;
        // The margin is a factor and a fixed amount; a few rounds bring the estimate to the target
        for (int round = 0; round < 20; round++) {
            audioBytes -= WorkDirectoryLocation.bytesNeeded(audioBytes) - target;
        }
        return audioBytes;
    }
}
