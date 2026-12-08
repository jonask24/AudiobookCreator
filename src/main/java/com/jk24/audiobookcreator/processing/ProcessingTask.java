package com.jk24.audiobookcreator.processing;

import com.jk24.audiobookcreator.model.Audiobook;
import com.jk24.audiobookcreator.model.AudioFile;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

/**
 * Turns the files of one audiobook into a single M4B file.
 * <p>
 * Every input file is encoded to AAC on a pool of threads that all
 * audiobooks share. The encoded parts are then joined without being encoded
 * again, and the tags and the cover are written in the same pass.
 * <p>
 * The file is written under a temporary name beside its place and moved
 * there when it is complete. A file that already has the name is therefore
 * replaced by a complete file or not at all, and a task that fails or is
 * cancelled leaves nothing behind.
 */
final class ProcessingTask {
    private static final Logger logger = LoggerFactory.getLogger(ProcessingTask.class);

    // How far the progress has come when the files are encoded and when they are joined. Encoding takes nearly
    // all of the time; what is left after the joining is moving the finished file into place.
    private static final double PROGRESS_WHEN_ENCODED = 0.90;
    private static final double PROGRESS_WHEN_JOINED = 0.98;

    private static final String WORK_DIRECTORY_PREFIX = "audiobookcreator-";
    private static final String UNFINISHED_SUFFIX = ".part";
    private static final long MEGABYTE = 1024L * 1024;

    private final UUID id = UUID.randomUUID();
    private final Audiobook audiobook;
    private final File outputFile;
    private final Consumer<ProcessingProgress> progressListener;
    private final ExecutorService encodingPool;
    private final WorkSpace workSpace;

    private final FfmpegRunner ffmpeg = new FfmpegRunner();
    private final CompletableFuture<ProcessingResult> result = new CompletableFuture<>();
    private final CompletableFuture<Void> ended = new CompletableFuture<>();
    private final AtomicBoolean started = new AtomicBoolean();
    private final AtomicBoolean cancelRequested = new AtomicBoolean();

    // The encodings that have been handed to the pool, and how many of them are running. Guarded by this.
    private final List<Future<?>> encodings = new ArrayList<>();
    private int runningEncodings;

    // The first reason an encoding failed; the encodings that are stopped because of it leave it alone
    private final AtomicReference<IOException> encodingFailure = new AtomicReference<>();

    private final Object progressLock = new Object();
    private ProcessingProgress lastReportedProgress;

    /**
     * Creates a task. Nothing happens until it is started.
     *
     * @param audiobook the audiobook to create; it must not change while the task runs
     * @param progressListener receives the step and the progress whenever one of them changes, on a
     *        background thread (may be null)
     * @param encodingPool pool that runs the encodings; its size limits how many files are encoded at the
     *        same time
     * @param workSpace finds room for the temporary files
     */
    ProcessingTask(
            Audiobook audiobook,
            File outputFile,
            Consumer<ProcessingProgress> progressListener,
            ExecutorService encodingPool,
            WorkSpace workSpace) {
        this.audiobook = audiobook;
        this.outputFile = outputFile.getAbsoluteFile();
        this.progressListener = progressListener;
        this.encodingPool = encodingPool;
        this.workSpace = workSpace;
    }

    /**
     * Starts processing on a thread of its own. That thread coordinates the
     * work; the encodings themselves run on the shared pool.
     *
     * @return a future that completes with the result, exceptionally with the reason processing failed, or
     *         as cancelled if the task was cancelled. Cancelling the future cancels the task, as
     *         {@link #cancel()} does.
     * @throws IllegalStateException if the task has been started before
     */
    CompletableFuture<ProcessingResult> start() {
        if (!started.compareAndSet(false, true)) {
            throw new IllegalStateException("The task has already been started");
        }
        result.whenComplete((processed, error) -> {
            if (result.isCancelled()) {
                cancel();
            }
        });
        new Thread(this::run, "audiobook-" + id).start();
        return result;
    }

    /**
     * Asks the task to stop. The encodings that run are stopped at once, those that wait for a thread never
     * start, and the temporary files are removed. The future from {@link #start()} completes as cancelled.
     */
    void cancel() {
        if (!cancelRequested.compareAndSet(false, true)) {
            return;
        }
        logger.info("[Task {}] Cancellation requested for '{}'", id, outputFile.getName());
        stopEncodings();
    }

    /**
     * Stops the encodings that run and takes away the ones that wait for a thread, so that whoever waits
     * for them does not have to wait until the pool reaches them.
     */
    private void stopEncodings() {
        ffmpeg.stop();
        synchronized (this) {
            encodings.forEach(encoding -> encoding.cancel(false));
        }
    }

    /**
     * Returns a future that completes when the task has ended and cleaned up after itself, however it ended.
     * A cancelled task ends a moment after its result has completed as cancelled.
     */
    CompletableFuture<Void> ended() {
        return ended;
    }

    /**
     * Carries the task out on the calling thread and completes the result with how it went.
     */
    private void run() {
        try {
            logger.info("[Task {}] Starting to process '{}'", id, outputFile.getName());
            ProcessingResult processed = process();
            logger.info("[Task {}] Completed '{}'", id, outputFile.getName());
            result.complete(processed);
        } catch (Throwable e) {
            // Everything is caught, errors included: this is the last place that can tell the result about it.
            // Whatever a cancelled task ran into while it stopped is not a failure.
            if (cancelRequested.get()) {
                logger.info("[Task {}] Processing of '{}' was cancelled", id, outputFile.getName());
                result.cancel(false);
            } else {
                logger.error("[Task {}] Failed to process '{}': {}", id, outputFile.getName(), e.getMessage(), e);
                result.completeExceptionally(e);
            }
        } finally {
            ended.complete(null);
        }
    }

    /**
     * Encodes the input files and writes the finished M4B file.
     */
    private ProcessingResult process() throws IOException {
        List<File> inputFiles = audiobook.getAudioFiles().stream().map(AudioFile::getFile).toList();
        int fileCount = inputFiles.size();
        reportProgress(ProcessingStep.READING_FILES, 0.0, 0, fileCount);
        if (inputFiles.isEmpty()) {
            throw new IOException("The audiobook has no audio files");
        }
        Path outputDirectory = outputFile.getParentFile().toPath();
        if (!Files.isDirectory(outputDirectory) || !Files.isWritable(outputDirectory)) {
            throw new IOException("The folder " + outputDirectory + " does not exist or cannot be written to");
        }

        // A file that cannot be read counts as unknown here; encoding it reports the actual error
        List<AudioFileInfo> inputs = AudioFileInfo.readAll(inputFiles);
        checkCancelled();
        AudioFormat outputFormat = AudioFormat.forOutput(
                audiobook.getAudioQuality(), inputs.stream().map(AudioFileInfo::format).toList());
        logger.info("[Task {}] Encoding {} files to {} bps, {} Hz, {} (audio quality '{}')",
                id, fileCount, outputFormat.bitRate(), outputFormat.samplingRate(),
                outputFormat.channels() == 1 ? "mono" : "stereo", audiobook.getAudioQuality());

        long audioBytes = OutputSizeEstimator.audioBytes(inputs, outputFormat);
        File workDirectory = null;
        File unfinishedFile = null;
        try (WorkSpace.Room room = workSpace.claim(audioBytes, outputDirectory)) {
            workDirectory = Files.createTempDirectory(room.workDirectoryParent(), WORK_DIRECTORY_PREFIX + id).toFile();
            logger.info("[Task {}] About {} MB of temporary files will be written to {}",
                    id, audioBytes / MEGABYTE, workDirectory.getParent());

            String coverWarning = null;
            File cover = null;
            if (audiobook.getCoverImage() != null) {
                try {
                    cover = CoverArt.prepare(ffmpeg, audiobook.getCoverImage(), workDirectory);
                } catch (IOException e) {
                    coverWarning = "Saved without cover: the image " + audiobook.getCoverImage().getName()
                            + " could not be used. " + e.getMessage();
                    logger.warn("[Task {}] {}", id, coverWarning);
                }
            }

            List<File> parts = encodeParts(inputs, outputFormat, workDirectory);
            room.partsWritten();

            unfinishedFile = Files.createTempFile(
                    outputDirectory, outputFile.getName() + ".", UNFINISHED_SUFFIX).toFile();
            logger.info("[Task {}] Joining {} parts and writing title='{}', author='{}', series='{}', book={}",
                    id, parts.size(), audiobook.getTitle(), audiobook.getAuthor(), audiobook.getSeries(),
                    audiobook.getBookNumber());
            reportProgress(ProcessingStep.WRITING_FILE, PROGRESS_WHEN_ENCODED, fileCount, fileCount);
            M4bAssembler.assemble(ffmpeg, parts, workDirectory, unfinishedFile, audiobook, cover,
                    share -> reportProgress(ProcessingStep.WRITING_FILE,
                            PROGRESS_WHEN_ENCODED + share * (PROGRESS_WHEN_JOINED - PROGRESS_WHEN_ENCODED),
                            fileCount, fileCount));
            checkCancelled();
            if (unfinishedFile.length() == 0) {
                throw new IOException("The finished file is empty");
            }

            moveIntoPlace(unfinishedFile);
            reportProgress(ProcessingStep.WRITING_FILE, 1.0, fileCount, fileCount);
            return new ProcessingResult(outputFile, coverWarning);
        } finally {
            delete(unfinishedFile);
            deleteDirectory(workDirectory);
        }
    }

    /**
     * Encodes every input file to an AAC part in the output format. The files are encoded on the shared
     * pool, as many at a time as it allows.
     *
     * @return the parts, in the order of the input files
     */
    private List<File> encodeParts(List<AudioFileInfo> inputs, AudioFormat outputFormat, File workDirectory)
            throws IOException {

        int count = inputs.size();
        List<File> parts = new ArrayList<>(count);
        for (int index = 0; index < count; index++) {
            parts.add(new File(workDirectory, index + ".m4a"));
        }
        EncodingProgress progress = new EncodingProgress(progressWeights(inputs));

        // The files wait until the pool has a free thread; the first one to get a thread starts the encoding step
        reportProgress(ProcessingStep.WAITING_FOR_THREAD, 0.0, 0, count);
        List<Future<?>> submitted = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            int index = i;
            submitted.add(encodingPool.submit(
                    () -> encodePart(inputs.get(index), parts.get(index), outputFormat, index, count, progress)));
        }
        synchronized (this) {
            encodings.addAll(submitted);
        }
        // A cancellation that came while the encodings were handed over has not reached them
        if (cancelRequested.get()) {
            stopEncodings();
        }

        awaitEncodings(submitted);
        checkCancelled();
        if (encodingFailure.get() != null) {
            throw encodingFailure.get();
        }
        reportProgress(ProcessingStep.ENCODING, PROGRESS_WHEN_ENCODED, count, count);
        return parts;
    }

    /**
     * Encodes one input file, on a thread of the pool. A failure is recorded and stops the other encodings
     * of the audiobook, since the audiobook cannot be completed without this file.
     */
    private void encodePart(AudioFileInfo input, File part, AudioFormat outputFormat, int index, int count,
                            EncodingProgress progress) {
        if (!beginEncoding()) {
            return;
        }
        try {
            reportProgress(ProcessingStep.ENCODING, 0.0, 0, count);
            logger.info("[Task {}] Encoding file {}/{}: {}", id, index + 1, count, input.file().getName());
            AacEncoder.encode(ffmpeg, input, part, outputFormat, permil -> {
                progress.update(index, permil);
                reportEncoding(progress, count);
            });
            progress.complete(index);
            reportEncoding(progress, count);
        } catch (CancellationException e) {
            // Stopped because the task was cancelled or another file failed
        } catch (Throwable e) {
            // Everything is caught, errors included: what the pool's thread threw would otherwise go unseen
            IOException failure = new IOException(
                    "Could not encode '" + input.file().getName() + "': " + e.getMessage(), e);
            if (encodingFailure.compareAndSet(null, failure)) {
                stopEncodings();
            }
        } finally {
            endEncoding();
        }
    }

    /**
     * Tells that an encoding is about to run, unless the audiobook has been given up.
     *
     * @return false if the encoding must not run: the task is cancelled or another file has failed
     */
    private synchronized boolean beginEncoding() {
        if (cancelRequested.get() || encodingFailure.get() != null) {
            return false;
        }
        runningEncodings++;
        return true;
    }

    private synchronized void endEncoding() {
        runningEncodings--;
        notifyAll();
    }

    /**
     * Waits until every encoding has ended or will never run, also after a failure or a cancellation, so
     * that none is still writing when the parts are removed. A cancelled encoding counts as done at once,
     * while the one it stands for may still be stopping; those are waited for last.
     */
    private void awaitEncodings(List<Future<?>> submitted) {
        boolean interrupted = false;
        for (Future<?> encoding : submitted) {
            while (true) {
                try {
                    encoding.get();
                    break;
                } catch (CancellationException | ExecutionException e) {
                    // A cancelled encoding has nothing to tell; a failed one has recorded its failure itself
                    break;
                } catch (InterruptedException e) {
                    interrupted = true;
                    cancel();
                }
            }
        }
        synchronized (this) {
            while (runningEncodings > 0) {
                try {
                    wait();
                } catch (InterruptedException e) {
                    interrupted = true;
                }
            }
        }
        if (interrupted) {
            Thread.currentThread().interrupt();
        }
    }

    private void reportEncoding(EncodingProgress progress, int fileCount) {
        reportProgress(ProcessingStep.ENCODING,
                progress.fraction() * PROGRESS_WHEN_ENCODED, progress.completedCount(), fileCount);
    }

    /**
     * Returns the weights for the encoding progress: the lengths of the files, or their sizes if the length
     * of any file is unknown.
     */
    private static long[] progressWeights(List<AudioFileInfo> inputs) {
        boolean allDurationsKnown = inputs.stream().allMatch(AudioFileInfo::hasKnownDuration);
        return inputs.stream()
                .mapToLong(input -> allDurationsKnown ? input.durationMillis() : input.file().length())
                .toArray();
    }

    /**
     * Gives the finished file its name, replacing a file that has it. Where the system can, the file gets
     * the name in one step, so that no half-written file is ever seen under it.
     */
    private void moveIntoPlace(File finishedFile) throws IOException {
        try {
            Files.move(finishedFile.toPath(), outputFile.toPath(),
                    StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(finishedFile.toPath(), outputFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
        }
    }

    /**
     * Forwards the step and the progress to the listener when either has changed. The step, the fraction
     * and the number of encoded files never move backwards, even when several encodings report at the same
     * time. A listener that fails is logged and does not stop the processing.
     */
    private void reportProgress(ProcessingStep step, double fraction, int filesEncoded, int fileCount) {
        if (progressListener == null) {
            return;
        }
        synchronized (progressLock) {
            ProcessingProgress previous = lastReportedProgress;
            ProcessingProgress progress = previous == null
                    ? new ProcessingProgress(step, fraction, filesEncoded, fileCount)
                    : new ProcessingProgress(
                            step.compareTo(previous.step()) > 0 ? step : previous.step(),
                            Math.max(fraction, previous.fraction()),
                            Math.max(filesEncoded, previous.filesEncoded()),
                            fileCount);
            if (progress.equals(previous)) {
                return;
            }
            lastReportedProgress = progress;
            try {
                // Under the lock, so that the listener gets the reports in the order they were made
                progressListener.accept(progress);
            } catch (RuntimeException e) {
                logger.warn("[Task {}] The progress listener failed: {}", id, e.getMessage(), e);
            }
        }
    }

    private void checkCancelled() {
        if (cancelRequested.get()) {
            throw new CancellationException("Processing was cancelled");
        }
    }

    /**
     * Removes a file the task has written, if there is one. A file that cannot be removed is only logged.
     */
    private void delete(File file) {
        if (file != null && file.exists() && !file.delete()) {
            logger.warn("[Task {}] Could not delete {}", id, file);
        }
    }

    /**
     * Removes the work directory and the files in it. It holds no directories of its own.
     */
    private void deleteDirectory(File directory) {
        if (directory == null) {
            return;
        }
        File[] files = directory.listFiles();
        if (files != null) {
            for (File file : files) {
                delete(file);
            }
        }
        delete(directory);
    }
}
