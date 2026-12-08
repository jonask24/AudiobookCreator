package com.jk24.audiobookcreator.ui;

import com.jk24.audiobookcreator.processing.AudiobookProcessor;
import com.jk24.audiobookcreator.processing.EmbeddedCovers;
import com.jk24.audiobookcreator.settings.UserSettings;
import com.jk24.audiobookcreator.ui.style.UiScale;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

/**
 * The JavaFX application. It opens the window with the main view, and ends
 * the processing of audiobooks and removes its temporary files when the
 * application closes.
 */
public final class AudiobookCreatorApp extends Application {
    static final String APPLICATION_NAME = "Audiobook Creator";

    /** The page of the project, where its source code and releases are. */
    static final String PROJECT_PAGE = "https://github.com/jonask24/AudiobookCreator";

    // The size of the content of the window when it opens
    private static final double START_WIDTH = UiScale.of(960);
    private static final double START_HEIGHT = UiScale.of(720);

    private AudiobookProcessor processor;
    private EmbeddedCovers embeddedCovers;

    @Override
    @SuppressWarnings("deprecation") // JavaFX marks its preview features as deprecated; the window style is one
    public void start(Stage primaryStage) {
        UserSettings settings = new UserSettings();
        processor = new AudiobookProcessor();
        processor.setThreadCount(settings.getThreadCount(AudiobookProcessor.getMaxThreadCount()));

        embeddedCovers = new EmbeddedCovers();

        MainView mainView = new MainView(settings, processor, embeddedCovers, primaryStage, getHostServices());

        // The main view fills the whole window, title bar included, and draws the title bar itself.
        // On a system that cannot do this the window gets its normal title bar above the view.
        // The style is a preview feature of JavaFX, which the launcher switches on.
        primaryStage.initStyle(StageStyle.EXTENDED);
        primaryStage.setTitle(APPLICATION_NAME);
        primaryStage.getIcons().add(ApplicationIcon.load());
        primaryStage.setScene(new Scene(mainView, START_WIDTH, START_HEIGHT));
        primaryStage.show();

        // The window can be made no smaller than its content needs. The frame the system may draw around the
        // content is added.
        double frameWidth = primaryStage.getWidth() - primaryStage.getScene().getWidth();
        double frameHeight = primaryStage.getHeight() - primaryStage.getScene().getHeight();
        primaryStage.setMinWidth(mainView.minWidth(-1) + frameWidth);
        primaryStage.setMinHeight(mainView.minHeight(-1) + frameHeight);
    }

    /**
     * Cancels the audiobooks that are still being processed when the application closes, so that no
     * encoding goes on unseen and no temporary file is left behind. The covers taken out of audio files are
     * removed last, since an audiobook that is processed may be using one.
     */
    @Override
    public void stop() {
        if (processor != null) {
            processor.close();
        }
        if (embeddedCovers != null) {
            embeddedCovers.close();
        }
    }
}
