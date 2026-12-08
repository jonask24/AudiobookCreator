package com.jk24.audiobookcreator.settings;

import com.jk24.audiobookcreator.model.AudioQuality;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.file.Path;
import java.util.prefs.Preferences;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for the user settings, with a store that is kept in memory.
 */
public class UserSettingsTests {
    private final Preferences store = new InMemoryPreferences();
    private final UserSettings settings = new UserSettings(store);

    @TempDir
    Path tempDir;

    @Test
    public void defaultsApplyWhenNothingIsSaved() {
        assertNull(settings.getBookFolder());
        assertNull(settings.getThemeId());
        assertEquals(AudioQuality.BEST, settings.getAudioQuality());
        assertEquals(4, settings.getThreadCount(4));
        assertFalse(settings.isRemoveCompleted());
        assertEquals(520, settings.getEditorWidth(520));
    }

    @Test
    public void savedValuesAreReadByANewInstance() {
        settings.setBookFolder(tempDir.toFile());
        settings.setThemeId("dark");
        settings.setAudioQuality(AudioQuality.BALANCED);
        settings.setThreadCount(1);
        settings.setRemoveCompleted(true);
        settings.setEditorWidth(600);

        UserSettings reopened = new UserSettings(store);

        assertEquals(tempDir.toFile(), reopened.getBookFolder());
        assertEquals("dark", reopened.getThemeId());
        assertEquals(AudioQuality.BALANCED, reopened.getAudioQuality());
        assertEquals(1, reopened.getThreadCount(4));
        assertTrue(reopened.isRemoveCompleted());
        assertEquals(600, reopened.getEditorWidth(520));
    }

    @Test
    public void bookFolderThatNoLongerExistsIsIgnored() {
        settings.setBookFolder(new File(tempDir.toFile(), "removed"));

        assertNull(settings.getBookFolder());
    }

    @Test
    public void audioQualityIsSavedByItsNameInTheCode() {
        settings.setAudioQuality(AudioQuality.BALANCED);

        assertEquals("BALANCED", store.get("audioQuality", null));
    }

    @Test
    public void audioQualitySavedByAnEarlierVersionIsStillRead() {
        store.put("audioQuality", "Balanced");
        assertEquals(AudioQuality.BALANCED, settings.getAudioQuality());

        store.put("audioQuality", "Best");
        assertEquals(AudioQuality.BEST, settings.getAudioQuality());

        store.put("audioQuality", "Book");
        assertEquals(AudioQuality.BALANCED, settings.getAudioQuality());
    }

    @Test
    public void unknownAudioQualityFallsBackToBest() {
        store.put("audioQuality", "Something else");

        assertEquals(AudioQuality.BEST, settings.getAudioQuality());
    }

    @Test
    public void settingsOfAnEarlierVersionAreMovedToTheNewStore() throws Exception {
        Preferences earlierStore = store.node("service");
        earlierStore.put("appTheme", "dark");
        earlierStore.putInt("threadCount", 1);

        UserSettings.moveSettings(earlierStore, store);

        assertEquals("dark", settings.getThemeId());
        assertEquals(1, settings.getThreadCount(4));
        assertFalse(store.nodeExists("service"));
    }
}
