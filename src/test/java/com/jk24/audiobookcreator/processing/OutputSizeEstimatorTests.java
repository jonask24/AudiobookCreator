package com.jk24.audiobookcreator.processing;

import com.jk24.audiobookcreator.model.Audiobook;
import com.jk24.audiobookcreator.model.AudioFile;
import com.jk24.audiobookcreator.model.AudioQuality;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for the estimated size of the finished audiobook.
 */
public class OutputSizeEstimatorTests {

    @TempDir
    Path tempDir;

    @Test
    public void estimateMatchesTheFileThatProcessingProduces() throws Exception {
        Audiobook audiobook = new Audiobook();
        List<File> files = List.of(
                FfmpegTestSupport.createTone(tempDir.resolve("a.mp3"), 200, 22050, 1,
                        "-c:a", "libmp3lame", "-b:a", "48k", "-f", "mp3"),
                FfmpegTestSupport.createTone(tempDir.resolve("b.mp3"), 100, 22050, 1,
                        "-c:a", "libmp3lame", "-b:a", "48k", "-f", "mp3"));
        files.forEach(file -> audiobook.addAudioFile(new AudioFile(file)));
        File output = tempDir.resolve("book.m4b").toFile();

        long estimate = OutputSizeEstimator.estimateBytes(files, AudioQuality.BEST);

        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            new ProcessingTask(audiobook, output, null, pool, new WorkSpace(tempDir))
                    .start().get(60, TimeUnit.SECONDS);
        } finally {
            pool.shutdownNow();
        }
        double difference = Math.abs(estimate - output.length()) / (double) output.length();
        assertTrue(difference < 0.10, "estimated " + estimate + " bytes, the file is " + output.length());
    }

    @Test
    public void estimateFollowsTheInputWhenItIsBelowTheAudioQuality() {
        // Five minutes at 64 kbps: both audio qualities write 64 kbps, so both give the same size
        AudioFormat inputFormat = new AudioFormat(22050, 1, 64000);
        List<AudioFileInfo> inputs = List.of(new AudioFileInfo(new File("a.mp3"), inputFormat, 300_000));

        AudioFormat best = AudioFormat.forOutput(AudioQuality.BEST, List.of(inputFormat));
        AudioFormat balanced = AudioFormat.forOutput(AudioQuality.BALANCED, List.of(inputFormat));

        assertEquals(2_400_000L, OutputSizeEstimator.audioBytes(inputs, best));
        assertEquals(2_400_000L, OutputSizeEstimator.audioBytes(inputs, balanced));
    }

    @Test
    public void fileOfUnknownLengthCountsWithItsOwnSize() throws Exception {
        File file = Files.write(tempDir.resolve("unknown.aac"), new byte[5000]).toFile();
        List<AudioFileInfo> inputs = List.of(new AudioFileInfo(file, new AudioFormat(24000, 2, 0), 0));

        assertEquals(5000L, OutputSizeEstimator.audioBytes(inputs, new AudioFormat(24000, 2, 128000)));
    }

    @Test
    public void noFilesGiveZero() {
        assertEquals(0, OutputSizeEstimator.estimateBytes(List.of(), AudioQuality.BEST));
    }
}
