package com.jk24.audiobookcreator.ui;

import com.jk24.audiobookcreator.ui.component.Dialogs;
import com.jk24.audiobookcreator.ui.component.FileDialogs;
import com.jk24.audiobookcreator.ui.component.Icon;
import com.jk24.audiobookcreator.ui.component.Layouts;
import com.jk24.audiobookcreator.ui.style.Spacing;
import com.jk24.audiobookcreator.ui.style.StyleClass;
import com.jk24.audiobookcreator.ui.style.UiScale;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Border;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.Rectangle;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Shows the cover image of the audiobook that is being put together, in a
 * square frame that is itself the button for adding images.
 * <p>
 * The images that a search finds for the audiobook are offered as cover,
 * and the user can add images from any folder, several at a time. The image that is shown
 * is the cover. Buttons on the image step through the images on offer, and a
 * note tells which of them is shown.
 * <p>
 * An image that is not square is shown as the square in its middle, which is
 * also the part of it that becomes the cover of the audiobook.
 * <p>
 * Folders are searched and images are read on a background thread, so the
 * cover appears a moment after it was asked for.
 */
final class CoverImagePane extends StackPane {
    private static final Logger logger = LoggerFactory.getLogger(CoverImagePane.class);

    private static final String NO_COVER_TEXT = "Add cover";
    private static final String ADD_IMAGES_TEXT = "Add Cover Images";
    private static final double PLACEHOLDER_ICON_SIZE = UiScale.of(32);
    private static final double OVERLAY_BUTTON_SIZE = UiScale.of(28);
    private static final double OVERLAY_ICON_SIZE = UiScale.of(18);

    // Large enough to tell whether a file is an image that can be shown, small enough to be made quickly
    private static final int TRIAL_SIZE = 16;

    private final DoubleProperty side = new SimpleDoubleProperty();
    private final Supplier<File> bookFolder;
    private final Consumer<File> onChosen;
    private final CoverOffer offer = new CoverOffer();

    private final ImageView imageView;
    private final Button frameButton;
    private final Node placeholderIcon;
    private final Button previousButton;
    private final Button nextButton;
    private final Button addButton;
    private final Label positionLabel;

    // Counts the searches, so that an earlier search that ends late changes nothing
    private int searchCount;
    // The image that is being read to be shown next; an image that was asked for before it is dropped
    private Image imageBeingRead;

    /**
     * Creates the pane with no image on offer.
     *
     * @param bookFolder gives the book folder, or null if none is chosen; the user's choice of images starts there
     * @param onChosen receives the image that is the cover whenever another one is chosen, or null when
     *        there is none any more
     */
    CoverImagePane(Supplier<File> bookFolder, Consumer<File> onChosen) {
        this.bookFolder = bookFolder;
        this.onChosen = onChosen;
        getStyleClass().add(StyleClass.WELL);

        placeholderIcon = Icon.ADD_IMAGE.createNode(PLACEHOLDER_ICON_SIZE);
        placeholderIcon.getStyleClass().add(StyleClass.MUTED);

        // The whole frame is a button. Without a cover it says what it does; with a cover the image lies on
        // it, and a press on the image reaches the button through it.
        frameButton = new Button();
        frameButton.getStyleClass().addAll(StyleClass.PLAIN, StyleClass.MUTED, StyleClass.TEXT_SMALL);
        frameButton.setContentDisplay(ContentDisplay.TOP);
        frameButton.setGraphicTextGap(Spacing.SMALL);
        frameButton.setTooltip(new Tooltip(ADD_IMAGES_TEXT));
        frameButton.setAccessibleText(ADD_IMAGES_TEXT);
        frameButton.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        frameButton.setOnAction(event -> chooseImages());

        imageView = new ImageView();
        imageView.setPreserveRatio(true);
        imageView.setMouseTransparent(true);

        previousButton = createOverlayButton(Icon.PREVIOUS_IMAGE, "Previous Image", Pos.CENTER_LEFT);
        previousButton.setOnAction(event -> {
            offer.choosePrevious();
            showChosen();
        });
        nextButton = createOverlayButton(Icon.NEXT_IMAGE, "Next Image", Pos.CENTER_RIGHT);
        nextButton.setOnAction(event -> {
            offer.chooseNext();
            showChosen();
        });
        addButton = createOverlayButton(Icon.ADD_IMAGE, ADD_IMAGES_TEXT, Pos.TOP_RIGHT);
        addButton.setOnAction(event -> chooseImages());

        positionLabel = new Label();
        positionLabel.getStyleClass().addAll(StyleClass.OVERLAY, StyleClass.TEXT_SMALL);
        positionLabel.setMouseTransparent(true);
        place(positionLabel, Pos.BOTTOM_CENTER);

        getChildren().addAll(frameButton, imageView, previousButton, nextButton, addButton, positionLabel);
        side.addListener(observable -> fitToSide());
        insetsProperty().addListener(observable -> fitToSide());
        borderProperty().addListener(observable -> fitToSide());
        // Until it is given its side, the pane takes no room, whatever image it already shows
        fitToSide();
        showChosen();
    }

    /**
     * Creates a round button that lies on the image, at the given place in the frame.
     */
    private static Button createOverlayButton(Icon icon, String description, Pos position) {
        Button button = new Button();
        button.setGraphic(icon.createNode(OVERLAY_ICON_SIZE));
        button.setTooltip(new Tooltip(description));
        button.setAccessibleText(description);
        button.getStyleClass().add(StyleClass.OVERLAY);
        Layouts.setFixedSize(button, OVERLAY_BUTTON_SIZE, OVERLAY_BUTTON_SIZE);
        place(button, position);
        return button;
    }

    /**
     * Places something that lies on the image at a side or a corner of the frame, a little in from the edge.
     */
    private static void place(Node node, Pos position) {
        StackPane.setAlignment(node, position);
        StackPane.setMargin(node, new Insets(Spacing.STANDARD));
    }

    /**
     * The side of the square frame, in pixels. Whoever places the pane decides it, and stretches the pane to
     * that height: the pane itself asks for no height.
     */
    DoubleProperty sideProperty() {
        return side;
    }

    /**
     * Gives the frame its side and fits the image into it.
     */
    private void fitToSide() {
        double frameSide = side.get();
        Layouts.setFixedWidth(this, frameSide);
        // The pane asks for no height of its own and is stretched to the height of its row, up to the side. The
        // side is often taken from the row's height, and a pane that asked for it could then keep the row as
        // high as it once was, for instance as high as a large image shown before the side was known.
        setMinHeight(0);
        setPrefHeight(0);
        setMaxHeight(frameSide);

        // The image fills the inside of the frame, with its corners cut to the rounded corners of the frame.
        // The stylesheet decides how wide the frame is drawn and how round its corners are. An image view
        // without a size would show the image in its own size, so it is hidden until there is room.
        double frameWidth = getInsets().getTop();
        double inside = Math.max(0, frameSide - 2 * frameWidth);
        imageView.setVisible(inside > 0);
        imageView.setFitWidth(inside);
        imageView.setFitHeight(inside);
        double cornerRadius = Math.max(0, cornerRadiusOfFrame() - frameWidth);
        Rectangle roundedCorners = new Rectangle(inside, inside);
        roundedCorners.setArcWidth(2 * cornerRadius);
        roundedCorners.setArcHeight(2 * cornerRadius);
        imageView.setClip(roundedCorners);
    }

    /**
     * Returns how round the stylesheet makes the corners of the frame; 0 until the stylesheet is applied.
     */
    private double cornerRadiusOfFrame() {
        Border border = getBorder();
        return border == null || border.getStrokes().isEmpty()
                ? 0
                : border.getStrokes().get(0).getRadii().getTopLeftHorizontalRadius();
    }

    /**
     * Offers the images that a search finds as cover, in the order it gives them and in place of the ones
     * found before. Images the user added stay on offer.
     *
     * @param search looks for the images; it is run in the background, so it may read files
     */
    void findImages(Supplier<List<File>> search) {
        int searchNumber = ++searchCount;
        Background.run(search, (found, failure) -> {
            if (searchNumber != searchCount) {
                return;
            }
            if (failure != null) {
                logger.warn("Could not look for cover images", failure);
            }
            offer.setFound(found == null ? List.of() : found);
            logger.debug("Found {} cover image(s)", found == null ? 0 : found.size());
            showChosen();
        });
    }

    /**
     * Lets the user pick one or more cover images, and offers them.
     */
    private void chooseImages() {
        List<File> chosen = FileDialogs.chooseFiles(getScene().getWindow(), "Choose Cover Images", "Image Files",
                CoverOffer.IMAGE_EXTENSIONS, bookFolder.get());
        if (!chosen.isEmpty()) {
            addImages(chosen);
        }
    }

    /**
     * Adds images the user picked to the ones on offer and shows the first of them. A file that cannot be
     * shown as an image is left out, and the user is told which. The files are tried in the background.
     */
    void addImages(List<File> imageFiles) {
        Background.run(() -> imageFiles.stream().filter(file -> !canBeShown(file)).toList(), (unreadable, failure) -> {
            if (failure != null) {
                logger.warn("Could not try the picked images", failure);
                return;
            }
            offer.add(imageFiles.stream().filter(file -> !unreadable.contains(file)).toList());
            showChosen();
            if (!unreadable.isEmpty()) {
                Dialogs.showError(getScene().getWindow(), "Image Error",
                        "Could not load " + (unreadable.size() == 1 ? "this image" : "these images") + ": "
                                + String.join(", ", unreadable.stream().map(File::getName).toList()));
            }
        });
    }

    /**
     * Reads a small version of an image file, to find out whether it can be shown.
     */
    private static boolean canBeShown(File imageFile) {
        Image trial = new Image(imageFile.toURI().toString(), TRIAL_SIZE, TRIAL_SIZE, true, false);
        if (trial.isError()) {
            logger.warn("Could not load the image {}: {}", imageFile.getName(), trial.getException().getMessage());
        }
        return !trial.isError();
    }

    /**
     * Tells which image is chosen and shows it with the buttons that have somewhere to go, or the
     * invitation to add a cover if no image is offered. The image is read in the background and replaces
     * the one that is shown when it has been read.
     */
    private void showChosen() {
        File chosen = offer.getChosen();
        onChosen.accept(chosen);
        boolean hasCover = chosen != null;
        frameButton.setText(hasCover ? null : NO_COVER_TEXT);
        frameButton.setGraphic(hasCover ? null : placeholderIcon);
        previousButton.setVisible(hasCover && offer.hasPrevious());
        nextButton.setVisible(hasCover && offer.hasNext());
        addButton.setVisible(hasCover);
        // Which image is shown only says something when there are several
        positionLabel.setText(offer.getChosenNumber() + " / " + offer.size());
        positionLabel.setVisible(offer.size() > 1);

        if (!hasCover) {
            imageBeingRead = null;
            imageView.setImage(null);
            imageView.setViewport(null);
            return;
        }
        Image image = new Image(chosen.toURI().toString(), true);
        imageBeingRead = image;
        image.progressProperty().addListener(observable -> showWhenRead(image, chosen));
        image.errorProperty().addListener(observable -> showWhenRead(image, chosen));
    }

    /**
     * Shows an image once it has been read, as the square in its middle. An image that could not be read is
     * taken off the offer, and the one that is chosen in its place is shown instead.
     */
    private void showWhenRead(Image image, File file) {
        if (image != imageBeingRead || (image.getProgress() < 1 && !image.isError())) {
            return;
        }
        imageBeingRead = null;
        if (image.isError()) {
            logger.warn("Could not show the image {}: {}", file.getName(), image.getException().getMessage());
            offer.remove(file);
            showChosen();
            return;
        }
        imageView.setImage(image);
        imageView.setViewport(middleSquareOf(image));
    }

    /**
     * Returns the largest square in the middle of an image, the part of it that fills the frame.
     */
    private static Rectangle2D middleSquareOf(Image image) {
        double squareSide = Math.min(image.getWidth(), image.getHeight());
        return new Rectangle2D(
                (image.getWidth() - squareSide) / 2, (image.getHeight() - squareSide) / 2, squareSide, squareSide);
    }
}
