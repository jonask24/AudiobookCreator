package com.jk24.audiobookcreator.processing;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for preparing the image that becomes the cover of an audiobook.
 */
public class CoverArtTests {

    @TempDir
    Path tempDir;

    private final FfmpegRunner ffmpeg = new FfmpegRunner();

    @Test
    public void wideImageIsCutToTheSquareInItsMiddle() throws Exception {
        File wide = FfmpegTestSupport.createImage(tempDir.resolve("wide.png"), 48, 30);

        File cover = CoverArt.prepare(ffmpeg, wide, workDirectory());

        assertEquals("cover.png", cover.getName());
        assertTrue(FfmpegTestSupport.describe(cover).contains("30x30"), FfmpegTestSupport.describe(cover));
    }

    @Test
    public void cutJpegStaysAJpeg() throws Exception {
        // Even sizes: a JPEG stores colour in blocks of two pixels, so an odd side is cut one pixel shorter
        File tall = FfmpegTestSupport.createImage(tempDir.resolve("tall.jpg"), 32, 48);

        File cover = CoverArt.prepare(ffmpeg, tall, workDirectory());

        assertEquals("cover.jpg", cover.getName());
        String description = FfmpegTestSupport.describe(cover);
        assertTrue(description.contains("mjpeg") && description.contains("32x32"), description);
    }

    @Test
    public void squareImageIsUsedAsItIs() throws Exception {
        File square = FfmpegTestSupport.createImage(tempDir.resolve("square.jpg"), 40, 40);

        assertEquals(square, CoverArt.prepare(ffmpeg, square, workDirectory()));
    }

    @Test
    public void imageInAnotherFormatBecomesAPng() throws Exception {
        File gif = FfmpegTestSupport.createImage(tempDir.resolve("square.gif"), 40, 40);

        File cover = CoverArt.prepare(ffmpeg, gif, workDirectory());

        assertEquals("cover.png", cover.getName());
        assertTrue(FfmpegTestSupport.describe(cover).contains("Video: png"));
    }

    @Test
    public void fileThatIsNotAnImageFailsWithWhatFfmpegSaid() throws Exception {
        File broken = Files.writeString(tempDir.resolve("broken.png"), "this is not an image").toFile();
        File work = workDirectory();

        IOException error = assertThrows(IOException.class, () -> CoverArt.prepare(ffmpeg, broken, work));

        assertTrue(error.getMessage().contains("Invalid data"), error.getMessage());
    }

    private File workDirectory() throws IOException {
        return Files.createDirectories(tempDir.resolve("work")).toFile();
    }
}
