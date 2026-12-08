package com.jk24.audiobookcreator.processing;

import com.jk24.audiobookcreator.model.Audiobook;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

/**
 * Starts the processing of audiobooks, and ends what is left of it when the
 * application closes.
 * <p>
 * All audiobooks share one pool of encoding threads, so the thread count is
 * a limit for the whole application and not for each audiobook. Every
 * encoding keeps one processor core busy, so the limit is never higher than
 * the number of cores.
 */
public final class AudiobookProcessor implements AutoCloseable {
    private static final Logger logger = LoggerFactory.getLogger(AudiobookProcessor.class);

    // A thread that has had nothing to encode for this long ends, and a new one is started when needed
    private static final long IDLE_THREAD_SECONDS = 30;

    // Cancelled audiobooks stop within a second; closing does not wait longer than this for them
    private static final long CLOSE_TIMEOUT_SECONDS = 15;

    private final ThreadPoolExecutor encodingPool;
    private final WorkSpace workSpace;
    private final Set<ProcessingTask> unfinishedTasks = ConcurrentHashMap.newKeySet();

    /**
     * Creates a processor that uses all processor cores.
     */
    public AudiobookProcessor() {
        this(new WorkSpace());
    }

    /**
     * Creates a processor that uses all processor cores.
     *
     * @param workSpace finds room for the temporary files of the audiobooks
     */
    AudiobookProcessor(WorkSpace workSpace) {
        this.workSpace = workSpace;
        AtomicInteger threadNumber = new AtomicInteger();
        encodingPool = new ThreadPoolExecutor(
                getMaxThreadCount(), getMaxThreadCount(), IDLE_THREAD_SECONDS, TimeUnit.SECONDS,
                new LinkedBlockingQueue<>(),
                runnable -> {
                    Thread thread = new Thread(runnable, "encoding-" + threadNumber.incrementAndGet());
                    thread.setDaemon(true); // idle encoding threads must not keep the application running
                    return thread;
                });
        encodingPool.allowCoreThreadTimeOut(true);
    }

    /**
     * Returns the highest useful thread count on this computer: its number of processor cores.
     */
    public static int getMaxThreadCount() {
        return Math.max(1, Runtime.getRuntime().availableProcessors());
    }

    /**
     * Returns how many files are encoded at the same time, across all audiobooks.
     */
    public int getThreadCount() {
        return encodingPool.getCorePoolSize();
    }

    /**
     * Sets how many files are encoded at the same time, across all audiobooks. Values outside 1 to
     * {@link #getMaxThreadCount()} are adjusted to the nearest limit. Encodings that are already running
     * finish.
     */
    public void setThreadCount(int threadCount) {
        int limit = Math.max(1, Math.min(threadCount, getMaxThreadCount()));
        // The pool rejects a core size above its maximum size, so the order depends on the direction
        if (limit > encodingPool.getMaximumPoolSize()) {
            encodingPool.setMaximumPoolSize(limit);
            encodingPool.setCorePoolSize(limit);
        } else {
            encodingPool.setCorePoolSize(limit);
            encodingPool.setMaximumPoolSize(limit);
        }
    }

    /**
     * Starts turning an audiobook into an M4B file. The audiobook is copied, so it can be changed
     * afterwards without affecting what is processed.
     * <p>
     * The file is written under a temporary name and gets its own name when it is complete; a file that
     * already has that name is replaced then, and not before.
     *
     * @param outputFile the file to create; its folder has to exist
     * @param progressListener receives the step and the progress whenever one of them changes, on a
     *        background thread (may be null)
     * @return a future that completes with the result, or exceptionally if processing fails. Cancelling it
     *         stops the processing: the encodings that run are stopped and the temporary files are removed.
     */
    public CompletableFuture<ProcessingResult> process(
            Audiobook audiobook, File outputFile, Consumer<ProcessingProgress> progressListener) {
        ProcessingTask task =
                new ProcessingTask(audiobook.copy(), outputFile, progressListener, encodingPool, workSpace);
        unfinishedTasks.add(task);
        task.ended().thenRun(() -> unfinishedTasks.remove(task));
        return task.start();
    }

    /**
     * Cancels every audiobook that is still being processed and waits until they have stopped and removed
     * their temporary files. Nothing can be processed afterwards.
     */
    @Override
    public void close() {
        CompletableFuture<?>[] endings =
                unfinishedTasks.stream().map(ProcessingTask::ended).toArray(CompletableFuture<?>[]::new);
        unfinishedTasks.forEach(ProcessingTask::cancel);
        try {
            CompletableFuture.allOf(endings).get(CLOSE_TIMEOUT_SECONDS, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (ExecutionException | TimeoutException e) {
            logger.warn("Not every audiobook had stopped when the processor was closed: {}", e.toString());
        }
        encodingPool.shutdownNow();
    }
}
