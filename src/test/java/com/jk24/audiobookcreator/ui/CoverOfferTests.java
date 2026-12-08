package com.jk24.audiobookcreator.ui;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for the images that are offered as cover and for which of them is chosen.
 */
public class CoverOfferTests {
    private static final File COVER = new File("/book/cover.jpg").getAbsoluteFile();
    private static final File FOLDER = new File("/book/Folder.png").getAbsoluteFile();
    private static final File ART = new File("/book/art.jpg").getAbsoluteFile();
    private static final File OTHER = new File("/elsewhere/other.png").getAbsoluteFile();

    @TempDir
    Path tempDir;

    private final CoverOffer offer = new CoverOffer();

    @Test
    public void withoutImagesNothingIsChosen() {
        assertTrue(offer.isEmpty());
        assertNull(offer.getChosen());
        assertEquals(0, offer.getChosenNumber());
        assertFalse(offer.hasPrevious() || offer.hasNext());
    }

    @Test
    public void foundImagesKeepTheirOrderAndTheFirstIsChosen() {
        offer.setFound(List.of(COVER, FOLDER, ART));

        assertEquals(COVER, offer.getChosen());
        offer.chooseNext();
        assertEquals(FOLDER, offer.getChosen());
        offer.chooseNext();
        assertEquals(ART, offer.getChosen());
        assertEquals(3, offer.getChosenNumber());
        assertEquals(3, offer.size());
    }

    @Test
    public void choosingStopsAtTheFirstAndTheLastImage() {
        offer.setFound(List.of(COVER, ART));

        offer.choosePrevious();
        assertEquals(COVER, offer.getChosen());
        assertTrue(offer.hasNext());
        assertFalse(offer.hasPrevious());

        offer.chooseNext();
        offer.chooseNext();
        assertEquals(ART, offer.getChosen());
        assertTrue(offer.hasPrevious());
        assertFalse(offer.hasNext());
    }

    @Test
    public void addedImagesComeAfterTheFoundOnesAndTheFirstOfThemIsChosen() {
        offer.setFound(List.of(COVER));

        offer.add(List.of(OTHER, ART));

        assertEquals(OTHER, offer.getChosen());
        assertEquals(2, offer.getChosenNumber());
        assertEquals(3, offer.size());
    }

    @Test
    public void imageThatIsOfferedAlreadyIsChosenAndNotOfferedTwice() {
        offer.setFound(List.of(COVER, ART));

        offer.add(List.of(ART));

        assertEquals(ART, offer.getChosen());
        assertEquals(2, offer.size());
    }

    @Test
    public void choiceMadeForTheUserFollowsTheFirstImageFound() {
        offer.setFound(List.of(ART));

        offer.setFound(List.of(COVER, ART));

        assertEquals(COVER, offer.getChosen());
    }

    @Test
    public void choiceOfTheUserIsKeptWhenOtherImagesAreFound() {
        offer.setFound(List.of(COVER, ART));
        offer.chooseNext();

        offer.setFound(List.of(FOLDER, COVER, ART));

        assertEquals(ART, offer.getChosen());
        assertEquals(3, offer.getChosenNumber());
    }

    @Test
    public void addedImagesAndTheChosenOneAreKeptWhenTheBookFolderChanges() {
        offer.setFound(List.of(COVER, ART));
        offer.add(List.of(OTHER));

        File inNewFolder = new File("/new/first.jpg").getAbsoluteFile();
        offer.setFound(List.of(inNewFolder));

        assertEquals(2, offer.size());
        assertEquals(OTHER, offer.getChosen());
        offer.choosePrevious();
        assertEquals(inNewFolder, offer.getChosen());
    }

    @Test
    public void firstImageIsChosenWhenTheChosenOneWasInTheOldBookFolder() {
        offer.setFound(List.of(COVER, ART));
        offer.chooseNext();
        offer.add(List.of(OTHER));
        offer.choosePrevious();

        offer.setFound(List.of());

        assertEquals(OTHER, offer.getChosen());
        assertEquals(1, offer.size());
    }

    @Test
    public void imageFoundInTheBookFolderThatWasAlsoAddedStaysWhenTheFolderChanges() {
        offer.setFound(List.of(COVER));
        offer.add(List.of(COVER));

        offer.setFound(List.of());

        assertEquals(COVER, offer.getChosen());
    }

    @Test
    public void removingTheChosenImageChoosesTheOneThatTakesItsPlace() {
        offer.setFound(List.of(COVER, FOLDER, ART));
        offer.chooseNext();

        offer.remove(FOLDER);

        assertEquals(ART, offer.getChosen());
        assertEquals(2, offer.size());
    }

    @Test
    public void removingTheLastImageChoosesTheOneBeforeIt() {
        offer.setFound(List.of(COVER, ART));
        offer.chooseNext();

        offer.remove(ART);

        assertEquals(COVER, offer.getChosen());
    }

    @Test
    public void removingAnImageBeforeTheChosenOneKeepsTheChoice() {
        offer.setFound(List.of(COVER, FOLDER, ART));
        offer.chooseNext();
        offer.chooseNext();

        offer.remove(COVER);

        assertEquals(ART, offer.getChosen());
        assertEquals(2, offer.getChosenNumber());
    }

    @Test
    public void removedImageDoesNotComeBackWhenTheBookFolderChanges() {
        offer.add(List.of(OTHER));

        offer.remove(OTHER);
        offer.setFound(List.of());

        assertTrue(offer.isEmpty());
    }

    @Test
    public void imagesInAFolderAreItsImageFilesOnly() throws IOException {
        Files.writeString(tempDir.resolve("cover.JPG"), "");
        Files.writeString(tempDir.resolve("art.png"), "");
        Files.writeString(tempDir.resolve("chapter.mp3"), "");
        Files.createDirectory(tempDir.resolve("folder.png"));

        List<String> names = CoverOffer.imagesIn(tempDir.toFile()).stream().map(File::getName).sorted().toList();

        assertEquals(List.of("art.png", "cover.JPG"), names);
        assertEquals(List.of(), CoverOffer.imagesIn((File) null));
        assertEquals(List.of(), CoverOffer.imagesIn(tempDir.resolve("missing").toFile()));
    }

    @Test
    public void imagesOfSeveralFoldersComeFolderByFolderWithTheOnesThatLookLikeCoversFirst() throws IOException {
        Path audio = Files.createDirectory(tempDir.resolve("audio"));
        Path books = Files.createDirectory(tempDir.resolve("books"));
        Files.writeString(audio.resolve("back.png"), "");
        Files.writeString(audio.resolve("Folder.jpg"), "");
        Files.writeString(audio.resolve("cover.jpg"), "");
        Files.writeString(books.resolve("another cover.jpg"), "");
        Files.writeString(books.resolve("a.png"), "");

        List<File> found = CoverOffer.imagesIn(List.of(audio.toFile(), books.toFile(), audio.toFile()));

        assertEquals(List.of("cover.jpg", "Folder.jpg", "back.png", "another cover.jpg", "a.png"),
                found.stream().map(File::getName).toList());
    }
}
