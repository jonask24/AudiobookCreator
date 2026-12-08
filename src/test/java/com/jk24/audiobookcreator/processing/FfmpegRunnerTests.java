package com.jk24.audiobookcreator.processing;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for running the ffmpeg program: its progress reports, its failures and stopping it.
 */
public class FfmpegRunnerTests {

    @TempDir
    Path tempDir;

    private final FfmpegRunner ffmpeg = new FfmpegRunner();

    @Test
    public void runReportsProgressAndWritesTheFile() throws Exception {
        File input = FfmpegTestSupport.createTone(tempDir.resolve("in.wav"), 2, 22050, 1, "-f", "wav");
        File output = tempDir.resolve("out.m4a").toFile();
        Set<String> keys = ConcurrentHashMap.newKeySet();

        ffmpeg.run(List.of("-y", "-i", input.getPath(), "-c:a", "aac", "-f", "ipod", output.getPath()),
                (key, value) -> keys.add(key));

        assertTrue(output.length() > 0);
        assertTrue(keys.contains("out_time_us") && keys.contains("total_size") && keys.contains("progress"),
                "progress keys " + keys);
    }

    @Test
    public void failureCarriesWhatFfmpegSaid() throws Exception {
        Path broken = Files.writeString(tempDir.resolve("broken.mp3"), "this is not audio");

        IOException error = assertThrows(IOException.class, () -> ffmpeg.run(
                List.of("-y", "-i", broken.toString(), "-f", "ipod", tempDir.resolve("out.m4a").toString()),
                (key, value) -> { }));

        assertTrue(error.getMessage().contains("Invalid data found when processing input"), error.getMessage());
    }

    @Test
    public void stoppingEndsARunThatIsUnderWay() throws Exception {
        File input = FfmpegTestSupport.createLongTone(tempDir.resolve("long.wav"), 3);
        File output = tempDir.resolve("out.m4a").toFile();
        CountDownLatch underWay = new CountDownLatch(1);

        CompletableFuture<Void> run = CompletableFuture.runAsync(() -> {
            try {
                ffmpeg.run(List.of("-y", "-i", input.getPath(), "-c:a", "aac", "-f", "ipod", output.getPath()),
                        (key, value) -> underWay.countDown());
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
        });
        assertTrue(underWay.await(30, TimeUnit.SECONDS), "ffmpeg reported no progress");
        ffmpeg.stop();

        ExecutionException error = assertThrows(ExecutionException.class, () -> run.get(10, TimeUnit.SECONDS));
        assertInstanceOf(CancellationException.class, error.getCause());
    }

    @Test
    public void nothingRunsAfterTheRunnerIsStopped() {
        ffmpeg.stop();

        assertThrows(CancellationException.class, () -> ffmpeg.run(List.of("-version"), (key, value) -> { }));
    }

    @Test
    public void runnersAreStoppedSeparately() throws Exception {
        new FfmpegRunner().stop();
        File output = tempDir.resolve("tone.wav").toFile();

        ffmpeg.run(List.of("-y", "-f", "lavfi", "-i", "sine=duration=1", "-f", "wav", output.getPath()),
                (key, value) -> { });

        assertTrue(output.length() > 0);
    }
}
