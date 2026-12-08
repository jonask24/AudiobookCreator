package com.jk24.audiobookcreator.ui;

import com.jk24.audiobookcreator.model.Audiobook;
import com.jk24.audiobookcreator.model.AudioFile;
import com.jk24.audiobookcreator.ui.style.StyleClass;
import com.jk24.audiobookcreator.ui.style.UiScale;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.collections.FXCollections;
import javafx.css.PseudoClass;
import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.SelectionMode;
import javafx.scene.input.DataFormat;
import javafx.scene.input.DragEvent;
import javafx.scene.input.Dragboard;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.TransferMode;
import javafx.util.Duration;

import java.io.File;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * The audio files of an audiobook, as a list of slim rows in playback order.
 * <p>
 * Several rows can be selected with Ctrl-click and Shift-click. Selected
 * rows are moved by dragging them, or with Alt and the arrow keys, and
 * removed with the Delete or the Backspace key, or with the remove button of
 * the panel. Files and folders dropped on the list from outside the
 * application are added. Every change is written to the audiobook.
 */
final class AudioFileListView extends ListView<AudioFile> {

    /** Marks a drag that moves rows of a list, as opposed to files dragged in from outside. */
    static final DataFormat DRAGGED_ROWS = new DataFormat("application/x-audiobookcreator-rows");

    private static final PseudoClass DROP_ABOVE = PseudoClass.getPseudoClass("drop-above");
    private static final PseudoClass DROP_BELOW = PseudoClass.getPseudoClass("drop-below");

    // While rows are dragged this close to the top or the bottom of the list, the list scrolls a row at a time
    private static final double SCROLL_EDGE = UiScale.of(24);
    private static final Duration SCROLL_INTERVAL = Duration.millis(60);

    private static final int NO_GAP = -1;

    private final Audiobook audiobook;
    private Runnable onChanged = () -> { };

    // Runs while dragged rows are held near an edge. A drag only tells of itself when the pointer moves, so
    // the scrolling has to go on by itself.
    private final Timeline edgeScrolling;
    private int scrollDirection;
    private double dragY;

    AudioFileListView(Audiobook audiobook) {
        super(FXCollections.observableArrayList(audiobook.getAudioFiles()));
        this.audiobook = audiobook;

        getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        getStyleClass().addAll(StyleClass.PLAIN, StyleClass.COMPACT);

        Label placeholder = new Label("Drop audio files or press +");
        placeholder.getStyleClass().add(StyleClass.MUTED);
        setPlaceholder(placeholder);

        setCellFactory(view -> new AudioFileCell());

        edgeScrolling = new Timeline(new KeyFrame(SCROLL_INTERVAL, event -> scrollOneRow()));
        edgeScrolling.setCycleCount(Animation.INDEFINITE);

        addEventFilter(KeyEvent.KEY_PRESSED, this::handleKey);
        setOnDragOver(this::handleDragOver);
        setOnDragExited(event -> endDrag());
        setOnDragDropped(this::handleDrop);
    }

    /**
     * Sets what happens after files have been added, removed or moved.
     */
    void setOnChanged(Runnable onChanged) {
        this.onChanged = onChanged;
    }

    /**
     * Adds the files that are in a supported audio format after the ones that are already in the list. A
     * folder stands for the files in it. Files that are in the list already are not added again. The added
     * files are sorted by name among themselves; the order of the others is kept.
     *
     * @return true if any file was added
     */
    boolean addFiles(List<File> files) {
        Set<File> present = getItems().stream()
                .map(audioFile -> audioFile.getFile().getAbsoluteFile())
                .collect(Collectors.toSet());
        List<AudioFile> added = files.stream()
                .flatMap(AudioFileListView::filesOf)
                .filter(AudioFile::isSupported)
                .map(File::getAbsoluteFile)
                .distinct()
                .filter(file -> !present.contains(file))
                .map(AudioFile::new)
                .toList();
        if (added.isEmpty()) {
            return false;
        }
        List<AudioFile> order = new ArrayList<>(getItems());
        order.addAll(AudioFileOrder.sortedByName(added));
        apply(order);
        return true;
    }

    /**
     * Returns a file itself, or the files that lie directly in it if it is a folder.
     */
    private static Stream<File> filesOf(File fileOrFolder) {
        File[] content = fileOrFolder.listFiles(File::isFile);
        return content == null ? Stream.of(fileOrFolder) : Stream.of(content);
    }

    /**
     * Takes the selected files out of the list and the audiobook.
     */
    void removeSelected() {
        List<Integer> selected = selectedPositions();
        if (selected.isEmpty()) {
            return;
        }
        getSelectionModel().clearSelection();
        apply(AudioFileOrder.without(getItems(), selected));
    }

    /**
     * Shows a new order in the list and writes it to the audiobook.
     */
    private void apply(List<AudioFile> order) {
        getItems().setAll(order);
        audiobook.setAudioFiles(order);
        onChanged.run();
    }

    private List<Integer> selectedPositions() {
        return getSelectionModel().getSelectedIndices().stream().sorted().toList();
    }

    /**
     * Moves the selected rows to a gap between the rows, keeps them selected and in view.
     *
     * @param gap 0 is before the first row and the number of rows is after the last one
     * @return true if the order changed
     */
    private boolean moveSelectionTo(int gap) {
        List<Integer> selected = selectedPositions();
        if (selected.isEmpty()) {
            return false;
        }
        List<AudioFile> order = AudioFileOrder.moved(getItems(), selected, gap);
        if (order.equals(getItems())) {
            return false;
        }
        int firstMoved = AudioFileOrder.positionAfterMove(selected, gap);
        apply(order);
        getSelectionModel().clearSelection();
        getSelectionModel().selectRange(firstMoved, firstMoved + selected.size());
        bringIntoView(firstMoved, firstMoved + selected.size() - 1);
        return true;
    }

    /**
     * Scrolls the list if the rows from the first to the last position are not all shown.
     */
    private void bringIntoView(int first, int last) {
        List<AudioFileCell> shown = shownRows();
        if (shown.isEmpty()) {
            return;
        }
        int firstShown = shown.get(0).getIndex();
        int lastShown = shown.get(shown.size() - 1).getIndex();
        if (first <= firstShown) {
            scrollTo(first);
        } else if (last >= lastShown) {
            // The last row that is shown may be cut off, so one more row is brought up
            scrollTo(Math.min(first, firstShown + last - lastShown + 1));
        }
    }

    /**
     * Removes the selected rows on Delete or Backspace, and moves them one step on Alt with an arrow key.
     */
    private void handleKey(KeyEvent event) {
        switch (event.getCode()) {
            case DELETE, BACK_SPACE -> removeSelected();
            case UP, DOWN -> {
                List<Integer> selected = selectedPositions();
                if (!event.isAltDown() || selected.isEmpty()) {
                    return;
                }
                int direction = event.getCode() == KeyCode.UP ? -1 : 1;
                moveSelectionTo(AudioFileOrder.gapOneStepAway(selected, direction, getItems().size()));
            }
            default -> {
                return;
            }
        }
        event.consume();
    }

    /**
     * Accepts rows of this list that are dragged over it, marking where they would land, and files dragged
     * in from outside the application.
     */
    private void handleDragOver(DragEvent event) {
        if (isDragOfOwnRows(event)) {
            event.acceptTransferModes(TransferMode.MOVE);
            dragY = event.getY();
            scrollDirection = dragY < SCROLL_EDGE ? -1 : dragY > getHeight() - SCROLL_EDGE ? 1 : 0;
            if (scrollDirection == 0) {
                edgeScrolling.stop();
            } else {
                edgeScrolling.play();
            }
            showDropGap(gapAt(dragY));
        } else if (event.getDragboard().hasFiles()) {
            event.acceptTransferModes(TransferMode.COPY);
        }
        event.consume();
    }

    /**
     * Moves the dragged rows to where they were dropped, or adds the files that were dropped.
     */
    private void handleDrop(DragEvent event) {
        Dragboard dragboard = event.getDragboard();
        boolean changed = false;
        if (isDragOfOwnRows(event)) {
            changed = moveSelectionTo(gapAt(event.getY()));
        } else if (dragboard.hasFiles()) {
            changed = addFiles(dragboard.getFiles());
        }
        endDrag();
        event.setDropCompleted(changed);
        event.consume();
    }

    /**
     * Returns whether rows of this very list are being dragged. Rows of another list, such as that of a
     * second running application, carry the same mark but say nothing about the rows that are selected here.
     */
    private boolean isDragOfOwnRows(DragEvent event) {
        return event.getDragboard().hasContent(DRAGGED_ROWS)
                && event.getGestureSource() instanceof AudioFileCell row && row.getListView() == this;
    }

    private void endDrag() {
        edgeScrolling.stop();
        showDropGap(NO_GAP);
    }

    /**
     * Scrolls one row towards the edge that dragged rows are held at, and marks the gap that is under the
     * pointer afterwards.
     */
    private void scrollOneRow() {
        List<AudioFileCell> shown = shownRows();
        if (shown.isEmpty()) {
            return;
        }
        int target = shown.get(0).getIndex() + scrollDirection;
        if (target >= 0 && target < getItems().size()) {
            scrollTo(target);
            // The rows have their new places after the next layout
            layout();
            showDropGap(gapAt(dragY));
        }
    }

    /**
     * Returns the rows that are shown at the moment, from the top.
     */
    private List<AudioFileCell> shownRows() {
        return rows().filter(row -> !row.isEmpty() && row.isVisible())
                .sorted(Comparator.comparingInt(AudioFileCell::getIndex))
                .toList();
    }

    /**
     * Returns every row the list has made and still holds, shown or not.
     */
    private Stream<AudioFileCell> rows() {
        return lookupAll(".list-cell").stream()
                .filter(AudioFileCell.class::isInstance)
                .map(AudioFileCell.class::cast);
    }

    /**
     * Returns the gap between rows that is nearest to a height in the list: above a row for its upper half,
     * below it for its lower half, before the first row that is shown for anything above it and after the
     * last row for the empty part of the list.
     *
     * @param y a height in the list, in its own coordinates
     */
    private int gapAt(double y) {
        List<AudioFileCell> shown = shownRows();
        if (shown.isEmpty()) {
            return 0;
        }
        for (AudioFileCell row : shown) {
            Bounds bounds = boundsInList(row);
            if (y < bounds.getMaxY()) {
                return y < bounds.getCenterY() ? row.getIndex() : row.getIndex() + 1;
            }
        }
        return shown.get(shown.size() - 1).getIndex() + 1;
    }

    private Bounds boundsInList(Node row) {
        return sceneToLocal(row.localToScene(row.getBoundsInLocal()));
    }

    /**
     * Marks the gap where dragged rows will land, or removes the mark.
     *
     * @param gap the gap to mark, or {@link #NO_GAP} for none
     */
    private void showDropGap(int gap) {
        int rowCount = getItems().size();
        rows().forEach(row -> {
            boolean filled = !row.isEmpty();
            row.pseudoClassStateChanged(DROP_ABOVE, filled && gap >= 0 && gap < rowCount && row.getIndex() == gap);
            row.pseudoClassStateChanged(DROP_BELOW, filled && gap == rowCount && row.getIndex() == rowCount - 1);
        });
    }
}
