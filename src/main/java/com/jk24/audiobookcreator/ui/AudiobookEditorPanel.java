package com.jk24.audiobookcreator.ui;

import com.jk24.audiobookcreator.model.Audiobook;
import com.jk24.audiobookcreator.model.AudioFile;
import com.jk24.audiobookcreator.model.AudioQuality;
import com.jk24.audiobookcreator.processing.EmbeddedCovers;
import com.jk24.audiobookcreator.settings.UserSettings;
import com.jk24.audiobookcreator.ui.component.ExplanationTooltip;
import com.jk24.audiobookcreator.ui.component.FileDialogs;
import com.jk24.audiobookcreator.ui.component.Icon;
import com.jk24.audiobookcreator.ui.component.IconButton;
import com.jk24.audiobookcreator.ui.component.LabeledField;
import com.jk24.audiobookcreator.ui.component.Layouts;
import com.jk24.audiobookcreator.ui.style.Spacing;
import com.jk24.audiobookcreator.ui.style.StyleClass;
import javafx.beans.binding.Bindings;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * The panel where a new audiobook is put together: the folder to save it
 * in, its audio files, its metadata and cover image, the audio quality to
 * create it in and the estimated size of the result, with the button that
 * starts processing it. Everything that is chosen here is written to the
 * audiobook right away.
 * <p>
 * The first files that are added suggest the title, unless one has been
 * typed. The suggestion leaves out the author and the series, and follows
 * them when they are changed, until the title is typed over.
 * <p>
 * The covers that M4B files among the audio files carry are offered as
 * cover, then the images in the folders the audio files lie in, and last
 * those in the book folder.
 */
final class AudiobookEditorPanel extends VBox {
    private static final Logger logger = LoggerFactory.getLogger(AudiobookEditorPanel.class);

    private static final String FILES_CAPTION = "AUDIO FILES";
    private static final String NO_BOOK_FOLDER_TEXT = "Choose new book folder";
    // The second line of an item is indented by three spaces, which are about as wide as "- "
    private static final String BOOK_FOLDER_TOOLTIP = """
            Book folder used for:
            - Output of created books
            - Initial file explorer location
               for input files and images""";

    private final Audiobook audiobook;
    private final UserSettings settings;
    private final EmbeddedCovers embeddedCovers;

    private final AudioFileListView fileList;
    private final Label filesCaption;
    private final MetadataForm metadataForm;
    private final CoverImagePane coverPane;
    private final EstimatedSizeLabel sizeLabel;
    private final Button bookFolderButton;
    private File bookFolder;

    // How many files the audiobook had at the last change, to notice when it gets its first ones
    private int fileCount;

    // The title that was last suggested and may still stand in the form; null if none was suggested
    private String suggestedTitle;

    // The files and folders that were last searched for cover images, to search again only when they change
    private List<File> coverSources;

    /**
     * Creates the panel for an audiobook.
     *
     * @param audiobook the audiobook to put together; what is chosen in the panel is written to it
     * @param settings supplies the book folder that was used last, and remembers the folder and the audio
     *        quality chosen here as the ones to start the next audiobook with
     * @param embeddedCovers finds the covers that audio files carry inside them
     * @param onProcess what happens when the user asks for the audiobook to be processed
     */
    AudiobookEditorPanel(
            Audiobook audiobook, UserSettings settings, EmbeddedCovers embeddedCovers, Runnable onProcess) {
        super(Spacing.STANDARD);
        this.audiobook = audiobook;
        this.settings = settings;
        this.embeddedCovers = embeddedCovers;
        getStyleClass().add(StyleClass.PANEL);

        fileList = new AudioFileListView(audiobook);
        fileList.setOnChanged(this::audioFilesChanged);
        VBox.setVgrow(fileList, Priority.ALWAYS);
        filesCaption = createCaption(FILES_CAPTION);

        // The heading of the panel is one button: a folder icon with the name of the folder the finished audiobook
        // is saved in. A click anywhere on it changes the folder. The folder starts as the one used last.
        bookFolderButton = new Button();
        bookFolderButton.setGraphic(Icon.FOLDER.createNode());
        bookFolderButton.setGraphicTextGap(Spacing.STANDARD);
        // The style of the icon buttons gives it their narrow padding, so its icon stands like theirs in the frame
        bookFolderButton.getStyleClass().addAll(StyleClass.ICON_BUTTON, StyleClass.TEXT_HEADING);
        bookFolderButton.setTooltip(new ExplanationTooltip(BOOK_FOLDER_TOOLTIP));
        bookFolderButton.setMinWidth(0); // lets a long folder name be shortened instead of pushing the buttons away
        bookFolderButton.setOnAction(event -> chooseBookFolder());
        setBookFolder(settings.getBookFolder());

        Button addButton = new IconButton(Icon.ADD, "Add Files");
        addButton.setOnAction(event -> chooseAudioFiles());

        IconButton removeButton = new IconButton(Icon.REMOVE, "Remove Selected Files");
        removeButton.getStyleClass().add(StyleClass.DANGER);
        removeButton.disableProperty().bind(Bindings.isEmpty(fileList.getSelectionModel().getSelectedItems()));
        removeButton.setOnAction(event -> fileList.removeSelected());

        // There is nothing to process until the audiobook has audio files
        IconButton processButton = new IconButton(Icon.PROCESS, "Start processing new book");
        processButton.getStyleClass().add(StyleClass.START);
        processButton.disableProperty().bind(Bindings.isEmpty(fileList.getItems()));
        processButton.setOnAction(event -> onProcess.run());
        Node processButtonHolder = processButton.inTooltipHolder();
        // A wider gap keeps the button that starts processing apart from the ones that change the file list
        HBox.setMargin(processButtonHolder, new Insets(0, 0, 0, Spacing.STANDARD));

        // The buttons that remove and process can be disabled, and still tell what they do
        HBox header = new HBox(Spacing.STANDARD, bookFolderButton, Layouts.spacer(), addButton,
                removeButton.inTooltipHolder(), processButtonHolder);
        header.setAlignment(Pos.CENTER_LEFT);
        // The heading's text makes its button a little taller than the others; they follow it to one height
        for (Button button : List.of(bookFolderButton, addButton, removeButton, processButton)) {
            button.setMaxHeight(Double.MAX_VALUE);
        }

        metadataForm = new MetadataForm(audiobook);
        metadataForm.setOnAuthorOrSeriesChanged(this::followSuggestedTitle);

        ComboBox<AudioQuality> qualityComboBox = new ComboBox<>();
        qualityComboBox.getItems().addAll(AudioQuality.values());
        qualityComboBox.setValue(audiobook.getAudioQuality());
        qualityComboBox.valueProperty().addListener((observable, oldQuality, newQuality) -> applyQuality(newQuality));
        sizeLabel = new EstimatedSizeLabel();

        // Both fields start from no width and grow alike, so they share the row equally
        LabeledField quality = new LabeledField("Audio Quality", qualityComboBox);
        LabeledField size = new LabeledField("Estimated Size", sizeLabel);
        for (LabeledField field : List.of(quality, size)) {
            field.setPrefWidth(0);
            HBox.setHgrow(field, Priority.ALWAYS);
        }

        VBox fields = new VBox(Spacing.FIELD_ROWS, metadataForm, new HBox(Spacing.STANDARD, quality, size));
        HBox.setHgrow(fields, Priority.ALWAYS);
        coverPane = new CoverImagePane(this::getBookFolder, audiobook::setCoverImage);
        // The cover is a square as high as the fields beside it
        coverPane.sideProperty().bind(fields.heightProperty());
        HBox details = new HBox(Spacing.STANDARD, fields, coverPane);
        // Room for the label that sticks out above the first field
        VBox.setMargin(details, new Insets(Spacing.SMALL, 0, 0, 0));

        getChildren().addAll(header, filesCaption, fileList, createCaption("DETAILS"), details);
        audioFilesChanged();
    }

    /**
     * Creates the small heading of a part of the panel.
     */
    private static Label createCaption(String text) {
        Label caption = new Label(text);
        caption.getStyleClass().add(StyleClass.TEXT_SMALL);
        return caption;
    }

    Audiobook getAudiobook() {
        return audiobook;
    }

    /**
     * Returns the folder the finished audiobook is saved in, or null if none is chosen.
     */
    File getBookFolder() {
        return bookFolder;
    }

    /**
     * Leaves no audio file selected.
     */
    void clearFileSelection() {
        fileList.getSelectionModel().clearSelection();
    }

    /**
     * Adds the files that are in a supported audio format to the audiobook, as dropping them on the list
     * does. The preview of the user interface fills the panel this way.
     */
    void addAudioFiles(List<File> files) {
        fileList.addFiles(files);
    }

    /**
     * Lets the user choose the folder for this audiobook, and remembers it as the one to start the next with. The
     * images in the folder are offered as cover in place of the ones found in the book folder before. The audio
     * files and the images the user added stay.
     */
    private void chooseBookFolder() {
        File chosen = FileDialogs.chooseFolder(getScene().getWindow(), "Choose Book Folder", bookFolder);
        if (chosen != null) {
            setBookFolder(chosen);
            settings.setBookFolder(chosen);
            findCoverImages();
        }
    }

    /**
     * Makes a folder the one this audiobook is saved in and shows its name on the heading button. A folder
     * without a name, such as the top of a drive, is shown by its path. Without a folder the button asks for
     * one, in the muted colour of something that is not yet filled in.
     */
    private void setBookFolder(File folder) {
        bookFolder = folder;
        bookFolderButton.getStyleClass().remove(StyleClass.MUTED);
        if (folder == null) {
            bookFolderButton.setText(NO_BOOK_FOLDER_TEXT);
            bookFolderButton.getStyleClass().add(StyleClass.MUTED);
        } else {
            bookFolderButton.setText(folder.getName().isEmpty() ? folder.getPath() : folder.getName());
        }
    }

    /**
     * Lets the user choose audio files, starting in the book folder, and adds them to the audiobook. The
     * dialog says which book of the series the files are for, if the book has a number.
     */
    private void chooseAudioFiles() {
        String title = audiobook.hasBookNumber()
                ? "Choose Audio Files: Book " + audiobook.getBookNumber()
                : "Choose Audio Files";
        fileList.addFiles(FileDialogs.chooseFiles(getScene().getWindow(), title, "Audio Files",
                AudioFile.SUPPORTED_EXTENSIONS, bookFolder));
    }

    /**
     * Brings the rest of the panel up to date after files have been added, removed or moved.
     */
    private void audioFilesChanged() {
        List<AudioFile> audioFiles = audiobook.getAudioFiles();
        boolean gotItsFirstFiles = fileCount == 0 && !audioFiles.isEmpty();
        fileCount = audioFiles.size();

        // A title the user has typed is not replaced
        if (gotItsFirstFiles && audiobook.getTitle().isBlank()) {
            suggestTitle();
        }

        filesCaption.setText(audioFiles.isEmpty() ? FILES_CAPTION : FILES_CAPTION + " · " + audioFiles.size());
        sizeLabel.estimate(audioFiles, audiobook.getAudioQuality());
        findCoverImages();
    }

    /**
     * Suggests a title from the name of the first audio file, without the author and the series, which
     * often stand in a file name but are not the title of the book.
     */
    private void suggestTitle() {
        AudioFile first = audiobook.getAudioFiles().get(0);
        suggestedTitle = first.suggestBookTitle(audiobook.getAuthor(), audiobook.getSeries());
        audiobook.setTitle(suggestedTitle);
        metadataForm.refresh();
        logger.debug("Suggested the title '{}' from the first file", suggestedTitle);
    }

    /**
     * Suggests the title again after the author or the series has changed, as long as the title is still
     * the one that was suggested. A title the user has typed or changed is left alone.
     */
    private void followSuggestedTitle() {
        if (suggestedTitle != null && suggestedTitle.equals(audiobook.getTitle()) && !audiobook.isEmpty()) {
            suggestTitle();
        }
    }

    /**
     * Offers as cover what is most likely to be the cover of this book first: the covers that the audio
     * files carry inside them, then the images that lie beside the audio files, and last those in the book
     * folder, where many books are saved. The search is only made again when the files that may carry a
     * cover or the folders have changed.
     */
    private void findCoverImages() {
        List<File> filesWithCovers = new ArrayList<>();
        List<File> folders = new ArrayList<>();
        for (AudioFile audioFile : audiobook.getAudioFiles()) {
            File file = audioFile.getFile().getAbsoluteFile();
            if (EmbeddedCovers.mayHoldCover(file)) {
                filesWithCovers.add(file);
            }
            File folder = file.getParentFile();
            if (folder != null && !folders.contains(folder)) {
                folders.add(folder);
            }
        }
        if (bookFolder != null && !folders.contains(bookFolder.getAbsoluteFile())) {
            folders.add(bookFolder.getAbsoluteFile());
        }

        List<File> sources = new ArrayList<>(filesWithCovers);
        sources.addAll(folders);
        if (!sources.equals(coverSources)) {
            coverSources = sources;
            coverPane.findImages(() -> {
                List<File> images = new ArrayList<>(embeddedCovers.coversOf(filesWithCovers));
                images.addAll(CoverOffer.imagesIn(folders));
                return images;
            });
        }
    }

    /**
     * Uses an audio quality for this audiobook, and remembers it as the one to start the next audiobook with.
     */
    private void applyQuality(AudioQuality quality) {
        logger.info("Audio quality changed to '{}'", quality);
        audiobook.setAudioQuality(quality);
        settings.setAudioQuality(quality);
        sizeLabel.estimate(audiobook.getAudioFiles(), quality);
    }
}
