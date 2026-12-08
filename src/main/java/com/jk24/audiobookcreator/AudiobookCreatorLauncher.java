package com.jk24.audiobookcreator;

import com.jk24.audiobookcreator.ui.AudiobookCreatorApp;
import javafx.application.Application;

/**
 * Entry point of the application.
 * <p>
 * It is kept separate from the JavaFX application class so that the
 * application also starts from a plain JAR file, where the main class may
 * not extend {@link Application}.
 */
public final class AudiobookCreatorLauncher {

    private AudiobookCreatorLauncher() {
    }

    public static void main(String[] args) {
        // The window style that lets the application draw in the title bar is a preview feature of JavaFX.
        // JavaFX allows preview features only when the first property is set before it starts, and prints a
        // note about them at every start unless the second one is set as well.
        System.setProperty("javafx.enablePreview", "true");
        System.setProperty("javafx.suppressPreviewWarning", "true");

        Application.launch(AudiobookCreatorApp.class, args);
    }
}
