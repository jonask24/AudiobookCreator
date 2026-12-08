package com.jk24.audiobookcreator.processing;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for finding the covers that audiobook files carry inside them.
 */
public class EmbeddedCoversTests {

    @TempDir
    Path tempDir;

    private final EmbeddedCovers covers = new EmbeddedCovers();

    @AfterEach
    public void closeCovers() {
        covers.close();
    }

    @Test
    public void onlyAudiobookFilesAreSearched() {
        assertTrue(EmbeddedCovers.mayHoldCover(new File("book.m4b")));
        assertTrue(EmbeddedCovers.mayHoldCover(new File("BOOK.M4B")));
        assertFalse(EmbeddedCovers.mayHoldCover(new File("chapter.mp3")));
        assertFalse(EmbeddedCovers.mayHoldCover(new File("m4b")));
    }

    @Test
    public void coverIsWrittenToAFileInItsOwnFormat() throws Exception {
        File png = book("first.m4b", image("blue.png", 20, 20));
        File jpeg = book("second.m4b", image("wide.jpg", 32, 16));

        List<File> found = covers.coversOf(List.of(png, jpeg));

        assertEquals(2, found.size());
        assertTrue(found.get(0).getName().endsWith("first.png"), found.get(0).getName());
        assertTrue(FfmpegTestSupport.describe(found.get(0)).contains("20x20"));
        assertTrue(found.get(1).getName().endsWith("second.jpg"), found.get(1).getName());
        assertTrue(FfmpegTestSupport.describe(found.get(1)).contains("32x16"));
    }

    @Test
    public void filesWithoutCoverAndFilesThatAreNotAudioGiveNone() throws Exception {
        File withoutCover = FfmpegTestSupport.createTone(
                tempDir.resolve("plain.m4b"), 1, 22050, 1, "-c:a", "aac", "-f", "ipod");
        File broken = Files.writeString(tempDir.resolve("broken.m4b"), "this is not audio").toFile();
        File otherFormat = FfmpegTestSupport.createTone(tempDir.resolve("tone.wav"), 1, 22050, 1, "-f", "wav");

        assertEquals(List.of(), covers.coversOf(List.of(withoutCover, broken, otherFormat)));
    }

    @Test
    public void fileIsSearchedOnceAndTheSamePictureIsGivenOnce() throws Exception {
        File picture = image("blue.png", 20, 20);
        File first = book("first.m4b", picture);
        File second = book("second.m4b", picture);

        List<File> found = covers.coversOf(List.of(first, second));

        assertEquals(1, found.size());
        assertEquals(found, covers.coversOf(List.of(second, first)));
        assertEquals(1, found.get(0).getParentFile().list().length);
    }

    @Test
    public void closingRemovesTheCovers() throws Exception {
        File cover = covers.coversOf(List.of(book("first.m4b", image("blue.png", 20, 20)))).get(0);

        covers.close();

        assertFalse(cover.exists());
        assertFalse(cover.getParentFile().exists());
    }

    private File image(String name, int width, int height) throws Exception {
        return FfmpegTestSupport.createImage(tempDir.resolve(name), width, height);
    }

    private File book(String name, File cover) throws Exception {
        return FfmpegTestSupport.createToneWithCover(tempDir.resolve(name), cover);
    }
}
