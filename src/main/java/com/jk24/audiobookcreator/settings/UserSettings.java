package com.jk24.audiobookcreator.settings;

import com.jk24.audiobookcreator.model.AudioQuality;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

/**
 * The choices a user makes that are remembered between sessions: where
 * finished audiobooks are saved, the theme, the number of threads, the
 * audio quality, whether completed audiobooks are removed from the list and
 * how wide the editor is. They are stored with the Java Preferences API.
 */
public final class UserSettings {
    private static final Logger logger = LoggerFactory.getLogger(UserSettings.class);

    private static final String STORE_PATH = "/com/jk24/audiobookcreator";

    // Earlier versions stored the settings in a child node named after the package the class was in
    private static final String EARLIER_STORE_PATH = STORE_PATH + "/service";

    private static final String BOOK_FOLDER_KEY = "bookFolderPath";
    private static final String THEME_KEY = "appTheme";
    private static final String THREAD_COUNT_KEY = "threadCount";
    private static final String AUDIO_QUALITY_KEY = "audioQuality";
    private static final String REMOVE_COMPLETED_KEY = "removeCompleted";
    private static final String EDITOR_WIDTH_KEY = "editorWidth";

    // Earlier versions saved the audio quality by the name shown to the user, and called the balanced one "Book"
    private static final String EARLIER_BALANCED_NAME = "Book";

    private final Preferences store;

    /**
     * Opens the settings of the current user.
     */
    public UserSettings() {
        this(openStore());
    }

    /**
     * Opens settings kept in the given store.
     */
    UserSettings(Preferences store) {
        this.store = store;
    }

    /**
     * Returns the store of the current user, after carrying over the settings an earlier version left in its
     * own store.
     */
    private static Preferences openStore() {
        Preferences root = Preferences.userRoot();
        Preferences store = root.node(STORE_PATH);
        try {
            if (root.nodeExists(EARLIER_STORE_PATH)) {
                moveSettings(root.node(EARLIER_STORE_PATH), store);
            }
        } catch (BackingStoreException e) {
            logger.warn("Could not carry over settings from an earlier version: {}", e.getMessage());
        }
        return store;
    }

    /**
     * Moves every setting from one store to another and removes the emptied store.
     */
    static void moveSettings(Preferences from, Preferences to) throws BackingStoreException {
        for (String key : from.keys()) {
            to.put(key, from.get(key, ""));
        }
        from.removeNode();
    }

    /**
     * Returns the folder where finished audiobooks are saved, or null if none is chosen or it no longer exists.
     */
    public File getBookFolder() {
        String path = store.get(BOOK_FOLDER_KEY, null);
        if (path == null) {
            return null;
        }
        File folder = new File(path);
        return folder.isDirectory() ? folder : null;
    }

    public void setBookFolder(File bookFolder) {
        store.put(BOOK_FOLDER_KEY, bookFolder.getAbsolutePath());
    }

    /**
     * Returns the identifier of the chosen theme, or null if none is saved.
     */
    public String getThemeId() {
        return store.get(THEME_KEY, null);
    }

    public void setThemeId(String themeId) {
        store.put(THEME_KEY, themeId);
    }

    /**
     * Returns how many files the user chose to encode at the same time. The number is returned as it was
     * saved, possibly on another computer; whoever uses it decides what this computer allows.
     *
     * @param whenNothingIsSaved the number to return if none is saved
     */
    public int getThreadCount(int whenNothingIsSaved) {
        return store.getInt(THREAD_COUNT_KEY, whenNothingIsSaved);
    }

    public void setThreadCount(int threadCount) {
        store.putInt(THREAD_COUNT_KEY, threadCount);
    }

    /**
     * Returns the chosen audio quality, or the best quality if none is saved or the saved one is not known.
     */
    public AudioQuality getAudioQuality() {
        String saved = store.get(AUDIO_QUALITY_KEY, null);
        if (EARLIER_BALANCED_NAME.equalsIgnoreCase(saved)) {
            return AudioQuality.BALANCED;
        }
        for (AudioQuality quality : AudioQuality.values()) {
            // Without regard to case, which also reads the names shown to the user that earlier versions saved
            if (quality.name().equalsIgnoreCase(saved)) {
                return quality;
            }
        }
        return AudioQuality.BEST;
    }

    public void setAudioQuality(AudioQuality audioQuality) {
        store.put(AUDIO_QUALITY_KEY, audioQuality.name());
    }

    /**
     * Returns whether an audiobook is removed from the list of processed audiobooks once it is completed;
     * false if nothing is saved.
     */
    public boolean isRemoveCompleted() {
        return store.getBoolean(REMOVE_COMPLETED_KEY, false);
    }

    public void setRemoveCompleted(boolean removeCompleted) {
        store.putBoolean(REMOVE_COMPLETED_KEY, removeCompleted);
    }

    /**
     * Returns the width the user gave the editor beside the list of processed audiobooks. The unit is for
     * the user interface to decide; it saves the width in the pixels of its design.
     *
     * @param whenNothingIsSaved the width to return if none is saved
     */
    public double getEditorWidth(double whenNothingIsSaved) {
        return store.getDouble(EDITOR_WIDTH_KEY, whenNothingIsSaved);
    }

    public void setEditorWidth(double editorWidth) {
        store.putDouble(EDITOR_WIDTH_KEY, editorWidth);
    }
}
