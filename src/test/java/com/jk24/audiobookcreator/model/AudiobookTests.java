package com.jk24.audiobookcreator.model;

import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for the audiobook: its audio files, its metadata and the names derived from it.
 */
public class AudiobookTests {
    private final Audiobook audiobook = new Audiobook();
    private final AudioFile first = new AudioFile(new File("first.mp3"));
    private final AudioFile second = new AudioFile(new File("second.mp3"));
    private final AudioFile third = new AudioFile(new File("third.mp3"));

    @Test
    public void newAudiobookIsEmptyWithBestQualityAndBookNumberOne() {
        assertTrue(audiobook.isEmpty());
        assertEquals("", audiobook.getTitle());
        assertEquals("", audiobook.getAuthor());
        assertEquals("", audiobook.getSeries());
        assertEquals(1, audiobook.getBookNumber());
        assertEquals(AudioQuality.BEST, audiobook.getAudioQuality());
    }

    @Test
    public void textThatIsNotSetIsEmptyAndNeverNull() {
        audiobook.setTitle(null);
        audiobook.setAuthor(null);
        audiobook.setSeries(null);

        assertEquals("", audiobook.getTitle());
        assertEquals("", audiobook.getAuthor());
        assertEquals("", audiobook.getSeries());
    }

    @Test
    public void bookNumberBelowOneMeansThatTheBookHasNone() {
        audiobook.setBookNumber(-4);

        assertEquals(0, audiobook.getBookNumber());
        assertFalse(audiobook.hasBookNumber());
    }

    @Test
    public void filesAreKeptInTheOrderTheyAreAdded() {
        addAllFiles();

        assertEquals(List.of(first, second, third), audiobook.getAudioFiles());
    }

    @Test
    public void fileListCannotBeModifiedFromOutside() {
        addAllFiles();

        assertThrows(UnsupportedOperationException.class, () -> audiobook.getAudioFiles().remove(0));
    }

    @Test
    public void fileListIsAsTheFilesWereWhenItWasAskedFor() {
        addAllFiles();
        List<AudioFile> before = audiobook.getAudioFiles();

        audiobook.setAudioFiles(List.of(third));

        assertEquals(List.of(first, second, third), before);
    }

    @Test
    public void settingTheFilesReplacesTheOnesThatWereThere() {
        addAllFiles();

        audiobook.setAudioFiles(List.of(third, first));

        assertEquals(List.of(third, first), audiobook.getAudioFiles());
    }

    @Test
    public void filesCanBeSetFromAListThatCameFromTheAudiobook() {
        addAllFiles();

        audiobook.setAudioFiles(audiobook.getAudioFiles().reversed());

        assertEquals(List.of(third, second, first), audiobook.getAudioFiles());
    }

    @Test
    public void copyIsNotReachedByLaterChanges() {
        addAllFiles();
        audiobook.setTitle("The Title");
        audiobook.setAuthor("An Author");
        audiobook.setSeries("A Series");
        audiobook.setBookNumber(7);
        audiobook.setAudioQuality(AudioQuality.BALANCED);
        audiobook.setCoverImage(new File("cover.jpg"));

        Audiobook copy = audiobook.copy();
        audiobook.setTitle("Another Title");
        audiobook.setAudioFiles(List.of());
        audiobook.setCoverImage(null);

        assertEquals("The Title", copy.getTitle());
        assertEquals("An Author", copy.getAuthor());
        assertEquals("A Series", copy.getSeries());
        assertEquals(7, copy.getBookNumber());
        assertEquals(AudioQuality.BALANCED, copy.getAudioQuality());
        assertEquals(new File("cover.jpg"), copy.getCoverImage());
        assertEquals(List.of(first, second, third), copy.getAudioFiles());
    }

    @Test
    public void nextInSeriesCarriesAuthorAndSeriesOverAndRaisesTheBookNumber() {
        addAllFiles();
        audiobook.setTitle("The Title");
        audiobook.setAuthor("An Author");
        audiobook.setSeries("A Series");
        audiobook.setBookNumber(2);

        Audiobook next = audiobook.nextInSeries();

        assertEquals("", next.getTitle());
        assertEquals("An Author", next.getAuthor());
        assertEquals("A Series", next.getSeries());
        assertEquals(3, next.getBookNumber());
        assertTrue(next.isEmpty());
    }

    @Test
    public void bookAfterOneWithoutNumberHasNoNumberEither() {
        audiobook.setBookNumber(0);

        assertFalse(audiobook.nextInSeries().hasBookNumber());
    }

    @Test
    public void fileNameHasTwoDigitBookNumberAndTitle() {
        audiobook.setTitle("The Title");
        audiobook.setBookNumber(3);
        assertEquals("03 The Title.m4b", audiobook.getFileName());

        audiobook.setBookNumber(123);
        assertEquals("123 The Title.m4b", audiobook.getFileName());
    }

    @Test
    public void fileNameOfABookWithoutNumberIsItsTitleAlone() {
        audiobook.setTitle("The Title");
        audiobook.setBookNumber(0);

        assertEquals("The Title.m4b", audiobook.getFileName());
    }

    @Test
    public void fileNameReplacesCharactersNotAllowedInFileNames() {
        audiobook.setTitle("Who: Part 1/2?\tA \"Tale\"");

        assertEquals("01 Who_ Part 1_2__A _Tale_.m4b", audiobook.getFileName());
    }

    @Test
    public void fileNameOfAnUntitledAudiobook() {
        assertEquals("01 Untitled.m4b", audiobook.getFileName());

        audiobook.setTitle("   ");
        assertEquals("01 Untitled.m4b", audiobook.getFileName());
    }

    private void addAllFiles() {
        audiobook.addAudioFile(first);
        audiobook.addAudioFile(second);
        audiobook.addAudioFile(third);
    }
}
