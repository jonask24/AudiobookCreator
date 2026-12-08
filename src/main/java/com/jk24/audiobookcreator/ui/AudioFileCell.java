package com.jk24.audiobookcreator.ui;

import com.jk24.audiobookcreator.model.AudioFile;
import com.jk24.audiobookcreator.ui.component.Icon;
import com.jk24.audiobookcreator.ui.style.Spacing;
import com.jk24.audiobookcreator.ui.style.StyleClass;
import com.jk24.audiobookcreator.ui.style.UiScale;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.SnapshotParameters;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.Dragboard;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;

/**
 * List cell that shows one audio file as a slim row: a grip to drag it by,
 * its number in the playback order, the file name and the file size.
 * <p>
 * Dragging a row starts moving all the selected rows; the list the cell is
 * in decides where they land. A press on one of several selected rows keeps
 * them all selected until the button is released, which is how a list cell
 * behaves by itself, so the selected rows can be dragged together.
 */
final class AudioFileCell extends ListCell<AudioFile> {
    private static final double GRIP_SIZE = UiScale.of(16);
    private static final double NUMBER_WIDTH = UiScale.of(20); // room for three digits

    private final HBox row;
    private final Label numberLabel;
    private final Label nameLabel;
    private final Label sizeLabel;

    AudioFileCell() {
        Node grip = Icon.DRAG.createNode(GRIP_SIZE);
        grip.getStyleClass().add(StyleClass.MUTED);

        numberLabel = new Label();
        numberLabel.getStyleClass().add(StyleClass.TEXT_SMALL);
        // The numbers are a column of their own: every row gives them the same width, so the file names line up.
        // The column stands close to the grip and further from the file name.
        numberLabel.setMinWidth(NUMBER_WIDTH);
        HBox.setMargin(numberLabel, new Insets(0, Spacing.SMALL, 0, Spacing.TIGHT));

        nameLabel = new Label();
        nameLabel.setMinWidth(0); // lets a long file name be shortened instead of pushing the rest away
        nameLabel.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(nameLabel, Priority.ALWAYS);

        sizeLabel = new Label();
        sizeLabel.getStyleClass().add(StyleClass.TEXT_SMALL);
        sizeLabel.setMinWidth(Region.USE_PREF_SIZE);

        row = new HBox(Spacing.SMALL, grip, numberLabel, nameLabel, sizeLabel);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add(StyleClass.ROW);

        // Without a preferred width of its own the cell is as wide as the list, so the list never scrolls sideways
        setPrefWidth(0);

        setOnDragDetected(this::startDrag);
    }

    @Override
    protected void updateItem(AudioFile audioFile, boolean empty) {
        super.updateItem(audioFile, empty);

        if (empty || audioFile == null) {
            setText(null);
            setGraphic(null);
            return;
        }

        numberLabel.setText(String.valueOf(getIndex() + 1));
        nameLabel.setText(audioFile.getName());
        sizeLabel.setText(FileSizeFormatter.format(audioFile.getSize()));
        setGraphic(row);
    }

    /**
     * Starts dragging the selected rows with the primary button. A row that is not selected becomes the
     * selection first. The drag shows a picture of this row and carries the mark of dragged rows.
     */
    private void startDrag(MouseEvent event) {
        if (isEmpty() || event.getButton() != MouseButton.PRIMARY) {
            return;
        }
        if (!isSelected()) {
            getListView().getSelectionModel().clearAndSelect(getIndex());
        }

        Dragboard dragboard = startDragAndDrop(TransferMode.MOVE);
        ClipboardContent content = new ClipboardContent();
        content.put(AudioFileListView.DRAGGED_ROWS, getItem().getName());
        dragboard.setContent(content);

        SnapshotParameters parameters = new SnapshotParameters();
        // No fill: the picture is the rounded row alone. Transparency is not a colour of a theme.
        parameters.setFill(Color.TRANSPARENT);
        dragboard.setDragView(row.snapshot(parameters, null));
        event.consume();
    }
}
