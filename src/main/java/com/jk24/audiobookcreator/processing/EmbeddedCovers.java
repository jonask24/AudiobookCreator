package com.jk24.audiobookcreator.processing;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ws.schild.jave.EncoderException;
import ws.schild.jave.MultimediaObject;
import ws.schild.jave.info.VideoInfo;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Finds the cover images that audiobook files carry inside them, so that an
 * audiobook made from such a file can be given the cover it already has.
 * <p>
 * A cover is written to a file of its own, since images are handled as
 * files everywhere else. The files are kept until this object is closed: an
 * audiobook that is processed later still needs the cover that was chosen
 * for it.
 * <p>
 * Only M4B files are searched. An M4B file is a whole book or a large part
 * of one, while a book in many small files would have every one of them
 * searched for what is mostly the same picture.
 */
public final class EmbeddedCovers implements AutoCloseable {
    private static final Logger logger = LoggerFactory.getLogger(EmbeddedCovers.class);

    private static final String AUDIOBOOK_EXTENSION = ".m4b";
    private static final String DIRECTORY_PREFIX = "audiobookcreator-covers-";

    // The names ffmpeg gives the two picture formats that are written out as they are, without loss
    private static final String JPEG_CODEC = "mjpeg";
    private static final String PNG_CODEC = "png";

    /** Identifies one version of a file, so that a changed file is searched again. */
    private record Source(String path, long size, long lastModified) {
    }

    private final FfmpegRunner ffmpeg = new FfmpegRunner();

    // What was found in each file that has been searched: its cover, or nothing if it has none
    private final Map<Source, Optional<File>> found = new HashMap<>();

    // Every cover written so far, to give files that carry the same picture the same cover
    private final List<File> covers = new ArrayList<>();

    // The directory the covers are written to; created when the first cover is found
    private Path directory;

    /**
     * Checks by file name extension whether a file is one that is searched for a cover.
     */
    public static boolean mayHoldCover(File audioFile) {
        return audioFile.getName().toLowerCase(Locale.ROOT).endsWith(AUDIOBOOK_EXTENSION);
    }

    /**
     * Returns the covers that the given files carry, in the order of the files. Files that are not searched,
     * that have no cover or that cannot be read give none, and a picture that several files carry is
     * returned once. A file is only searched the first time it is asked about, unless it has changed.
     * <p>
     * Searching a file runs ffmpeg and waits for it, so this must not be called on the user interface
     * thread.
     */
    public synchronized List<File> coversOf(List<File> audioFiles) {
        List<File> result = new ArrayList<>();
        for (File audioFile : audioFiles) {
            File cover = mayHoldCover(audioFile) ? coverOf(audioFile) : null;
            if (cover != null && !result.contains(cover)) {
                result.add(cover);
            }
        }
        return result;
    }

    /**
     * Returns the cover of a file, or null if it has none or cannot be read. A file that cannot be read is
     * searched again the next time.
     */
    private File coverOf(File audioFile) {
        Source source = new Source(audioFile.getAbsolutePath(), audioFile.length(), audioFile.lastModified());
        Optional<File> known = found.get(source);
        if (known != null) {
            return known.orElse(null);
        }
        try {
            File cover = extract(audioFile);
            found.put(source, Optional.ofNullable(cover));
            return cover;
        } catch (IOException | EncoderException | RuntimeException e) {
            // The whole exception: the ones of the library often come without a message
            logger.warn("Could not read the cover of {}: {}", audioFile.getName(), e.toString());
            return null;
        }
    }

    /**
     * Writes the picture that a file carries to a file of its own. A JPEG or a PNG is written as it is;
     * a picture in another format becomes a PNG.
     *
     * @return the written file, the file of an earlier cover with the same content, or null if the file
     *         carries no picture
     */
    private File extract(File audioFile) throws IOException, EncoderException {
        VideoInfo picture = new MultimediaObject(audioFile).getInfo().getVideo();
        if (picture == null) {
            return null;
        }
        String codec = picture.getDecoder() == null ? "" : picture.getDecoder();
        boolean jpeg = codec.startsWith(JPEG_CODEC);
        boolean writtenAsItIs = jpeg || codec.startsWith(PNG_CODEC);

        if (directory == null) {
            directory = Files.createTempDirectory(DIRECTORY_PREFIX);
        }
        // Numbered, since files in different folders may have the same name
        String name = audioFile.getName();
        String baseName = name.substring(0, name.length() - AUDIOBOOK_EXTENSION.length());
        File cover = directory.resolve((covers.size() + 1) + " " + baseName + (jpeg ? ".jpg" : ".png")).toFile();

        List<String> arguments = new ArrayList<>(List.of(
                "-y", "-i", audioFile.getAbsolutePath(), "-map", "0:v:0", "-frames:v", "1"));
        if (writtenAsItIs) {
            arguments.addAll(List.of("-c:v", "copy"));
        }
        arguments.add(cover.getAbsolutePath());
        ffmpeg.run(arguments, (key, value) -> { });

        for (File earlier : covers) {
            if (Files.mismatch(earlier.toPath(), cover.toPath()) < 0) {
                Files.delete(cover.toPath());
                return earlier;
            }
        }
        covers.add(cover);
        logger.debug("Found a cover in {}", audioFile.getName());
        return cover;
    }

    /**
     * Removes the files of the covers. A search that is under way is stopped, and no cover can be found
     * afterwards.
     */
    @Override
    public void close() {
        ffmpeg.stop();
        synchronized (this) {
            for (File cover : covers) {
                delete(cover.toPath());
            }
            covers.clear();
            found.clear();
            if (directory != null) {
                delete(directory);
                directory = null;
            }
        }
    }

    private static void delete(Path path) {
        try {
            Files.deleteIfExists(path);
        } catch (IOException e) {
            logger.warn("Could not delete {}: {}", path, e.getMessage());
        }
    }
}
