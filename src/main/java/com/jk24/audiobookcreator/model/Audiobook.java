package com.jk24.audiobookcreator.model;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * An audiobook that is being put together: its audio files in playback order,
 * the metadata to write into the finished file, and the audio quality to use.
 * <p>
 * A text that has not been set is empty, never null.
 */
public final class Audiobook {
    private static final String UNTITLED = "Untitled";
    private static final String FILE_EXTENSION = ".m4b";

    /** Characters that one system or another does not allow in a file name, and control characters. */
    private static final Pattern NOT_ALLOWED_IN_FILE_NAMES = Pattern.compile("[\\\\/:*?\"<>|\\p{Cntrl}]");

    private String title = "";
    private String author = "";
    private String series = "";
    private int bookNumber = 1;
    private File coverImage;
    private AudioQuality audioQuality = AudioQuality.BEST;
    private final List<AudioFile> audioFiles = new ArrayList<>();

    /**
     * Creates an audiobook without audio files, as book number 1 in the best audio quality.
     */
    public Audiobook() {
    }

    /**
     * Returns a copy of this audiobook that later changes to this audiobook do not reach. Processing works on
     * such a copy, so that an audiobook can be handed over while the user goes on with the next one.
     */
    public Audiobook copy() {
        Audiobook copy = new Audiobook();
        copy.title = title;
        copy.author = author;
        copy.series = series;
        copy.bookNumber = bookNumber;
        copy.coverImage = coverImage;
        copy.audioQuality = audioQuality;
        copy.audioFiles.addAll(audioFiles);
        return copy;
    }

    /**
     * Returns an empty audiobook to follow this one. The author and the series are carried over and the book
     * number, if this one has a number, is raised by one, since the next audiobook is often the next book of
     * the same series.
     */
    public Audiobook nextInSeries() {
        Audiobook next = new Audiobook();
        next.author = author;
        next.series = series;
        next.bookNumber = hasBookNumber() ? bookNumber + 1 : 0;
        return next;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = Objects.requireNonNullElse(title, "");
    }

    public String getAuthor() {
        return author;
    }

    public void setAuthor(String author) {
        this.author = Objects.requireNonNullElse(author, "");
    }

    public String getSeries() {
        return series;
    }

    public void setSeries(String series) {
        this.series = Objects.requireNonNullElse(series, "");
    }

    /**
     * Returns the number of this book in its series, or 0 if it has none.
     */
    public int getBookNumber() {
        return bookNumber;
    }

    /**
     * Sets the number of this book in its series. A number below 1 means that the book has none.
     */
    public void setBookNumber(int bookNumber) {
        this.bookNumber = Math.max(0, bookNumber);
    }

    public boolean hasBookNumber() {
        return bookNumber > 0;
    }

    /**
     * Returns the image to embed as cover art, or null if there is none.
     */
    public File getCoverImage() {
        return coverImage;
    }

    public void setCoverImage(File coverImage) {
        this.coverImage = coverImage;
    }

    public AudioQuality getAudioQuality() {
        return audioQuality;
    }

    public void setAudioQuality(AudioQuality audioQuality) {
        this.audioQuality = Objects.requireNonNull(audioQuality);
    }

    /**
     * Returns the audio files in playback order, as they are at this moment. The list cannot be modified.
     */
    public List<AudioFile> getAudioFiles() {
        return List.copyOf(audioFiles);
    }

    public boolean isEmpty() {
        return audioFiles.isEmpty();
    }

    /**
     * Adds an audio file at the end of the audiobook.
     */
    public void addAudioFile(AudioFile audioFile) {
        audioFiles.add(audioFile);
    }

    /**
     * Replaces the audio files of the audiobook with the given ones, in the given order.
     */
    public void setAudioFiles(List<AudioFile> audioFiles) {
        // Copied first: the given list may be one that came from this audiobook
        List<AudioFile> replacement = List.copyOf(audioFiles);
        this.audioFiles.clear();
        this.audioFiles.addAll(replacement);
    }

    /**
     * Returns the name of the finished file: the book number in two digits and the title, for example
     * "03 The Title.m4b". A book without a number is named by its title alone, and one without a title is
     * called "Untitled". Characters that are not allowed in file names are replaced with underscores.
     */
    public String getFileName() {
        String name = NOT_ALLOWED_IN_FILE_NAMES.matcher(title).replaceAll("_").strip();
        if (name.isEmpty()) {
            name = UNTITLED;
        }
        String number = hasBookNumber() ? String.format(Locale.ROOT, "%02d ", bookNumber) : "";
        return number + name + FILE_EXTENSION;
    }
}
