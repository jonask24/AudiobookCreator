package com.jk24.audiobookcreator.processing;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for reading the format and the length of the audio in a file.
 */
public class AudioFileInfoTests {

    @TempDir
    Path tempDir;

    @Test
    public void readsTheFormatAndTheLength() throws Exception {
        File file = FfmpegTestSupport.createTone(tempDir.resolve("tone.mp3"), 3, 22050, 1,
                "-c:a", "libmp3lame", "-b:a", "48k", "-f", "mp3");

        AudioFileInfo info = AudioFileInfo.read(file);

        assertEquals(new AudioFormat(22050, 1, 48000), info.format());
        assertTrue(info.hasKnownDuration());
        assertEquals(3000, info.durationMillis(), 200);
    }

    @Test
    public void fileThatCannotBeReadIsUnknownAndIsReadAgainTheNextTime() throws Exception {
        byte[] audio = Files.readAllBytes(
                FfmpegTestSupport.createTone(tempDir.resolve("audio.wav"), 1, 22050, 1, "-f", "wav").toPath());
        File file = tempDir.resolve("file.wav").toFile();
        long modified = 1_700_000_000_000L;

        Files.write(file.toPath(), new byte[audio.length]);
        assertTrue(file.setLastModified(modified));
        AudioFileInfo unreadable = AudioFileInfo.read(file);
        assertEquals(AudioFormat.UNKNOWN, unreadable.format());
        assertFalse(unreadable.hasKnownDuration());

        // The same path, size and time, so only a new read can tell that the file is audio now
        Files.write(file.toPath(), audio);
        assertTrue(file.setLastModified(modified));
        assertTrue(AudioFileInfo.read(file).hasKnownDuration());
    }

    @Test
    public void whatWasReadIsRememberedUntilTheFileChanges() throws Exception {
        File file = FfmpegTestSupport.createTone(tempDir.resolve("tone.wav"), 1, 22050, 1, "-f", "wav");
        File longer = FfmpegTestSupport.createTone(tempDir.resolve("longer.wav"), 2, 22050, 1, "-f", "wav");

        AudioFileInfo first = AudioFileInfo.read(file);
        assertSame(first, AudioFileInfo.read(file));

        Files.copy(longer.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING);
        assertEquals(2000, AudioFileInfo.read(file).durationMillis(), 200);
    }

    @Test
    public void rawAacHasNoKnownLengthOrBitRate() throws Exception {
        File file = FfmpegTestSupport.createTone(tempDir.resolve("raw.aac"), 2, 22050, 1, "-c:a", "aac", "-f", "adts");

        AudioFileInfo info = AudioFileInfo.read(file);

        assertEquals(new AudioFormat(22050, 1, 0), info.format());
        assertFalse(info.hasKnownDuration());
    }

    @Test
    public void severalFilesAreReadInTheirOrder() throws Exception {
        File one = FfmpegTestSupport.createTone(tempDir.resolve("one.wav"), 1, 22050, 1, "-f", "wav");
        File two = FfmpegTestSupport.createTone(tempDir.resolve("two.wav"), 2, 22050, 1, "-f", "wav");

        List<AudioFileInfo> infos = AudioFileInfo.readAll(List.of(two, one, two));

        assertEquals(List.of(two, one, two), infos.stream().map(AudioFileInfo::file).toList());
        assertEquals(2000, infos.get(0).durationMillis(), 200);
        assertEquals(1000, infos.get(1).durationMillis(), 200);
    }
}
