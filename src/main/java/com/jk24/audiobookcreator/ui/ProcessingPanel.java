package com.jk24.audiobookcreator.ui;

import com.jk24.audiobookcreator.model.Audiobook;
import com.jk24.audiobookcreator.processing.AudiobookProcessor;
import com.jk24.audiobookcreator.processing.ProcessingProgress;
import com.jk24.audiobookcreator.processing.ProcessingResult;
import com.jk24.audiobookcreator.settings.UserSettings;
import com.jk24.audiobookcreator.ui.component.ExplanationTooltip;
import com.jk24.audiobookcreator.ui.component.Layouts;
import com.jk24.audiobookcreator.ui.component.ToggleSwitch;
import com.jk24.audiobookcreator.ui.style.Spacing;
import com.jk24.audiobookcreator.ui.style.StyleClass;
import com.jk24.audiobookcreator.ui.style.UiScale;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Panel that lists the audiobooks being processed with their progress and
 * status. It starts the processing and lets a failed audiobook be tried
 * again. Completed audiobooks stay in the list, or leave it as soon as they
 * are completed if the user has chosen that. Any audiobook can be removed
 * from the list; one that is still being processed is cancelled first.
 */
final class ProcessingPanel extends VBox {
    private static final Logger logger = LoggerFactory.getLogger(ProcessingPanel.class);

    // The panel is never narrower than a card with the longest status, "Error while joining files and writing
    // metadata", and the Retry button beside it need, next to the list's scroll bar. A list does not ask for
    // the width of its cards by itself, and a card never shortens its status, so this has to be reviewed when
    // a status text or the size of the text changes.
    private static final double MIN_WIDTH = UiScale.of(400);

    // Room for the heading and three cards
    private static final double MIN_HEIGHT = UiScale.of(408);

    private final AudiobookProcessor processor;
    private final ObservableList<ProcessingItem> items = FXCollections.observableArrayList();
    // The processing of each item that has not ended yet; cancelling it stops the work
    private final Map<ProcessingItem, CompletableFuture<ProcessingResult>> unfinished = new HashMap<>();
    private final ListView<ProcessingItem> listView;
    private final ToggleSwitch removeCompletedSwitch;

    /**
     * Creates the panel with an empty list.
     *
     * @param settings supplies the choice to remove completed audiobooks, and remembers it when it is changed
     */
    ProcessingPanel(AudiobookProcessor processor, UserSettings settings) {
        this.processor = processor;

        setSpacing(Spacing.STANDARD);
        setMinSize(MIN_WIDTH, MIN_HEIGHT);
        getStyleClass().add(StyleClass.PANEL);

        Label titleLabel = new Label("Processing Status");
        titleLabel.getStyleClass().add(StyleClass.TEXT_HEADING);

        listView = new ListView<>(items);
        listView.setCellFactory(view -> new ProcessingItemCell(this::retry, this::remove));
        listView.getStyleClass().add(StyleClass.PLAIN);
        VBox.setVgrow(listView, Priority.ALWAYS);

        removeCompletedSwitch = new ToggleSwitch("Autoremove");
        removeCompletedSwitch.setTooltip(new ExplanationTooltip("""
                Removes books
                from the list when
                they are complete"""));
        removeCompletedSwitch.setSelected(settings.isRemoveCompleted());
        removeCompletedSwitch.selectedProperty().addListener((observable, wasSelected, isSelected) -> {
            settings.setRemoveCompleted(isSelected);
            removeCompletedIfChosen();
        });

        // The switch stands at the right end of the heading row. Neither it nor the heading is ever shortened;
        // the smallest size of the window leaves room for both.
        titleLabel.setMinWidth(Region.USE_PREF_SIZE);
        removeCompletedSwitch.setMinWidth(Region.USE_PREF_SIZE);
        HBox heading = new HBox(Spacing.STANDARD, titleLabel, Layouts.spacer(), removeCompletedSwitch);
        heading.setAlignment(Pos.CENTER_LEFT);

        getChildren().addAll(heading, listView);
    }

    /**
     * Adds an audiobook to the list and starts processing it.
     * Must be called on the JavaFX application thread.
     */
    void process(Audiobook audiobook, File outputFile) {
        ProcessingItem item = new ProcessingItem(audiobook, outputFile);
        add(item);
        listView.scrollTo(item);
        start(item);
    }

    /**
     * Returns whether an audiobook in the list that has not ended yet is being written to the given file.
     */
    boolean isWriting(File outputFile) {
        return unfinished.keySet().stream().anyMatch(item -> item.getOutputFile().equals(outputFile));
    }

    /**
     * Adds an item to the list without processing it, and follows it: when it is completed, it leaves the
     * list if the user has chosen that. The preview of the user interface fills the list with items in
     * every state this way.
     */
    void add(ProcessingItem item) {
        items.add(item);
        item.changesProperty().addListener(observable -> removeCompletedIfChosen());
    }

    /**
     * Takes the completed items out of the list if the user has chosen that.
     */
    private void removeCompletedIfChosen() {
        if (removeCompletedSwitch.isSelected()) {
            items.removeIf(item -> item.getStatus() == ProcessingItem.Status.COMPLETED);
        }
    }

    /**
     * Takes an item out of the list. If it is still being processed, the processing is cancelled: its
     * encodings are stopped and its temporary files are removed.
     */
    private void remove(ProcessingItem item) {
        CompletableFuture<ProcessingResult> processing = unfinished.remove(item);
        if (processing != null) {
            logger.info("Cancelling the processing of '{}'", item.getFileName());
            processing.cancel(true);
        }
        items.remove(item);
    }

    /**
     * Processes a failed item again, from the start.
     */
    private void retry(ProcessingItem item) {
        item.resetForRetry();
        start(item);
    }

    /**
     * Starts processing an item and keeps the item up to date while it runs.
     */
    private void start(ProcessingItem item) {
        logger.info("Processing '{}' with audio quality '{}'",
                item.getFileName(), item.getAudiobook().getAudioQuality());

        // The reports come from background threads, often faster than they can be shown. A report that
        // arrives before the one before it has been shown takes its place, so the item always gets the
        // latest report and the window is asked to show at most one at a time.
        AtomicReference<ProcessingProgress> latestReport = new AtomicReference<>();
        CompletableFuture<ProcessingResult> processing =
                processor.process(item.getAudiobook(), item.getOutputFile(), report -> {
                    if (latestReport.getAndSet(report) == null) {
                        Platform.runLater(() -> item.update(latestReport.getAndSet(null)));
                    }
                });
        unfinished.put(item, processing);

        processing.whenComplete((result, failure) -> Platform.runLater(() -> {
            // The processing of a removed item was cancelled, and it has nothing left to show
            if (processing.isCancelled()) {
                return;
            }
            unfinished.remove(item, processing);
            if (failure == null) {
                item.markCompleted(result.warning());
            } else {
                item.markFailed(failure.getMessage() != null ? failure.getMessage() : failure.toString());
            }
        }));
    }
}
