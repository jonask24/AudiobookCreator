package com.jk24.audiobookcreator.ui;

import com.jk24.audiobookcreator.model.Audiobook;
import com.jk24.audiobookcreator.processing.AudiobookProcessor;
import com.jk24.audiobookcreator.processing.EmbeddedCovers;
import com.jk24.audiobookcreator.settings.UserSettings;
import com.jk24.audiobookcreator.ui.component.Dialogs;
import com.jk24.audiobookcreator.ui.style.Spacing;
import com.jk24.audiobookcreator.ui.style.Theme;
import com.jk24.audiobookcreator.ui.style.UiScale;
import javafx.application.HostServices;
import javafx.event.EventTarget;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.ComboBoxBase;
import javafx.scene.control.ListCell;
import javafx.scene.control.ScrollBar;
import javafx.scene.control.Spinner;
import javafx.scene.control.SplitPane;
import javafx.scene.control.TextInputControl;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Background;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Region;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.util.function.Predicate;

/**
 * The content of the application window: the title bar, the panel where a
 * new audiobook is put together and the panel with the audiobooks that are
 * being processed. When the user asks for the audiobook in the editor to be
 * processed, it is handed to the processing panel and the editor gets the
 * next audiobook.
 * <p>
 * The view draws the title bar itself, so it has to be the root of a window
 * with the extended style. On a system without that style the window keeps
 * its normal title bar and buttons, and the view lies below them.
 */
final class MainView extends BorderPane {
    private static final Logger logger = LoggerFactory.getLogger(MainView.class);

    // The editor starts this wide, and can be made narrower down to the smallest width that still shows it
    // well. The width the user chooses is saved in the pixels of the design, so that it holds at any scale.
    private static final double EDITOR_DESIGN_WIDTH = 520;
    private static final double EDITOR_MIN_WIDTH = UiScale.of(470);

    // The style class JavaFX gives the divider of a split pane
    private static final String DIVIDER_STYLE_CLASS = "split-pane-divider";

    private final UserSettings settings;
    private final EmbeddedCovers embeddedCovers;
    private final BorderPane editorPane;
    private final ProcessingPanel processingPanel;
    private AudiobookEditorPanel editorPanel;

    // The width of the editor that the user chose by dragging the divider
    private double chosenEditorWidth;
    private boolean draggingDivider;

    /**
     * Creates the view with an empty audiobook in the editor.
     *
     * @param embeddedCovers finds the covers that audio files carry inside them
     * @param stage the window the view is the content of
     * @param hostServices opens the page of the project in the user's web browser
     */
    MainView(UserSettings settings, AudiobookProcessor processor, EmbeddedCovers embeddedCovers, Stage stage,
             HostServices hostServices) {
        this.settings = settings;
        this.embeddedCovers = embeddedCovers;

        setTop(new TitleBar(settings, processor, stage, hostServices, this::applyTheme));

        editorPane = new BorderPane();
        editorPane.setMinWidth(EDITOR_MIN_WIDTH);
        processingPanel = new ProcessingPanel(processor, settings);

        // The divider between the editor and the processing panel can be dragged. The editor keeps its width when
        // the window changes size, so the processing panel takes what is gained or lost. The split pane itself
        // would keep the share of each side instead, so the divider is placed again whenever the width changes.
        chosenEditorWidth = UiScale.of(settings.getEditorWidth(EDITOR_DESIGN_WIDTH));
        SplitPane content = new SplitPane(editorPane, processingPanel);
        keepChosenEditorWidth(content);
        setCenter(content);
        BorderPane.setMargin(content, new Insets(0, Spacing.STANDARD, Spacing.STANDARD, Spacing.STANDARD));

        // The stylesheet belongs to the scene, so the theme is applied once the view is placed in one.
        // The view takes the keyboard focus itself, so that no field in the title bar is lit up from the start.
        sceneProperty().addListener((observable, oldScene, newScene) -> {
            applyTheme(Theme.fromId(settings.getThemeId()));
            requestFocus();
        });

        // A press on an empty area lets go of what was in use: the selected audio files and the field that
        // has the keyboard focus
        addEventFilter(MouseEvent.MOUSE_PRESSED, event -> {
            if (isEmptyArea(event.getTarget())) {
                editorPanel.clearFileSelection();
                requestFocus();
            }
        });

        // While the window is made larger, the system shows the fill of the scene where the view is not drawn
        // yet. The fill follows the background that the theme gives this view, so that nothing flashes there.
        backgroundProperty().addListener((observable, oldBackground, newBackground) -> matchSceneFillToBackground());

        Audiobook first = new Audiobook();
        first.setAudioQuality(settings.getAudioQuality());
        edit(first);
    }

    /**
     * Returns the panel in which the audiobook is put together. The preview of the user interface fills it.
     */
    AudiobookEditorPanel getEditorPanel() {
        return editorPanel;
    }

    /**
     * Returns the panel with the audiobooks that are processed. The preview of the user interface fills it.
     */
    ProcessingPanel getProcessingPanel() {
        return processingPanel;
    }

    /**
     * Shows an audiobook in the editor, in place of the one that was there.
     */
    private void edit(Audiobook audiobook) {
        editorPanel = new AudiobookEditorPanel(audiobook, settings, embeddedCovers, this::processCurrentAudiobook);
        editorPane.setCenter(editorPanel);
    }

    /**
     * Starts processing the audiobook in the editor and puts the next audiobook of the series in the editor.
     * Nothing is processed without a book folder, or while the same file is already being created. A file
     * that already exists is only replaced if the user agrees to it.
     */
    private void processCurrentAudiobook() {
        Audiobook audiobook = editorPanel.getAudiobook();
        File bookFolder = editorPanel.getBookFolder();
        if (bookFolder == null) {
            Dialogs.showWarning(getScene().getWindow(), "No Book Folder",
                    "Choose the folder to save the audiobook in first, with the button above the audio files.");
            return;
        }

        File outputFile = new File(bookFolder, audiobook.getFileName());
        if (processingPanel.isWriting(outputFile)) {
            Dialogs.showWarning(getScene().getWindow(), "Already Being Processed",
                    outputFile.getName() + " is already being created in the book folder. "
                            + "Change the title or the book number, or wait until it is completed.");
            return;
        }
        if (outputFile.exists() && !Dialogs.confirm(getScene().getWindow(), "Replace File?",
                outputFile.getName() + " already exists in the book folder. Replace it?", "Replace")) {
            return;
        }

        logger.info("Processing '{}' to {}", audiobook.getTitle(), outputFile);
        processingPanel.process(audiobook, outputFile);

        Audiobook next = audiobook.nextInSeries();
        next.setAudioQuality(settings.getAudioQuality());
        edit(next);
    }

    /**
     * Gives the editor the width the user chose, last time or by dragging the divider. When the window is too
     * narrow for that width beside the processing panel, the editor gives way, down to its smallest width, and
     * it gets the chosen width back as the window grows again.
     */
    private void keepChosenEditorWidth(SplitPane splitPane) {
        splitPane.widthProperty().addListener(observable -> placeDivider(splitPane));

        // Only a drag of the divider is the user's choice of width. The editor also changes width when the
        // window is too narrow for it, and that width must not be taken for the chosen one.
        splitPane.addEventFilter(MouseEvent.MOUSE_PRESSED, event -> draggingDivider = isOnDivider(event.getTarget()));
        splitPane.addEventFilter(MouseEvent.MOUSE_RELEASED, event -> {
            if (draggingDivider && editorPane.getWidth() > 0) {
                chosenEditorWidth = editorPane.getWidth();
                settings.setEditorWidth(chosenEditorWidth / UiScale.FACTOR);
            }
            draggingDivider = false;
        });
    }

    /**
     * Places the divider so that the editor gets the chosen width, or as much of it as there is room for.
     */
    private void placeDivider(SplitPane splitPane) {
        double width = splitPane.getWidth();
        if (width <= 0) {
            return;
        }
        double dividerWidth = splitPane.lookup("." + DIVIDER_STYLE_CLASS) instanceof Region divider
                ? Math.max(divider.getWidth(), divider.prefWidth(-1))
                : 0;
        splitPane.setDividerPosition(0, dividerPosition(
                width, dividerWidth, chosenEditorWidth, EDITOR_MIN_WIDTH, processingPanel.minWidth(-1)));
    }

    /**
     * Returns where the divider of a split pane has to stand for the first side to get a wanted width, or
     * as much of it as the second side leaves room for, but never less than its smallest width. A split pane
     * places its divider as a share of its own width, measured to the middle of the divider.
     *
     * @param width the width of the split pane
     * @param firstMinWidth the smallest width of the first side
     * @param secondMinWidth the smallest width of the second side
     * @return the position, as a share of the width
     */
    static double dividerPosition(double width, double dividerWidth, double wantedFirstWidth,
                                  double firstMinWidth, double secondMinWidth) {
        double room = width - dividerWidth - secondMinWidth;
        double firstWidth = Math.max(firstMinWidth, Math.min(wantedFirstWidth, room));
        return (firstWidth + dividerWidth / 2) / width;
    }

    /**
     * Returns whether a press on the target reaches nothing that can be used: no button, field or scroll
     * bar, no row of the audio file list and not the divider between the panels.
     */
    private boolean isEmptyArea(EventTarget target) {
        return !isOnDivider(target) && !isIn(target, MainView::takesPresses);
    }

    /**
     * Returns whether the target is the divider between the panels or a part of it.
     */
    private boolean isOnDivider(EventTarget target) {
        return isIn(target, node -> node.getStyleClass().contains(DIVIDER_STYLE_CLASS));
    }

    /**
     * Returns whether the target, or anything in this view that it is a part of, is of the given kind.
     */
    private boolean isIn(EventTarget target, Predicate<Node> kind) {
        Node node = target instanceof Node targetNode ? targetNode : null;
        while (node != null && node != this) {
            if (kind.test(node)) {
                return true;
            }
            node = node.getParent();
        }
        return false;
    }

    /**
     * Returns whether a node does something of its own with a press: a button, a field, a scroll bar or a
     * row of the audio file list.
     */
    private static boolean takesPresses(Node node) {
        return node instanceof ButtonBase || node instanceof TextInputControl || node instanceof ComboBoxBase
                || node instanceof Spinner || node instanceof ScrollBar
                || (node instanceof ListCell<?> cell && !cell.isEmpty()
                        && cell.getListView() instanceof AudioFileListView);
    }

    /**
     * Gives the scene the colour that the theme gives the background of this view.
     */
    private void matchSceneFillToBackground() {
        Background background = getBackground();
        if (getScene() != null && background != null && !background.getFills().isEmpty()) {
            getScene().setFill(background.getFills().get(0).getFill());
        }
    }

    /**
     * Gives the scene the view is in the look of a theme. Without a scene nothing happens; the view applies
     * the chosen theme when it is placed in one.
     */
    private void applyTheme(Theme theme) {
        if (getScene() != null) {
            theme.applyTo(getScene());
            logger.debug("Applied the theme {}", theme.getId());
        }
    }
}
