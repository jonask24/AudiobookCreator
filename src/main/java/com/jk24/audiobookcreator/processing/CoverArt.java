package com.jk24.audiobookcreator.processing;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ws.schild.jave.EncoderException;
import ws.schild.jave.MultimediaObject;
import ws.schild.jave.info.VideoInfo;
import ws.schild.jave.info.VideoSize;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Prepares the image that becomes the cover of an audiobook: the square in
 * the middle of the chosen image, the same part that is shown as cover while
 * the audiobook is put together, in a format an M4B file can hold.
 */
final class CoverArt {
    private static final Logger logger = LoggerFactory.getLogger(CoverArt.class);

    private static final String CUT_COVER_NAME = "cover";

    /** Image formats that can be stored as cover art in an M4B file without being converted. */
    private static final List<String> STORABLE_EXTENSIONS = List.of(".jpg", ".jpeg", ".png", ".bmp");
    private static final List<String> JPEG_EXTENSIONS = List.of(".jpg", ".jpeg");

    // Keeps the square in the middle of an image: as wide and as high as the image's shorter side
    private static final String MIDDLE_SQUARE = "crop='min(iw,ih)':'min(iw,ih)'";
    // The quality a cut JPEG cover is written in, on ffmpeg's scale from 2 (best) to 31
    private static final String JPEG_QUALITY = "2";

    private CoverArt() {
    }

    /**
     * Returns the cover as it is stored in the M4B file. A square JPEG, PNG or BMP image is used as it is.
     * Any other image is cut, and converted where needed, into a new file in the work directory: a JPEG
     * stays a JPEG, and every other image becomes a PNG. Of an image with several frames, the first is used.
     *
     * @throws IOException if the image cannot be read as an image; the message is what ffmpeg said about it
     */
    static File prepare(FfmpegRunner ffmpeg, File image, File workDirectory) throws IOException {
        String name = image.getName().toLowerCase(Locale.ROOT);
        if (STORABLE_EXTENSIONS.stream().anyMatch(name::endsWith) && isSquare(image)) {
            return image;
        }

        boolean jpeg = JPEG_EXTENSIONS.stream().anyMatch(name::endsWith);
        File cut = new File(workDirectory, CUT_COVER_NAME + (jpeg ? ".jpg" : ".png"));
        List<String> arguments = new ArrayList<>(List.of(
                "-y", "-i", image.getAbsolutePath(), "-frames:v", "1", "-vf", MIDDLE_SQUARE));
        if (jpeg) {
            arguments.addAll(List.of("-q:v", JPEG_QUALITY));
        }
        arguments.add(cut.getAbsolutePath());
        ffmpeg.run(arguments, (key, value) -> { });
        return cut;
    }

    /**
     * Returns whether the image is known to be as wide as it is high; false if it is not, or cannot be read.
     */
    private static boolean isSquare(File image) {
        try {
            VideoInfo picture = new MultimediaObject(image).getInfo().getVideo();
            VideoSize size = picture == null ? null : picture.getSize();
            return size != null && size.getWidth() > 0 && size.getWidth() == size.getHeight();
        } catch (EncoderException | RuntimeException e) {
            logger.debug("Could not read the size of {}: {}", image.getName(), e.toString());
            return false;
        }
    }
}
