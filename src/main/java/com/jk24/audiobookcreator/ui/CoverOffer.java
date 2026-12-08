package com.jk24.audiobookcreator.ui;

import java.io.File;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * The images that are offered as the cover of an audiobook, and which of
 * them is chosen. The images found in the folders of the audiobook come
 * first, folder by folder and in each folder those with "cover" or "folder"
 * in the name before the others. After them come the images the user has
 * added from elsewhere.
 * <p>
 * The chosen image is the cover. While there is any image, one is chosen:
 * the first one, until the user chooses another. A choice of the user is
 * kept when other images are found; a choice made for the user follows the
 * images, so that a better cover that is found later becomes the cover.
 */
final class CoverOffer {

    /** File name extensions of the images that can be offered, in lower case. */
    static final List<String> IMAGE_EXTENSIONS = List.of("jpg", "jpeg", "png", "gif", "bmp");

    private final List<File> images = new ArrayList<>();
    private final Set<File> added = new LinkedHashSet<>();
    private int chosenIndex;

    // Whether the user chose the image, by stepping to it or by adding it
    private boolean chosenByUser;

    /**
     * Returns the image files that lie directly in a folder, in no particular order; none if the folder is
     * null or cannot be read.
     */
    static List<File> imagesIn(File folder) {
        File[] found = folder == null ? null : folder.listFiles(file -> file.isFile() && isImage(file));
        return found == null ? List.of() : List.of(found);
    }

    /**
     * Checks by file name extension whether a file is an image that can be offered.
     */
    static boolean isImage(File file) {
        String name = file.getName().toLowerCase(Locale.ROOT);
        return IMAGE_EXTENSIONS.stream().anyMatch(extension -> name.endsWith("." + extension));
    }

    boolean isEmpty() {
        return images.isEmpty();
    }

    int size() {
        return images.size();
    }

    /**
     * Returns the chosen image, or null if no image is offered.
     */
    File getChosen() {
        return images.isEmpty() ? null : images.get(chosenIndex);
    }

    /**
     * Returns the place of the chosen image among the images, counted from 1; 0 if no image is offered.
     */
    int getChosenNumber() {
        return images.isEmpty() ? 0 : chosenIndex + 1;
    }

    boolean hasPrevious() {
        return chosenIndex > 0;
    }

    boolean hasNext() {
        return chosenIndex < images.size() - 1;
    }

    /**
     * Chooses the image before the chosen one, if there is one.
     */
    void choosePrevious() {
        if (hasPrevious()) {
            chosenIndex--;
            chosenByUser = true;
        }
    }

    /**
     * Chooses the image after the chosen one, if there is one.
     */
    void chooseNext() {
        if (hasNext()) {
            chosenIndex++;
            chosenByUser = true;
        }
    }

    /**
     * Returns the image files that lie directly in the given folders. The folders keep their order, and
     * the images of each folder are sorted: those that look like covers first, then by name. A folder that
     * is named twice is searched once.
     */
    static List<File> imagesIn(List<File> folders) {
        return folders.stream()
                .map(File::getAbsoluteFile)
                .distinct()
                .flatMap(folder -> imagesIn(folder).stream()
                        .map(File::getAbsoluteFile)
                        .sorted(Comparator.comparing((File image) -> !looksLikeCover(image))
                                .thenComparing(image -> image.getName().toLowerCase(Locale.ROOT))))
                .toList();
    }

    /**
     * Offers the images found in the folders of the audiobook, in the given order and in place of the ones
     * found before. The images the user has added stay on offer after them. An image the user chose stays
     * chosen if it is still offered; otherwise the first image is chosen.
     */
    void setFound(List<File> found) {
        File chosen = chosenByUser ? getChosen() : null;
        images.clear();
        found.stream().map(File::getAbsoluteFile).distinct().forEach(images::add);
        added.stream().filter(image -> !images.contains(image)).forEach(images::add);
        chosenByUser = images.contains(chosen);
        chosenIndex = chosenByUser ? images.indexOf(chosen) : 0;
    }

    /**
     * Adds images that the user picked and chooses the first of them. An image that is offered already is
     * not offered twice, but is from now on kept when the folders of the audiobook change.
     */
    void add(List<File> picked) {
        File first = null;
        for (File file : picked) {
            File image = file.getAbsoluteFile();
            if (!images.contains(image)) {
                images.add(image);
            }
            added.add(image);
            if (first == null) {
                first = image;
            }
        }
        if (first != null) {
            chosenIndex = images.indexOf(first);
            chosenByUser = true;
        }
    }

    /**
     * Takes an image off the offer, for example because it cannot be shown. If it was the chosen one, the
     * image that took its place is chosen, or the one before it if it was the last.
     */
    void remove(File image) {
        int index = images.indexOf(image.getAbsoluteFile());
        if (index < 0) {
            return;
        }
        images.remove(index);
        added.remove(image.getAbsoluteFile());
        if (index == chosenIndex) {
            chosenByUser = false;
        }
        if (index < chosenIndex || chosenIndex >= images.size()) {
            chosenIndex = Math.max(0, chosenIndex - 1);
        }
    }

    private static boolean looksLikeCover(File image) {
        String name = image.getName().toLowerCase(Locale.ROOT);
        return name.contains("cover") || name.contains("folder");
    }
}
