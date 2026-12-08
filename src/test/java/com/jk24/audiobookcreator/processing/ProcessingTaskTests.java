package com.jk24.audiobookcreator.processing;

import com.jk24.audiobookcreator.model.Audiobook;
import com.jk24.audiobookcreator.model.AudioFile;
import com.jk24.audiobookcreator.model.AudioQuality;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ws.schild.jave.MultimediaObject;
import ws.schild.jave.info.MultimediaInfo;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Runs whole audiobooks through a processing task, with generated files.
 */
public class ProcessingTaskTests {
    private static final long TIMEOUT_SECONDS = 60;

    @TempDir
    Path tempDir;

    private Path bookFolder;
    private Path workFolder;
    private File output;
    private final ExecutorService pool = Executors.newFixedThreadPool(2);
    private final List<ProcessingProgress> progress = Collections.synchronizedList(new ArrayList<>());

    @BeforeEach
    public void createFolders() throws IOException {
        bookFolder = Files.createDirectory(tempDir.resolve("books"));
        workFolder = Files.createDirectory(tempDir.resolve("work"));
        output = bookFolder.resolve("book.m4b").toFile();
    }

    @AfterEach
    public void shutDownPool() {
        pool.shutdownNow();
    }

    @Test
    public void monoInputGivesMonoOutputThatDoesNotExceedTheInput() throws Exception {
        Audiobook audiobook = new Audiobook(); // best audio quality: up to 128 kbps, 44.1 kHz
        audiobook.setTitle("Test Book");
        for (int i = 0; i < 3; i++) {
            audiobook.addAudioFile(
                    tone("chapter" + i + ".mp3", 2, 22050, 1, "-c:a", "libmp3lame", "-b:a", "48k", "-f", "mp3"));
        }

        ProcessingResult result = run(task(audiobook));

        assertEquals(output, result.file());
        assertFalse(result.hasWarning());
        MultimediaInfo info = new MultimediaObject(output).getInfo();
        assertEquals(22050, info.getAudio().getSamplingRate());
        assertEquals(1, info.getAudio().getChannels());
        assertTrue(info.getAudio().getBitRate() <= 60000, "bit rate " + info.getAudio().getBitRate());
        assertEquals(6000, info.getDuration(), 400);
        assertTrue(FfmpegTestSupport.readMetadata(output, tempDir).contains("title=Test Book"));
        assertNothingIsLeftBehind();
    }

    @Test
    public void progressGoesThroughEveryStepAndNeverMovesBackwards() throws Exception {
        Audiobook audiobook = new Audiobook();
        for (int i = 0; i < 3; i++) {
            audiobook.addAudioFile(tone("chapter" + i + ".wav", 2, 22050, 1, "-f", "wav"));
        }

        run(task(audiobook));

        assertEquals(new ProcessingProgress(ProcessingStep.READING_FILES, 0.0, 0, 3), progress.get(0));
        assertEquals(new ProcessingProgress(ProcessingStep.WRITING_FILE, 1.0, 3, 3), progress.get(progress.size() - 1));
        assertEquals(List.of(ProcessingStep.values()),
                progress.stream().map(ProcessingProgress::step).distinct().toList());
        for (int i = 1; i < progress.size(); i++) {
            ProcessingProgress before = progress.get(i - 1);
            ProcessingProgress after = progress.get(i);
            assertTrue(after.fraction() >= before.fraction() && after.filesEncoded() >= before.filesEncoded(),
                    "progress went from " + before + " to " + after);
        }
    }

    @Test
    public void stereoInputStaysStereoAndBalancedQualityLimitsTheOutput() throws Exception {
        Audiobook audiobook = new Audiobook();
        audiobook.setAudioQuality(AudioQuality.BALANCED);
        audiobook.addAudioFile(tone("mono.wav", 1, 44100, 1, "-f", "wav"));
        audiobook.addAudioFile(tone("stereo.wav", 1, 44100, 2, "-f", "wav"));

        run(task(audiobook));

        MultimediaInfo info = new MultimediaObject(output).getInfo();
        assertEquals(22050, info.getAudio().getSamplingRate());
        assertEquals(2, info.getAudio().getChannels());
        assertEquals(2000, info.getDuration(), 300);
    }

    @Test
    public void unreadableInputFailsWithItsNameAndTheReasonAndLeavesNothingBehind() throws Exception {
        Audiobook audiobook = new Audiobook();
        audiobook.addAudioFile(tone("good.mp3", 1, 22050, 1, "-c:a", "libmp3lame", "-f", "mp3"));
        audiobook.addAudioFile(brokenFile("broken.mp3"));

        ExecutionException error = assertThrows(ExecutionException.class, () -> run(task(audiobook)));

        String message = error.getCause().getMessage();
        assertTrue(message.contains("broken.mp3") && message.contains("Invalid data"), message);
        assertNothingIsLeftBehind();
    }

    @Test
    public void fileThatAlreadyHasTheNameIsKeptWhenProcessingFails() throws Exception {
        Files.writeString(output.toPath(), "an earlier audiobook");
        Audiobook audiobook = new Audiobook();
        audiobook.addAudioFile(brokenFile("broken.mp3"));

        assertThrows(ExecutionException.class, () -> run(task(audiobook)));

        assertEquals("an earlier audiobook", Files.readString(output.toPath()));
        assertEquals(List.of("book.m4b"), List.of(bookFolder.toFile().list()));
    }

    @Test
    public void fileThatAlreadyHasTheNameIsReplacedWhenProcessingSucceeds() throws Exception {
        Files.writeString(output.toPath(), "an earlier audiobook");
        Audiobook audiobook = new Audiobook();
        audiobook.addAudioFile(tone("a.wav", 1, 22050, 1, "-f", "wav"));

        run(task(audiobook));

        assertEquals(1000, new MultimediaObject(output).getInfo().getDuration(), 200);
        assertNothingIsLeftBehind();
    }

    @Test
    public void coverThatCannotBeReadGivesAWarningAndABookWithoutCover() throws Exception {
        Audiobook audiobook = new Audiobook();
        audiobook.addAudioFile(tone("a.wav", 1, 22050, 1, "-f", "wav"));
        audiobook.setCoverImage(Files.writeString(tempDir.resolve("broken.png"), "this is not an image").toFile());

        ProcessingResult result = run(task(audiobook));

        assertTrue(result.hasWarning());
        assertTrue(result.warning().contains("broken.png"), result.warning());
        assertFalse(FfmpegTestSupport.describe(output).contains("attached pic"));
        assertEquals(1000, new MultimediaObject(output).getInfo().getDuration(), 200);
    }

    @Test
    public void coverIsCutToASquareAndEmbedded() throws Exception {
        Audiobook audiobook = new Audiobook();
        audiobook.addAudioFile(tone("a.wav", 1, 22050, 1, "-f", "wav"));
        audiobook.setCoverImage(FfmpegTestSupport.createImage(tempDir.resolve("wide.png"), 48, 30));

        ProcessingResult result = run(task(audiobook));

        assertNull(result.warning());
        String description = FfmpegTestSupport.describe(output);
        assertTrue(description.contains("attached pic") && description.contains("30x30"), description);
        assertNothingIsLeftBehind();
    }

    @Test
    public void audiobookWithoutFilesFails() {
        ExecutionException error = assertThrows(ExecutionException.class, () -> run(task(new Audiobook())));

        assertTrue(error.getCause().getMessage().contains("no audio files"), error.getCause().getMessage());
    }

    @Test
    public void folderThatDoesNotExistFailsBeforeAnythingIsEncoded() throws Exception {
        Audiobook audiobook = new Audiobook();
        audiobook.addAudioFile(tone("a.wav", 1, 22050, 1, "-f", "wav"));
        output = tempDir.resolve("removed").resolve("book.m4b").toFile();

        ExecutionException error = assertThrows(ExecutionException.class, () -> run(task(audiobook)));

        assertTrue(error.getCause().getMessage().contains("does not exist"), error.getCause().getMessage());
        assertTrue(progress.stream().allMatch(report -> report.step() == ProcessingStep.READING_FILES),
                progress.toString());
    }

    @Test
    public void listenerThatFailsDoesNotStopTheProcessing() throws Exception {
        Audiobook audiobook = new Audiobook();
        audiobook.addAudioFile(tone("a.wav", 1, 22050, 1, "-f", "wav"));
        ProcessingTask task = new ProcessingTask(audiobook, output, report -> {
            throw new IllegalStateException("the listener failed");
        }, pool, new WorkSpace(workFolder));

        run(task);

        assertTrue(output.length() > 0);
    }

    @Test
    public void taskCanOnlyBeStartedOnce() throws Exception {
        Audiobook audiobook = new Audiobook();
        audiobook.addAudioFile(tone("a.wav", 1, 22050, 1, "-f", "wav"));
        ProcessingTask task = task(audiobook);
        run(task);

        assertThrows(IllegalStateException.class, task::start);
    }

    @Test
    public void cancellingStopsTheEncodingsAndLeavesNothingBehind() throws Exception {
        ProcessingTask task = task(longAudiobook());
        CompletableFuture<ProcessingResult> result = task.start();
        awaitProgress(report -> report.fraction() > 0);

        task.cancel();

        assertThrows(CancellationException.class, () -> result.get(TIMEOUT_SECONDS, TimeUnit.SECONDS));
        task.ended().get(TIMEOUT_SECONDS, TimeUnit.SECONDS);
        assertFalse(output.exists());
        assertNothingIsLeftBehind();
    }

    @Test
    public void cancellingTheFutureCancelsTheTask() throws Exception {
        ProcessingTask task = task(longAudiobook());
        CompletableFuture<ProcessingResult> result = task.start();
        awaitProgress(report -> report.fraction() > 0);

        result.cancel(true);

        // The future is cancelled at once; the task stops its encodings and cleans up after that
        task.ended().get(TIMEOUT_SECONDS, TimeUnit.SECONDS);
        assertTrue(result.isCancelled());
        assertFalse(output.exists());
        assertNothingIsLeftBehind();
    }

    @Test
    public void cancellingWhileWaitingForAThreadDoesNotWaitForTheThread() throws Exception {
        // Both threads of the pool are kept busy, as by the encodings of another audiobook
        CountDownLatch release = new CountDownLatch(1);
        for (int i = 0; i < 2; i++) {
            pool.submit(() -> {
                release.await();
                return null;
            });
        }
        Audiobook audiobook = new Audiobook();
        audiobook.addAudioFile(tone("a.wav", 1, 22050, 1, "-f", "wav"));
        ProcessingTask task = task(audiobook);
        CompletableFuture<ProcessingResult> result = task.start();
        awaitProgress(report -> report.step() == ProcessingStep.WAITING_FOR_THREAD);

        task.cancel();

        try {
            task.ended().get(10, TimeUnit.SECONDS);
            assertTrue(result.isCancelled());
            assertNothingIsLeftBehind();
        } finally {
            release.countDown();
        }
    }

    private AudioFile tone(String name, int seconds, int samplingRate, int channels, String... outputOptions)
            throws Exception {
        return new AudioFile(FfmpegTestSupport.createTone(
                tempDir.resolve(name), seconds, samplingRate, channels, outputOptions));
    }

    /**
     * Returns a file with the name of an audio file and no audio in it.
     */
    private AudioFile brokenFile(String name) throws IOException {
        return new AudioFile(Files.writeString(tempDir.resolve(name), "this is not audio").toFile());
    }

    /**
     * Returns an audiobook whose encoding is still running when it is cancelled.
     */
    private Audiobook longAudiobook() throws Exception {
        Audiobook audiobook = new Audiobook();
        for (int i = 0; i < 2; i++) {
            audiobook.addAudioFile(
                    new AudioFile(FfmpegTestSupport.createLongTone(tempDir.resolve("long" + i + ".wav"), 3)));
        }
        return audiobook;
    }

    private ProcessingTask task(Audiobook audiobook) {
        Consumer<ProcessingProgress> listener = progress::add;
        return new ProcessingTask(audiobook, output, listener, pool, new WorkSpace(workFolder));
    }

    private static ProcessingResult run(ProcessingTask task) throws Exception {
        ProcessingResult result = task.start().get(TIMEOUT_SECONDS, TimeUnit.SECONDS);
        task.ended().get(TIMEOUT_SECONDS, TimeUnit.SECONDS);
        return result;
    }

    private void awaitProgress(Predicate<ProcessingProgress> reached) throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(TIMEOUT_SECONDS);
        while (progress.stream().noneMatch(reached)) {
            assertTrue(System.nanoTime() < deadline, "the progress was not reached: " + progress);
            Thread.sleep(10);
        }
    }

    /**
     * Checks that the task removed its work directory and left no unfinished file beside the audiobook.
     */
    private void assertNothingIsLeftBehind() {
        assertEquals(List.of(), List.of(workFolder.toFile().list()), "left in the work folder");
        for (String name : bookFolder.toFile().list()) {
            assertEquals(output.getName(), name, "left beside the audiobook");
        }
    }
}
