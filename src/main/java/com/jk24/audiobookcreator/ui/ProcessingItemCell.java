package com.jk24.audiobookcreator.ui;

import com.jk24.audiobookcreator.ui.component.ExplanationTooltip;
import com.jk24.audiobookcreator.ui.component.Icon;
import com.jk24.audiobookcreator.ui.component.IconButton;
import com.jk24.audiobookcreator.ui.component.Layouts;
import com.jk24.audiobookcreator.ui.style.Spacing;
import com.jk24.audiobookcreator.ui.style.StyleClass;
import com.jk24.audiobookcreator.ui.style.UiScale;
import javafx.beans.InvalidationListener;
import javafx.beans.WeakInvalidationListener;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;

import java.util.List;
import java.util.function.Consumer;

/**
 * List cell that shows one processing item as a card: the file name with
 * the progress in percent, the status with the folder the file is saved in,
 * and a thin progress bar. After a failure a button to try again takes the
 * place of the percent and the folder. A small round button on the top right
 * corner of the card removes the item, and stops its processing first if it
 * is still being processed.
 * <p>
 * The cell follows the changes of the item it shows and shows them in the
 * card it already has. A list cell is reused for other items, so it follows
 * one item at a time.
 */
final class ProcessingItemCell extends ListCell<ProcessingItem> {
    private static final double BAR_HEIGHT = UiScale.of(4);
    private static final double STATUS_DOT_RADIUS = UiScale.of(4);
    private static final double FOLDER_ICON_SIZE = UiScale.of(12);
    private static final double REMOVE_BUTTON_SIZE = UiScale.of(20);
    private static final double REMOVE_ICON_SIZE = UiScale.of(12);
    private static final double MAX_FOLDER_SHARE = 0.5;

    // The roles that show a status; processing has none and gets the colour of work in progress
    private static final List<String> STATUS_ROLES = List.of(StyleClass.SUCCESS, StyleClass.DANGER, StyleClass.MUTED);

    private final StackPane content;
    private final Button removeButton;
    private final Label fileNameLabel;
    private final Label percentLabel;
    private final StackPane retryHolder;
    private final Circle statusDot;
    private final Label statusLabel;
    private final Label folderLabel;
    private final ProgressBar progressBar;
    private final Tooltip explanationTooltip = new ExplanationTooltip(null);
    private final Tooltip folderTooltip = new Tooltip();

    // Shows the item again whenever it changes. The item holds it weakly, so that a cell the list no longer
    // uses can be let go of while the item lives on.
    private final InvalidationListener showChanges = observable -> render(getItem());
    private final WeakInvalidationListener weakShowChanges = new WeakInvalidationListener(showChanges);
    private ProcessingItem followedItem;

    /**
     * Creates a cell that shows no item yet.
     *
     * @param onRetry called with the cell's item when its retry button is clicked
     * @param onRemove called with the cell's item when its remove button is clicked
     */
    ProcessingItemCell(Consumer<ProcessingItem> onRetry, Consumer<ProcessingItem> onRemove) {
        fileNameLabel = new Label();
        fileNameLabel.getStyleClass().add(StyleClass.TEXT_STRONG);
        fileNameLabel.setMinWidth(0); // lets a long file name be shortened instead of pushing the rest away
        fileNameLabel.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(fileNameLabel, Priority.ALWAYS);

        percentLabel = new Label();
        percentLabel.getStyleClass().add(StyleClass.TEXT_STRONG);
        percentLabel.setMinWidth(Region.USE_PREF_SIZE);

        HBox header = new HBox(Spacing.STANDARD, fileNameLabel, percentLabel);
        header.setAlignment(Pos.CENTER_LEFT);

        statusDot = new Circle(STATUS_DOT_RADIUS);
        statusDot.getStyleClass().add(StyleClass.STATUS_DOT);
        statusLabel = new Label();
        statusLabel.getStyleClass().addAll(StyleClass.TEXT_SMALL, StyleClass.MUTED);
        // The status is always shown in full and takes the room that is left; the folder the audiobook is saved
        // in stands at the right
        statusLabel.setMinWidth(Region.USE_PREF_SIZE);
        statusLabel.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(statusLabel, Priority.ALWAYS);
        Node folderIcon = Icon.FOLDER.createNode(FOLDER_ICON_SIZE);
        folderIcon.getStyleClass().add(StyleClass.MUTED);
        folderLabel = new Label();
        folderLabel.getStyleClass().addAll(StyleClass.TEXT_SMALL, StyleClass.MUTED);
        folderLabel.setGraphic(folderIcon);
        folderLabel.setTooltip(folderTooltip);
        folderLabel.setContentDisplay(ContentDisplay.RIGHT); // the icon closes the row, after the folder's name
        folderLabel.setMinWidth(0); // a long folder name is shortened to what the status leaves for it
        HBox statusRow = new HBox(Spacing.SMALL, statusDot, statusLabel, folderLabel);
        // A wider gap after the status keeps it apart from the folder's name when the two fill the row
        HBox.setMargin(statusLabel, new Insets(0, Spacing.STANDARD, 0, 0));
        statusRow.setAlignment(Pos.CENTER_LEFT);

        progressBar = new ProgressBar(0);
        Layouts.setFixedHeight(progressBar, BAR_HEIGHT);
        progressBar.setMaxWidth(Double.MAX_VALUE);
        VBox.setMargin(progressBar, new Insets(Spacing.SMALL, 0, 0, 0));

        VBox lines = new VBox(Spacing.SMALL, header, statusRow);
        HBox.setHgrow(lines, Priority.ALWAYS);

        // After a failure the button stands at the right of both lines, a button like the others in the window.
        // It is a little higher than the two lines and reaches over and under them, so that a card with the
        // button is as high as the others: its holder asks for no height of its own and is stretched to the
        // height of the lines, whatever the size of the text, with the button in its middle.
        Button retryButton = new IconButton(Icon.RETRY, "Retry");
        // Square, like the icon buttons above the list of audio files, which their row makes about as high as wide
        Layouts.setFixedHeight(retryButton, IconButton.WIDTH);
        retryButton.setOnAction(event -> {
            if (getItem() != null) {
                onRetry.accept(getItem());
            }
        });
        retryHolder = new StackPane(retryButton);
        retryHolder.setMinHeight(0);
        retryHolder.setPrefHeight(0);
        HBox text = new HBox(Spacing.STANDARD, lines, retryHolder);
        text.setAlignment(Pos.CENTER_LEFT);

        VBox card = new VBox(Spacing.SMALL, text, progressBar);
        card.getStyleClass().add(StyleClass.CARD);
        // However much room there is, the folder's name never takes more than half of the card
        folderLabel.maxWidthProperty().bind(card.widthProperty().multiply(MAX_FOLDER_SHARE));

        removeButton = new Button();
        removeButton.setGraphic(Icon.CLOSE.createNode(REMOVE_ICON_SIZE));
        removeButton.getStyleClass().add(StyleClass.CORNER_BUTTON);
        removeButton.setTooltip(new Tooltip());
        removeButton.accessibleTextProperty().bind(removeButton.getTooltip().textProperty());
        Layouts.setFixedSize(removeButton, REMOVE_BUTTON_SIZE, REMOVE_BUTTON_SIZE);
        removeButton.setOnAction(event -> {
            if (getItem() != null) {
                onRemove.accept(getItem());
            }
        });

        // The button's middle lies on the top right corner of the card. The card leaves room for the half of the
        // button that sticks out, since a list does not draw what lies outside its rows; that room above each
        // card is also the gap between the cards.
        double half = REMOVE_BUTTON_SIZE / 2;
        content = new StackPane(card, removeButton);
        content.setPadding(new Insets(half, half, 0, 0));
        StackPane.setAlignment(removeButton, Pos.TOP_RIGHT);
        removeButton.setTranslateX(half);
        removeButton.setTranslateY(-half);

        // Without a preferred width of its own the cell is as wide as the list, so the list never scrolls sideways
        setPrefWidth(0);
    }

    @Override
    protected void updateItem(ProcessingItem item, boolean empty) {
        super.updateItem(item, empty);
        follow(empty ? null : item);

        if (empty || item == null) {
            setText(null);
            setGraphic(null);
            return;
        }
        render(item);
        setGraphic(content);
    }

    /**
     * Listens to the changes of an item, in place of the item that was followed before.
     *
     * @param item the item to follow, or null for none
     */
    private void follow(ProcessingItem item) {
        if (followedItem == item) {
            return;
        }
        if (followedItem != null) {
            followedItem.changesProperty().removeListener(weakShowChanges);
        }
        followedItem = item;
        if (item != null) {
            item.changesProperty().addListener(weakShowChanges);
        }
    }

    /**
     * Shows the item's current values in the card. The card's nodes stay the same, so a button under the pointer
     * stays lit while the progress moves.
     */
    private void render(ProcessingItem item) {
        if (item == null) {
            return;
        }
        ProcessingItem.Status status = item.getStatus();
        boolean failed = status == ProcessingItem.Status.FAILED;
        boolean started = status == ProcessingItem.Status.PROCESSING || status == ProcessingItem.Status.COMPLETED;

        fileNameLabel.setText(item.getFileName());
        percentLabel.setText(Math.round(item.getProgress() * 100) + "%");
        setShown(percentLabel, started);
        setShown(retryHolder, failed);
        setShown(folderLabel, !failed);

        statusLabel.setText(item.getStatusText());
        removeButton.getTooltip().setText(isStillProcessing(status) ? "Cancel and Remove" : "Remove from List");
        // What there is to tell about a failure or a warning is too long for the card, so it is shown when
        // hovering over the status
        explanationTooltip.setText(item.getExplanation());
        statusLabel.setTooltip(item.getExplanation() == null ? null : explanationTooltip);
        folderLabel.setText(item.getFolderName());
        folderTooltip.setText(item.getOutputFile().getAbsoluteFile().getParent());
        progressBar.setProgress(item.getProgress());

        String role = switch (status) {
            case COMPLETED -> StyleClass.SUCCESS;
            case FAILED -> StyleClass.DANGER;
            case PENDING -> StyleClass.MUTED;
            case PROCESSING -> null;
        };
        statusDot.getStyleClass().removeAll(STATUS_ROLES);
        progressBar.getStyleClass().removeAll(STATUS_ROLES);
        if (role != null) {
            statusDot.getStyleClass().add(role);
            progressBar.getStyleClass().add(role);
        }
    }

    /**
     * Returns whether the item is waiting to be processed or being processed, so that removing it stops the
     * work.
     */
    private static boolean isStillProcessing(ProcessingItem.Status status) {
        return status == ProcessingItem.Status.PENDING || status == ProcessingItem.Status.PROCESSING;
    }

    /**
     * Shows or hides a part of the card. A hidden part takes up no room.
     */
    private static void setShown(Region part, boolean shown) {
        part.setVisible(shown);
        part.setManaged(shown);
    }
}
