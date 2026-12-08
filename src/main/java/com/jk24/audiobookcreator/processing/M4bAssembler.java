package com.jk24.audiobookcreator.processing;

import com.jk24.audiobookcreator.model.Audiobook;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CancellationException;
import java.util.function.DoubleConsumer;

/**
 * Builds the finished M4B file from already encoded AAC parts. ffmpeg joins
 * the parts without encoding them again and writes title, author, series,
 * book number and cover in the same pass, for files of any size.
 * <p>
 * Tags that the audiobook leaves empty are taken from the first part, so an
 * audiobook made from tagged files keeps what they say. A book made from a
 * single file keeps the chapters of that file too. The chapters of one file
 * among several would only cover that file, so a book made from several
 * files has no chapters.
 */
final class M4bAssembler {
    private static final String PART_LIST_NAME = "parts.txt";
    private static final String TAG_FILE_NAME = "tags.txt";

    /** The first line of a file of tags in the format ffmpeg reads. */
    private static final String TAG_FILE_HEADER = ";FFMETADATA1";

    /** Characters that end or start something in a file of tags, and are written with a backslash before them. */
    private static final String SPECIAL_IN_TAG_FILE = "=;#\\\n";

    /** The key under which ffmpeg reports how many bytes it has written. */
    private static final String WRITTEN_BYTES = "total_size";

    // The inputs ffmpeg is given, by their position on the command line
    private static final String ALL_PARTS = "0";
    private static final String FIRST_PART = "1";
    private static final String TAG_FILE = "2";
    private static final String COVER = "3";
    private static final String NO_INPUT = "-1";

    private M4bAssembler() {
    }

    /**
     * Joins the parts in order into the output file and adds the audiobook's tags and cover. All parts must
     * have the same sampling rate and channel count.
     *
     * @param workDirectory directory for the files ffmpeg needs besides the parts
     * @param cover an image prepared by {@link CoverArt}, or null for no cover
     * @param progress receives the written share of the file, from 0.0 to 1.0
     * @throws CancellationException if ffmpeg was stopped
     * @throws IOException if the file could not be written; an unfinished output file may be left behind
     */
    static void assemble(FfmpegRunner ffmpeg, List<File> parts, File workDirectory, File outputFile,
                         Audiobook audiobook, File cover, DoubleConsumer progress) throws IOException {
        if (parts.isEmpty()) {
            throw new IOException("No audio to write");
        }
        File partList = new File(workDirectory, PART_LIST_NAME);
        Files.writeString(partList.toPath(), partListContent(parts), StandardCharsets.UTF_8);
        File tagFile = new File(workDirectory, TAG_FILE_NAME);
        Files.writeString(tagFile.toPath(), tagFileContent(audiobook), StandardCharsets.UTF_8);

        long totalSize = Math.max(1, parts.stream().mapToLong(File::length).sum());
        boolean keepChapters = parts.size() == 1;
        ffmpeg.run(buildArguments(partList, parts.get(0), tagFile, cover, keepChapters, outputFile), (key, value) -> {
            if (key.equals(WRITTEN_BYTES)) {
                progress.accept(writtenShare(value, totalSize));
            }
        });
    }

    /**
     * Builds the list of parts in the format of ffmpeg's concat demuxer.
     * Paths are wrapped in single quotes; a quote inside a path is written as {@code '\''}.
     */
    static String partListContent(List<File> parts) {
        StringBuilder content = new StringBuilder();
        for (File part : parts) {
            content.append("file '")
                    .append(part.getAbsolutePath().replace("'", "'\\''"))
                    .append("'\n");
        }
        return content.toString();
    }

    /**
     * Builds the file of tags that ffmpeg reads: title, author, series and book number. A tag the audiobook
     * leaves empty is left out, so that the value of the first part is kept. The tags go through a file and
     * not through the command line, where a quotation mark in a title is not safe on every system.
     */
    static String tagFileContent(Audiobook audiobook) {
        StringBuilder content = new StringBuilder(TAG_FILE_HEADER).append('\n');
        appendTag(content, "title", audiobook.getTitle());
        appendTag(content, "artist", audiobook.getAuthor());
        appendTag(content, "album", audiobook.getSeries());
        if (audiobook.hasBookNumber()) {
            appendTag(content, "track", String.valueOf(audiobook.getBookNumber()));
        }
        return content.toString();
    }

    private static void appendTag(StringBuilder content, String key, String value) {
        if (value.isEmpty()) {
            return;
        }
        content.append(key).append('=');
        for (char character : value.toCharArray()) {
            if (SPECIAL_IN_TAG_FILE.indexOf(character) >= 0) {
                content.append('\\');
            }
            content.append(character);
        }
        content.append('\n');
    }

    /**
     * Builds the ffmpeg arguments for joining the parts.
     *
     * @param cover an image to embed as cover art, or null for none
     * @param keepChapters whether the chapters of the first part become the chapters of the audiobook
     */
    static List<String> buildArguments(
            File partList, File firstPart, File tagFile, File cover, boolean keepChapters, File outputFile) {

        List<String> arguments = new ArrayList<>(List.of(
                "-y",
                "-f", "concat", "-safe", "0", "-i", partList.getAbsolutePath(),
                "-i", firstPart.getAbsolutePath(),
                "-f", "ffmetadata", "-i", tagFile.getAbsolutePath()));
        if (cover != null) {
            arguments.addAll(List.of("-i", cover.getAbsolutePath()));
        }

        arguments.addAll(List.of("-map", ALL_PARTS + ":a", "-c:a", "copy"));
        if (cover != null) {
            arguments.addAll(List.of("-map", COVER + ":v", "-c:v", "copy", "-disposition:v:0", "attached_pic"));
        }

        // ffmpeg keeps the first value it is given for a tag: the audiobook's own tags, then those of the first part
        arguments.addAll(List.of("-map_metadata", TAG_FILE, "-map_metadata", FIRST_PART));
        arguments.addAll(List.of("-map_chapters", keepChapters ? FIRST_PART : NO_INPUT));
        arguments.addAll(List.of("-f", "ipod", outputFile.getAbsolutePath()));
        return arguments;
    }

    /**
     * Returns the share of the whole that the written bytes are, from 0.0 to 1.0, or 0.0 if ffmpeg reports
     * no number.
     */
    private static double writtenShare(String writtenBytes, long totalBytes) {
        try {
            return Math.max(0.0, Math.min(1.0, (double) Long.parseLong(writtenBytes) / totalBytes));
        } catch (NumberFormatException e) {
            return 0.0;
        }
    }
}
