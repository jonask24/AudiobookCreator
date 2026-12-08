package com.jk24.audiobookcreator.processing;

import ws.schild.jave.process.ProcessWrapper;
import ws.schild.jave.process.ffmpeg.DefaultFFMPEGLocator;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Helpers for tests that need real audio files. They run the bundled ffmpeg.
 */
final class FfmpegTestSupport {

    private FfmpegTestSupport() {
    }

    /** Runs ffmpeg and returns what it printed. */
    static String run(String... arguments) throws Exception {
        try (ProcessWrapper ffmpeg = new DefaultFFMPEGLocator().createExecutor()) {
            for (String argument : arguments) {
                ffmpeg.addArgument(argument);
            }
            ffmpeg.execute();
            String output = new String(ffmpeg.getErrorStream().readAllBytes(), StandardCharsets.UTF_8);
            ffmpeg.getProcessExitCode(); // waits until ffmpeg has ended
            return output;
        }
    }

    /** Creates a file with a tone, in the given sampling rate and channel count. */
    static File createTone(Path file, int seconds, int samplingRate, int channels, String... outputOptions)
            throws Exception {
        String[] source = {"-f", "lavfi", "-i",
                "sine=frequency=440:sample_rate=" + samplingRate + ":duration=" + seconds,
                "-ac", String.valueOf(channels)};
        String[] arguments = new String[source.length + outputOptions.length + 2];
        System.arraycopy(source, 0, arguments, 0, source.length);
        System.arraycopy(outputOptions, 0, arguments, source.length, outputOptions.length);
        arguments[arguments.length - 2] = "-y";
        arguments[arguments.length - 1] = file.toString();
        run(arguments);
        return requireCreated(file);
    }

    /**
     * Creates a file that takes ffmpeg several seconds to encode but is quick to create and small: hours of
     * a tone in the format of a telephone line.
     */
    static File createLongTone(Path file, int hours) throws Exception {
        return createTone(file, hours * 3600, 8000, 1, "-c:a", "pcm_mulaw", "-f", "wav");
    }

    /** Creates an M4A file with a tone and the given number of chapters of one second each. */
    static File createToneWithChapters(Path file, int chapters) throws Exception {
        StringBuilder metadata = new StringBuilder(";FFMETADATA1\n");
        for (int chapter = 0; chapter < chapters; chapter++) {
            metadata.append("[CHAPTER]\nTIMEBASE=1/1000\nSTART=").append(chapter * 1000)
                    .append("\nEND=").append((chapter + 1) * 1000)
                    .append("\ntitle=Chapter ").append(chapter + 1).append('\n');
        }
        Path chapterFile = Files.writeString(file.resolveSibling(file.getFileName() + ".chapters.txt"), metadata);
        run("-f", "lavfi", "-i", "sine=frequency=440:sample_rate=22050:duration=" + chapters,
                "-i", chapterFile.toString(), "-map_metadata", "1", "-map_chapters", "1",
                "-c:a", "aac", "-f", "ipod", "-y", file.toString());
        return requireCreated(file);
    }

    /** Creates an audiobook file with a tone of one second and the given image as its cover. */
    static File createToneWithCover(Path file, File cover) throws Exception {
        run("-f", "lavfi", "-i", "sine=frequency=440:sample_rate=22050:duration=1", "-i", cover.getAbsolutePath(),
                "-map", "0:a", "-map", "1:v", "-c:a", "aac", "-c:v", "copy", "-disposition:v:0", "attached_pic",
                "-f", "ipod", "-y", file.toString());
        return requireCreated(file);
    }

    /** Returns how many chapters ffmpeg finds in the file. */
    static int countChapters(File file) throws Exception {
        return (int) describe(file).lines().filter(line -> line.strip().startsWith("Chapter #")).count();
    }

    /** Creates a small single-colour image; the format follows the file name extension. */
    static File createImage(Path file) throws Exception {
        return createImage(file, 16, 16);
    }

    /** Creates a single-colour image of the given size, in the format its file name ends with. */
    static File createImage(Path file, int width, int height) throws Exception {
        run("-f", "lavfi", "-i", "color=c=blue:s=" + width + "x" + height, "-frames:v", "1", "-y", file.toString());
        return requireCreated(file);
    }

    /** Reads the file's tags in ffmpeg's "key=value" metadata format. */
    static String readMetadata(File file, Path tempDir) throws Exception {
        Path dump = tempDir.resolve("metadata-" + System.nanoTime() + ".txt");
        run("-i", file.getAbsolutePath(), "-f", "ffmetadata", "-y", dump.toString());
        return Files.readString(dump);
    }

    /** Returns ffmpeg's description of the file's streams. */
    static String describe(File file) throws Exception {
        return run("-i", file.getAbsolutePath());
    }

    private static File requireCreated(Path file) throws Exception {
        if (!Files.exists(file) || Files.size(file) == 0) {
            throw new IllegalStateException("could not create " + file);
        }
        return file.toFile();
    }
}
