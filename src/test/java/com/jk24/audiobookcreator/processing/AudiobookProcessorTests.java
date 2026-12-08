package com.jk24.audiobookcreator.processing;

import com.jk24.audiobookcreator.model.Audiobook;
import com.jk24.audiobookcreator.model.AudioFile;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for starting and ending the processing of audiobooks, and for the limit on simultaneous
 * encodings that all audiobooks share.
 */
public class AudiobookProcessorTests {

    @TempDir
    Path tempDir;

    private final AudiobookProcessor processor = new AudiobookProcessor();

    @AfterEach
    public void closeProcessor() {
        processor.close();
    }

    @Test
    public void usesAllProcessorCoresByDefault() {
        assertEquals(AudiobookProcessor.getMaxThreadCount(), processor.getThreadCount());
    }

    @Test
    public void threadCountCanBeLowered() {
        processor.setThreadCount(1);

        assertEquals(1, processor.getThreadCount());
    }

    @Test
    public void threadCountNeverExceedsTheProcessorCores() {
        processor.setThreadCount(1);
        processor.setThreadCount(AudiobookProcessor.getMaxThreadCount() + 50);

        assertEquals(AudiobookProcessor.getMaxThreadCount(), processor.getThreadCount());
    }

    @Test
    public void threadCountIsAtLeastOne() {
        processor.setThreadCount(0);

        assertEquals(1, processor.getThreadCount());
    }

    @Test
    public void processesACopySoThatTheAudiobookCanBeChangedAfterwards() throws Exception {
        Audiobook audiobook = new Audiobook();
        audiobook.setTitle("First Title");
        audiobook.addAudioFile(new AudioFile(
                FfmpegTestSupport.createTone(tempDir.resolve("a.wav"), 1, 22050, 1, "-f", "wav")));
        File output = tempDir.resolve("book.m4b").toFile();

        CompletableFuture<ProcessingResult> result = processor.process(audiobook, output, null);
        audiobook.setTitle("Changed Afterwards");
        audiobook.setAudioFiles(List.of());

        assertEquals(output, result.get(60, TimeUnit.SECONDS).file());
        assertTrue(FfmpegTestSupport.readMetadata(output, tempDir).contains("title=First Title"));
    }

    @Test
    public void closingCancelsWhatIsBeingProcessedAndWaitsForItToStop() throws Exception {
        Audiobook audiobook = new Audiobook();
        audiobook.addAudioFile(new AudioFile(FfmpegTestSupport.createLongTone(tempDir.resolve("long.wav"), 3)));
        File output = tempDir.resolve("book.m4b").toFile();
        List<ProcessingProgress> progress = new CopyOnWriteArrayList<>();
        CompletableFuture<ProcessingResult> result = processor.process(audiobook, output, progress::add);
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(60);
        while (progress.stream().noneMatch(report -> report.fraction() > 0)) {
            assertTrue(System.nanoTime() < deadline, "the encoding did not start: " + progress);
            Thread.sleep(10);
        }

        processor.close();

        assertTrue(result.isCancelled());
        assertFalse(output.exists());
        assertEquals(List.of("long.wav"), List.of(tempDir.toFile().list()));
    }
}
