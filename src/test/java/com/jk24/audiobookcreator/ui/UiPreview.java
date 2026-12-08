package com.jk24.audiobookcreator.ui;

import com.jk24.audiobookcreator.AudiobookCreatorLauncher;
import com.jk24.audiobookcreator.model.Audiobook;
import com.jk24.audiobookcreator.processing.ProcessingProgress;
import com.jk24.audiobookcreator.processing.ProcessingStep;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.stage.Window;
import javafx.util.Duration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import java.io.File;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Opens the application with content already in it, to look at the user
 * interface without setting anything up: audio files with a cover in the
 * editor, and audiobooks in every state in the processing panel, where the
 * ones that are not finished go through the processing steps by themselves.
 * Nothing is processed and no file is written.
 * <p>
 * It is not one of the tests: it runs only when the system property
 * {@code preview} is {@code true}, and it ends when the window is closed.
 * The script {@code .local/preview.sh} starts it that way, with settings of
 * its own so that the real ones are left alone. The audio files come from
 * the folder in the system property {@code preview.audio}, by default one of
 * the sample folders in {@code .local/test-audio}. Without that folder the
 * editor starts empty.
 */
public class UiPreview {
    private static final String AUDIO_FOLDER = System.getProperty("preview.audio", ".local/test-audio/book-17min");
    private static final Duration STEP_INTERVAL = Duration.millis(150);
    private static final double STEP = 0.01;

    // The sample audiobooks have this many files, and encoding them is this share of the work
    private static final int FILE_COUNT = 24;
    private static final double ENCODING_SHARE = 0.9;

    @Test
    @EnabledIfSystemProperty(named = "preview", matches = "true")
    public void open() {
        Thread filler = new Thread(UiPreview::fillWhenTheWindowIsOpen, "preview-filler");
        filler.setDaemon(true);
        filler.start();

        AudiobookCreatorLauncher.main(new String[0]);
    }

    /**
     * Waits for the window to open and fills it then. The window is looked for on the JavaFX application
     * thread, which is there a moment after the launcher has been called.
     */
    private static void fillWhenTheWindowIsOpen() {
        AtomicBoolean filled = new AtomicBoolean();
        while (!filled.get()) {
            try {
                Thread.sleep(100);
                Platform.runLater(() -> {
                    if (!filled.get() && Window.getWindows().stream().anyMatch(Window::isShowing)) {
                        filled.set(true);
                        fill();
                    }
                });
            } catch (IllegalStateException e) {
                // JavaFX has not started yet
            } catch (InterruptedException e) {
                return;
            }
        }
    }

    private static void fill() {
        MainView mainView = (MainView) Window.getWindows().get(0).getScene().getRoot();

        File[] audioFiles = new File(AUDIO_FOLDER).listFiles();
        if (audioFiles != null) {
            // The cover of the sample folder is found with its audio files
            mainView.getEditorPanel().addAudioFiles(List.of(audioFiles));
        }

        ProcessingItem completed = item("01 The First Book.m4b");
        completed.markCompleted(null);
        ProcessingItem failed = item("02 A Book With a Very Long Title That Does Not Fit on One Line.m4b");
        failed.update(progressAt(0.6));
        failed.markFailed("Could not encode 'chapter 4.mp3': Invalid data found when processing input");
        ProcessingItem running = item("03 The Third Book.m4b");
        running.update(progressAt(0.35));
        ProcessingItem waiting = item("04 The Fourth Book.m4b");
        waiting.update(new ProcessingProgress(ProcessingStep.WAITING_FOR_THREAD, 0.0, 0, FILE_COUNT));
        ProcessingItem pending = item("05 The Fifth Book.m4b");

        ProcessingPanel panel = mainView.getProcessingPanel();
        List.of(completed, failed, running, waiting, pending).forEach(panel::add);
        advance(new ArrayDeque<>(List.of(running, waiting, pending)));
    }

    /**
     * Returns the progress an audiobook of the sample size reports when the given share of the work is done.
     */
    private static ProcessingProgress progressAt(double fraction) {
        if (fraction >= ENCODING_SHARE) {
            return new ProcessingProgress(ProcessingStep.WRITING_FILE, fraction, FILE_COUNT, FILE_COUNT);
        }
        int filesEncoded = (int) (fraction / ENCODING_SHARE * FILE_COUNT);
        return new ProcessingProgress(ProcessingStep.ENCODING, fraction, filesEncoded, FILE_COUNT);
    }

    private static ProcessingItem item(String fileName) {
        return new ProcessingItem(new Audiobook(), new File("Fantasy Series", fileName));
    }

    /**
     * Moves the first unfinished item forward step by step, completes it and goes on with the next one.
     */
    private static void advance(Deque<ProcessingItem> unfinished) {
        Timeline timeline = new Timeline();
        timeline.getKeyFrames().add(new KeyFrame(STEP_INTERVAL, event -> {
            ProcessingItem current = unfinished.peek();
            if (current == null) {
                timeline.stop();
                return;
            }
            if (current.getProgress() >= 1.0) {
                current.markCompleted(null);
                unfinished.remove();
            } else {
                current.update(progressAt(current.getProgress() + STEP));
            }
        }));
        timeline.setCycleCount(Timeline.INDEFINITE);
        timeline.play();
    }
}
