package com.jk24.audiobookcreator.ui;

import com.jk24.audiobookcreator.processing.AudiobookProcessor;
import com.jk24.audiobookcreator.settings.UserSettings;
import com.jk24.audiobookcreator.ui.component.Icon;
import com.jk24.audiobookcreator.ui.component.IconButton;
import com.jk24.audiobookcreator.ui.component.LabeledField;
import com.jk24.audiobookcreator.ui.style.Spacing;
import com.jk24.audiobookcreator.ui.style.StyleClass;
import com.jk24.audiobookcreator.ui.style.Theme;
import com.jk24.audiobookcreator.ui.style.UiScale;
import javafx.application.ConditionalFeature;
import javafx.application.HostServices;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.HeaderBar;
import javafx.scene.layout.HeaderDragType;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.util.function.Consumer;

/**
 * The title bar of the application window, which the application draws
 * itself: the icon and the name of the application, the settings that hold
 * for the whole application, a button that opens the page of the project,
 * and the buttons of the window.
 * <p>
 * The settings are the theme and the number of files that are encoded at the
 * same time. A change is saved and takes effect at once.
 */
@SuppressWarnings("deprecation") // JavaFX marks its preview features as deprecated; the header bar is one
final class TitleBar extends HeaderBar {

    // The height of the icon and the name: that of a labeled field with the label that sticks out above its
    // frame. The icon is loaded at twice this height, to stay sharp on dense screens.
    private static final double ITEM_HEIGHT = LabeledField.HEIGHT + LabeledField.LABEL_OVERHANG;

    // Wide enough for the labels in the frames
    private static final double SETTING_WIDTH = UiScale.of(110);

    /**
     * Creates the title bar of a window.
     *
     * @param stage the window the title bar belongs to; its buttons act on it
     * @param hostServices opens the page of the project in the user's web browser
     * @param onThemeChosen receives the theme whenever the user chooses another one
     */
    TitleBar(UserSettings settings, AudiobookProcessor processor, Stage stage, HostServices hostServices,
             Consumer<Theme> onThemeChosen) {

        ComboBox<Theme> themeComboBox = new ComboBox<>();
        themeComboBox.getItems().addAll(Theme.values());
        themeComboBox.setValue(Theme.fromId(settings.getThemeId()));
        themeComboBox.valueProperty().addListener((observable, oldTheme, newTheme) -> {
            settings.setThemeId(newTheme.getId());
            onThemeChosen.accept(newTheme);
        });

        Spinner<Integer> threadCountSpinner =
                new Spinner<>(1, AudiobookProcessor.getMaxThreadCount(), processor.getThreadCount());
        threadCountSpinner.valueProperty().addListener((observable, oldCount, newCount) -> {
            settings.setThreadCount(newCount);
            processor.setThreadCount(newCount);
        });

        // Everything in the title bar has the same height: the icon, the name, and the settings counted from the
        // top of the labels that stick out above their frames
        ImageView applicationIcon = new ImageView(ApplicationIcon.load(2 * ITEM_HEIGHT));
        applicationIcon.setPreserveRatio(true);
        applicationIcon.setFitHeight(ITEM_HEIGHT);

        // The name of the application, one word above the other
        VBox applicationName = new VBox();
        for (String word : AudiobookCreatorApp.APPLICATION_NAME.split(" ")) {
            Label wordLabel = new Label(word);
            wordLabel.getStyleClass().add(StyleClass.TEXT_TITLE);
            applicationName.getChildren().add(wordLabel);
        }
        applicationName.setAlignment(Pos.CENTER_LEFT);
        applicationName.setMinHeight(ITEM_HEIGHT);

        LabeledField themeField = new LabeledField("Theme", themeComboBox);
        themeField.setPrefWidth(SETTING_WIDTH);
        LabeledField threadCountField = new LabeledField("CPU Threads", threadCountSpinner);
        threadCountField.setPrefWidth(SETTING_WIDTH);

        Button projectPageButton = new IconButton(Icon.GITHUB, "Open Audiobook Creator on GitHub");
        projectPageButton.setOnAction(event -> hostServices.showDocument(AudiobookCreatorApp.PROJECT_PAGE));

        HBox settingsRow = new HBox(Spacing.STANDARD, themeField, threadCountField, projectPageButton);
        settingsRow.setMaxHeight(Region.USE_PREF_SIZE); // keeps the frames at their own height beside the taller icon
        HBox.setMargin(settingsRow, new Insets(0, 0, 0, Spacing.STANDARD));

        // The parts stand on a common bottom line. The frames of the settings are lower than the icon by as much
        // as their labels stick out, so the labels reach the top of the icon and nothing is taller than it.
        HBox content = new HBox(Spacing.STANDARD, applicationIcon, applicationName, settingsRow);
        content.setAlignment(Pos.BOTTOM_LEFT);

        // The empty part of the title bar moves the window when dragged, and a right-click on it opens the window
        // menu of the system. The icon, the name and the gaps around them belong to that part too, since they are
        // marked as draggable; the settings are not, so they work as usual.
        setLeading(content);
        HeaderBar.setDragType(content, HeaderDragType.DRAGGABLE);
        HeaderBar.setDragType(applicationIcon, HeaderDragType.DRAGGABLE);
        HeaderBar.setDragType(applicationName, HeaderDragType.DRAGGABLE_SUBTREE);
        HeaderBar.setMargin(content, new Insets(Spacing.SMALL, Spacing.STANDARD, Spacing.SMALL, Spacing.STANDARD));
        if (Platform.isSupported(ConditionalFeature.EXTENDED_WINDOW)) {
            // The application draws the window buttons itself, so the ones of the system are hidden
            HeaderBar.setPrefButtonHeight(stage, 0);
            setTrailing(new WindowButtons(stage));
        }
    }
}
