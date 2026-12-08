package com.jk24.audiobookcreator.ui;

import javafx.application.Platform;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BiConsumer;
import java.util.function.Supplier;

/**
 * Runs work that reads files away from the JavaFX application thread, so
 * that a slow disk or a large file never holds up the window, and hands the
 * outcome back on that thread.
 */
final class Background {
    private static final AtomicInteger threadCount = new AtomicInteger();

    private static final ExecutorService threads = Executors.newCachedThreadPool(runnable -> {
        Thread thread = new Thread(runnable, "background-" + threadCount.incrementAndGet());
        thread.setDaemon(true); // work for the window must not keep the application running
        return thread;
    });

    private Background() {
    }

    /**
     * Carries out some work on a background thread.
     *
     * @param work what to do; it must not touch the user interface
     * @param whenDone receives what the work returned, or null and what it threw, on the JavaFX application
     *        thread
     */
    static <T> void run(Supplier<T> work, BiConsumer<T, Throwable> whenDone) {
        threads.execute(() -> {
            T result = null;
            Throwable failure = null;
            try {
                result = work.get();
            } catch (RuntimeException e) {
                failure = e;
            }
            T outcome = result;
            Throwable thrown = failure;
            Platform.runLater(() -> whenDone.accept(outcome, thrown));
        });
    }
}
