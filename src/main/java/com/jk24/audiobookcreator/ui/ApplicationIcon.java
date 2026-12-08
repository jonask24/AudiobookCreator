package com.jk24.audiobookcreator.ui;

import javafx.scene.image.Image;

import java.net.URL;

/**
 * The icon of the application, as it is shown in the title bar and given to
 * the system for the taskbar and the window list.
 */
final class ApplicationIcon {
    private static final String RESOURCE = "/icons/audiobook-creator.png";

    private ApplicationIcon() {
    }

    /**
     * Returns the icon in its full size.
     */
    static Image load() {
        return new Image(location());
    }

    /**
     * Returns the icon scaled smoothly to the given height in pixels, which
     * looks better than letting an image view shrink the full size.
     */
    static Image load(double height) {
        return new Image(location(), 0, height, true, true);
    }

    private static String location() {
        URL url = ApplicationIcon.class.getResource(RESOURCE);
        if (url == null) {
            throw new IllegalStateException("The application icon " + RESOURCE + " is missing");
        }
        return url.toExternalForm();
    }
}
