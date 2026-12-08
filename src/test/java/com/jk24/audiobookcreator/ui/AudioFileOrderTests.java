package com.jk24.audiobookcreator.ui;

import com.jk24.audiobookcreator.model.AudioFile;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests for the order of the files in the audio file list.
 */
public class AudioFileOrderTests {
    private static final List<String> LETTERS = List.of("a", "b", "c", "d", "e");

    @Test
    public void filesAreSortedByLeadingNumberAsANumber() {
        assertEquals(List.of("2 two.mp3", "10 ten.mp3", "100 hundred.mp3"),
                sortedNames("10 ten.mp3", "100 hundred.mp3", "2 two.mp3"));
    }

    @Test
    public void numbersInsideNamesAreComparedAsNumbers() {
        assertEquals(List.of("Chapter 1.mp3", "Chapter 2.mp3", "Chapter 10.mp3", "Chapter 11.mp3"),
                sortedNames("Chapter 10.mp3", "Chapter 2.mp3", "Chapter 11.mp3", "Chapter 1.mp3"));
        assertEquals(List.of("book_01-03_x.mp3", "book_04-05_x.mp3", "book_10-11_x.mp3"),
                sortedNames("book_10-11_x.mp3", "book_01-03_x.mp3", "book_04-05_x.mp3"));
    }

    @Test
    public void numbersWithLeadingZerosAndOfAnyLengthAreCompared() {
        assertEquals(List.of("part 007.mp3", "part 8.mp3", "part 0009.mp3"),
                sortedNames("part 0009.mp3", "part 8.mp3", "part 007.mp3"));
        assertEquals(List.of("99999999999999999998.mp3", "99999999999999999999.mp3"),
                sortedNames("99999999999999999999.mp3", "99999999999999999998.mp3"));
    }

    @Test
    public void namesAreComparedWithoutRegardToCase() {
        assertEquals(List.of("1 intro.mp3", "Appendix.mp3", "epilogue.mp3", "Prologue.mp3"),
                sortedNames("Prologue.mp3", "epilogue.mp3", "Appendix.mp3", "1 intro.mp3"));
    }

    @Test
    public void namesThatOnlyDifferInCaseOrZerosStillHaveAFixedOrder() {
        assertEquals(sortedNames("a1.mp3", "A1.mp3", "a01.mp3"), sortedNames("a01.mp3", "A1.mp3", "a1.mp3"));
    }

    @Test
    public void movingOneItemDownPutsItInTheGapItWasDroppedOn() {
        assertEquals(List.of("b", "c", "a", "d", "e"), AudioFileOrder.moved(LETTERS, List.of(0), 3));
    }

    @Test
    public void movingOneItemUpPutsItInTheGapItWasDroppedOn() {
        assertEquals(List.of("a", "d", "b", "c", "e"), AudioFileOrder.moved(LETTERS, List.of(3), 1));
    }

    @Test
    public void movedItemsThatWereApartEndUpTogetherInTheirOldOrder() {
        assertEquals(List.of("b", "c", "a", "d", "e"), AudioFileOrder.moved(LETTERS, List.of(0, 3), 3));
        assertEquals(List.of("b", "d", "e", "a", "c"), AudioFileOrder.moved(LETTERS, List.of(2, 0), 5));
    }

    @Test
    public void movingToAGapNextToTheItemChangesNothing() {
        assertEquals(LETTERS, AudioFileOrder.moved(LETTERS, List.of(2), 2));
        assertEquals(LETTERS, AudioFileOrder.moved(LETTERS, List.of(2), 3));
    }

    @Test
    public void itemsAtTheGivenPositionsAreRemoved() {
        assertEquals(List.of("a", "c", "d"), AudioFileOrder.without(LETTERS, List.of(1, 4)));
    }

    @Test
    public void movingNothingOrEverythingChangesNothing() {
        assertEquals(LETTERS, AudioFileOrder.moved(LETTERS, List.of(), 2));
        assertEquals(LETTERS, AudioFileOrder.moved(LETTERS, List.of(0, 1, 2, 3, 4), 3));
    }

    @Test
    public void positionAfterAMoveCountsTheMovedItemsBeforeTheGap() {
        assertEquals(1, AudioFileOrder.positionAfterMove(List.of(3), 1));
        assertEquals(2, AudioFileOrder.positionAfterMove(List.of(0), 3));
        assertEquals(1, AudioFileOrder.positionAfterMove(List.of(0, 3), 2));
    }

    @Test
    public void oneStepEarlierOrLaterIsTheGapBeyondTheNeighbour() {
        assertEquals(1, AudioFileOrder.gapOneStepAway(List.of(2, 3), -1, 5));
        assertEquals(5, AudioFileOrder.gapOneStepAway(List.of(2, 3), 1, 5));
        assertEquals(List.of("a", "c", "d", "b", "e"), AudioFileOrder.moved(LETTERS, List.of(2, 3), 1));
        assertEquals(List.of("a", "b", "e", "c", "d"), AudioFileOrder.moved(LETTERS, List.of(2, 3), 5));
    }

    @Test
    public void oneStepAtTheEndOfTheListOnlyGathersTheItems() {
        assertEquals(0, AudioFileOrder.gapOneStepAway(List.of(0, 3), -1, 5));
        assertEquals(5, AudioFileOrder.gapOneStepAway(List.of(1, 4), 1, 5));
        assertEquals(List.of("a", "d", "b", "c", "e"), AudioFileOrder.moved(LETTERS, List.of(0, 3), 0));
    }

    private static List<String> sortedNames(String... names) {
        List<AudioFile> files = List.of(names).stream().map(name -> new AudioFile(new File(name))).toList();
        return AudioFileOrder.sortedByName(files).stream().map(AudioFile::getName).toList();
    }
}
