package com.jk24.audiobookcreator.ui.style;

import javafx.scene.Scene;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The themes the user can choose between. A theme is a stylesheet in
 * {@code styles/themes/} that defines the colours; the shared stylesheet
 * {@code styles/application.css} decides where each colour is used.
 * <p>
 * The shared stylesheet is written in the pixels of the design. It is given
 * to JavaFX scaled to the size the interface is drawn in, see {@link UiScale}.
 * <p>
 * To add a theme, add its stylesheet and a constant here. It then appears in
 * the application's list of themes.
 */
public enum Theme {
    LIGHT("light", "Light"),
    DARK("dark", "Dark");

    /** The theme of a user who has not chosen one. */
    public static final Theme DEFAULT = LIGHT;

    static final String APPLICATION_STYLESHEET = "/styles/application.css";

    // A file named in the stylesheet, such as a typeface, by a location relative to the stylesheet
    private static final Pattern FILE_LOCATION = Pattern.compile("url\\(\"([^\":]+)\"\\)");

    // The shared stylesheet as JavaFX is given it; made when it is first needed
    private static String scaledApplicationStylesheet;

    private final String id;
    private final String displayName;

    Theme(String id, String displayName) {
        this.id = id;
        this.displayName = displayName;
    }

    /**
     * Returns the name the theme is saved under in the settings, which is also the name of its stylesheet.
     */
    public String getId() {
        return id;
    }

    /**
     * Returns the theme with the given identifier, or the default theme if there is none.
     */
    public static Theme fromId(String id) {
        for (Theme theme : values()) {
            if (theme.id.equals(id)) {
                return theme;
            }
        }
        return DEFAULT;
    }

    /**
     * Gives a scene the look of this theme, in place of the theme it had.
     */
    public void applyTo(Scene scene) {
        scene.getStylesheets().setAll(getStylesheets());
    }

    /**
     * Returns the locations of the stylesheets that give the look of this theme: its colours, then where they
     * are used.
     */
    List<String> getStylesheets() {
        return List.of(location(getPaletteStylesheet()), scaledApplicationStylesheet());
    }

    /**
     * Returns the path of the stylesheet that defines the colours of this theme.
     */
    String getPaletteStylesheet() {
        return "/styles/themes/" + id + ".css";
    }

    /**
     * Returns the shared stylesheet with its sizes scaled, as a location that holds the text itself. Since it
     * is not read from its own place, the files it names are given by their full locations.
     */
    private static synchronized String scaledApplicationStylesheet() {
        if (scaledApplicationStylesheet == null) {
            String stylesheet = UiScale.scaleStylesheet(withFullFileLocations(read(APPLICATION_STYLESHEET)));
            scaledApplicationStylesheet = "data:text/css;base64,"
                    + Base64.getEncoder().encodeToString(stylesheet.getBytes(StandardCharsets.UTF_8));
        }
        return scaledApplicationStylesheet;
    }

    /**
     * Returns the stylesheet with every file it names by a location relative to itself, such as a typeface,
     * named by its full location instead.
     */
    private static String withFullFileLocations(String stylesheet) {
        Matcher file = FILE_LOCATION.matcher(stylesheet);
        StringBuilder result = new StringBuilder();
        while (file.find()) {
            String path = URI.create(APPLICATION_STYLESHEET).resolve(file.group(1)).getPath();
            file.appendReplacement(result, Matcher.quoteReplacement("url(\"" + location(path) + "\")"));
        }
        file.appendTail(result);
        return result.toString();
    }

    /**
     * Returns the text of a stylesheet of the application.
     */
    private static String read(String path) {
        try (InputStream stream = Theme.class.getResourceAsStream(path)) {
            if (stream == null) {
                throw new IllegalStateException("The stylesheet " + path + " is missing");
            }
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("The stylesheet " + path + " could not be read", e);
        }
    }

    /**
     * Returns the full location of a file of the application, such as a stylesheet or a typeface.
     */
    private static String location(String path) {
        URL url = Theme.class.getResource(path);
        if (url == null) {
            throw new IllegalStateException("The file " + path + " is missing");
        }
        return url.toExternalForm();
    }

    /**
     * Returns the name shown to the user.
     */
    @Override
    public String toString() {
        return displayName;
    }
}
