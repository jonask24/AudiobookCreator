package com.jk24.audiobookcreator.model;

import java.io.File;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * One audio file that is part of an audiobook.
 */
public final class AudioFile {

    /** File name extensions of the audio formats that can be added to an audiobook, in lower case. */
    public static final List<String> SUPPORTED_EXTENSIONS = List.of("mp3", "wav", "aac", "m4a", "flac", "ogg", "m4b");

    /** Matches a track number and its separator at the start of a file name, as in "01 - Title". */
    private static final Pattern LEADING_TRACK_NUMBER = Pattern.compile("^\\d+\\s*[\\-_.\\s]+\\s*");

    /** Matches brackets with nothing in them, which are left when what they held is taken out of a name. */
    private static final Pattern EMPTY_BRACKETS = Pattern.compile("\\(\\s*\\)|\\[\\s*\\]");

    /** Matches separators that are left at the start or the end of a name when a part of it is taken out. */
    private static final Pattern LOOSE_SEPARATORS = Pattern.compile("^[\\s\\-–—,;:]+|[\\s\\-–—,;:]+$");

    /** Matches a separator that is left twice in a row, with nothing between, as in "Title - - Narrator". */
    private static final Pattern REPEATED_SEPARATOR = Pattern.compile("(\\s[\\-–—]\\s)(?:\\s*[\\-–—]\\s)+");

    /** Matches what stands between the words of a text: everything that is not a letter or a digit. */
    private static final Pattern WORD_BREAK = Pattern.compile("[^\\p{L}\\p{N}]+");

    /** Words shorter than this, such as "the" and "of", are too common to be taken out of a title alone. */
    private static final int SHORTEST_WORD_TAKEN_OUT_ALONE = 4;

    private final File file;
    private final long size;

    /**
     * Creates the audio file and reads its size, which is not read again later.
     */
    public AudioFile(File file) {
        this.file = file;
        this.size = file.length();
    }

    /**
     * Checks by file name extension whether a file is in a supported audio format.
     */
    public static boolean isSupported(File file) {
        String name = file.getName().toLowerCase(Locale.ROOT);
        return SUPPORTED_EXTENSIONS.stream().anyMatch(extension -> name.endsWith("." + extension));
    }

    public File getFile() {
        return file;
    }

    public String getName() {
        return file.getName();
    }

    /**
     * Returns the size of the file in bytes, as it was when the file was added; 0 if it could not be read.
     */
    public long getSize() {
        return size;
    }

    /**
     * Returns a title for an audiobook that starts with this file: the file name without its extension and
     * without a leading track number, with underscores turned into spaces and repeated spaces into one. For
     * example "01 - The_Title.mp3" gives "The Title".
     * <p>
     * File names often carry more than the title, such as the author and the series. Texts that are known
     * not to be the title are taken out, without regard to case, together with the separators they leave
     * behind: with the author "An Author", "An Author - The Title.mp3" gives "The Title". A text is taken out
     * where it stands as a whole, and so is each of its longer words by itself, since a file name often
     * holds only a part of it, such as the author's last name. Short words such as "the" and "of" are only
     * taken out as part of the whole text, because a title may well hold them too. If nothing would be left,
     * the texts stay.
     *
     * @param notTheTitle texts to take out of the name, such as the author and the series; blank ones are
     *        ignored
     */
    public String suggestBookTitle(String... notTheTitle) {
        String name = file.getName();
        int extensionStart = name.lastIndexOf('.');
        String baseName = extensionStart > 0 ? name.substring(0, extensionStart) : name;
        String wholeName = tidy(baseName.replace('_', ' '));

        String title = wholeName;
        for (String text : notTheTitle) {
            if (text.isBlank()) {
                continue;
            }
            title = wholeWords(text.strip()).matcher(title).replaceAll(" ");
            for (String word : WORD_BREAK.split(text)) {
                if (word.length() >= SHORTEST_WORD_TAKEN_OUT_ALONE) {
                    title = wholeWords(word).matcher(title).replaceAll(" ");
                }
            }
        }
        title = tidy(title);
        return title.isEmpty() ? wholeName : title;
    }

    /**
     * Returns a pattern that matches a text where it stands as whole words, without regard to case, so that
     * the author "Li" is not found inside "Alice".
     */
    private static Pattern wholeWords(String text) {
        return Pattern.compile("(?<![\\p{L}\\p{N}])" + Pattern.quote(text) + "(?![\\p{L}\\p{N}])",
                Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    }

    /**
     * Returns a name without what does not belong to a title: empty brackets, separators at its ends or
     * twice in a row, a leading track number and repeated spaces.
     */
    private static String tidy(String name) {
        String tidied = EMPTY_BRACKETS.matcher(name).replaceAll(" ");
        tidied = REPEATED_SEPARATOR.matcher(tidied).replaceAll("$1");
        tidied = LOOSE_SEPARATORS.matcher(tidied).replaceAll("");
        tidied = LEADING_TRACK_NUMBER.matcher(tidied).replaceFirst("");
        tidied = LOOSE_SEPARATORS.matcher(tidied).replaceAll("");
        return tidied.replaceAll("\\s+", " ");
    }

    /**
     * Returns the file name, which is how the file is shown in lists.
     */
    @Override
    public String toString() {
        return file.getName();
    }
}
