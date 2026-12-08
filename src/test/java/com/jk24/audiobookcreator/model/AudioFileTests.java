package com.jk24.audiobookcreator.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for audio files: the recognition of supported formats and the title suggested from a file name.
 */
public class AudioFileTests {

    @TempDir
    Path tempDir;

    @Test
    public void isShownByItsFileName() {
        AudioFile audioFile = new AudioFile(new File("/books/Chapter 1.mp3"));

        assertEquals("Chapter 1.mp3", audioFile.getName());
        assertEquals("Chapter 1.mp3", audioFile.toString());
    }

    @Test
    public void sizeIsReadWhenTheFileIsAdded() throws IOException {
        File file = Files.write(tempDir.resolve("chapter.mp3"), new byte[1234]).toFile();

        AudioFile audioFile = new AudioFile(file);
        Files.write(file.toPath(), new byte[10]);

        assertEquals(1234, audioFile.getSize());
        assertEquals(0, new AudioFile(new File("missing.mp3")).getSize());
    }

    @Test
    public void supportedFormatsAreRecognizedRegardlessOfCase() {
        for (String name : new String[] {"a.mp3", "a.wav", "a.aac", "a.m4a", "a.flac", "a.ogg", "a.m4b", "A.MP3"}) {
            assertTrue(AudioFile.isSupported(new File(name)), name);
        }
    }

    @Test
    public void otherFilesAreNotSupported() {
        for (String name : new String[] {"cover.jpg", "notes.txt", "mp3", "a.mp3.bak"}) {
            assertFalse(AudioFile.isSupported(new File(name)), name);
        }
    }

    @Test
    public void suggestedTitleIsTheFileNameWithoutItsExtension() {
        assertEquals("Chapter 1", suggestedTitle("Chapter 1.mp3"));
        assertEquals("part.one", suggestedTitle("part.one.m4b"));
        assertEquals("no extension", suggestedTitle("no extension"));
    }

    @Test
    public void suggestedTitleDropsTheTrackNumber() {
        assertEquals("The Title", suggestedTitle("01 - The Title.mp3"));
        assertEquals("The Title", suggestedTitle("01. The Title.mp3"));
        assertEquals("The Title", suggestedTitle("12_The_Title.mp3"));
    }

    @Test
    public void suggestedTitleTurnsUnderscoresIntoSingleSpaces() {
        assertEquals("pride and prejudice", suggestedTitle("pride_and__prejudice.mp3"));
    }

    @Test
    public void suggestedTitleKeepsNumbersThatAreNotTrackNumbers() {
        assertEquals("1984", suggestedTitle("1984.mp3"));
        assertEquals("Chapter 12", suggestedTitle("Chapter 12.mp3"));
    }

    @Test
    public void suggestedTitleLeavesOutTheAuthorAndTheSeries() {
        AudioFile file = new AudioFile(new File("An Author - The Series 03 - The Title.mp3"));

        assertEquals("The Title", file.suggestBookTitle("An Author", "The Series"));
        assertEquals("The Series 03 - The Title", file.suggestBookTitle("an author", ""));
        assertEquals("An Author - The Series 03 - The Title", file.suggestBookTitle("", " "));
    }

    @Test
    public void suggestedTitleLeavesOutTextInBracketsAndWithUnderscores() {
        AudioFile file = new AudioFile(new File("The_Title_(The Series)_[An_Author].m4b"));

        assertEquals("The Title", file.suggestBookTitle("An Author", "The Series"));
    }

    @Test
    public void suggestedTitleLeavesOutSingleWordsOfTheAuthorAndTheSeries() {
        AudioFile file = new AudioFile(new File("prideandprejudice_44-45_austen_64kb.mp3"));

        assertEquals("prideandprejudice 44-45 64kb", file.suggestBookTitle("jane austen", "none"));
    }

    @Test
    public void suggestedTitleKeepsShortWordsThatTheSeriesAlsoHas() {
        AudioFile file = new AudioFile(new File("The Fellowship of the Ring.mp3"));

        assertEquals("The Fellowship of the Ring", file.suggestBookTitle("", "The Lord of the Rings"));
    }

    @Test
    public void suggestedTitleOnlyLeavesOutWholeWords() {
        AudioFile file = new AudioFile(new File("Alice in Wonderland - Li.mp3"));

        assertEquals("Alice in Wonderland", file.suggestBookTitle("Li"));
    }

    @Test
    public void suggestedTitleKeepsTheNameWhenNothingElseIsLeft() {
        AudioFile file = new AudioFile(new File("The Series.mp3"));

        assertEquals("The Series", file.suggestBookTitle("The Series"));
    }

    private static String suggestedTitle(String fileName) {
        return new AudioFile(new File(fileName)).suggestBookTitle();
    }
}
