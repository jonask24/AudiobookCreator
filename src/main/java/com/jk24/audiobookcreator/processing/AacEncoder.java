package com.jk24.audiobookcreator.processing;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.concurrent.CancellationException;
import java.util.function.IntConsumer;

/**
 * Encodes one audio file to AAC, as a part of an audiobook. The part is an
 * M4A file: AAC audio in an MP4 container, which the parts of an audiobook
 * can be joined from without being encoded again.
 */
final class AacEncoder {

    /**
     * The algorithm the AAC encoder uses. It is named here instead of being
     * left to ffmpeg, whose default, "twoloop", takes more than twice as
     * long. Naming it also keeps the result the same if the default changes.
     */
    private static final String AAC_CODER = "fast";

    /** The key under which ffmpeg reports how much audio it has written, in microseconds. */
    private static final String WRITTEN_MICROSECONDS = "out_time_us";

    private static final int MICROSECONDS_PER_MILLISECOND = 1000;
    private static final int DONE_PERMIL = 1000;

    private AacEncoder() {
    }

    /**
     * Encodes the audio of a file to a part in the given format. Pictures, subtitles and other streams in
     * the file are left out; its tags and chapters are kept.
     *
     * @param progressPermil receives how far the encoding has come, in thousandths, whenever ffmpeg
     *        reports it; nothing is reported for a file of unknown length
     * @throws CancellationException if ffmpeg was stopped
     * @throws IOException if the file could not be encoded; the message is what ffmpeg said about it
     */
    static void encode(FfmpegRunner ffmpeg, AudioFileInfo input, File part, AudioFormat format,
                       IntConsumer progressPermil) throws IOException {

        List<String> arguments = List.of(
                "-y", "-i", input.file().getAbsolutePath(),
                "-vn", "-sn", "-dn",
                "-c:a", "aac", "-aac_coder", AAC_CODER,
                "-b:a", String.valueOf(format.bitRate()),
                "-ac", String.valueOf(format.channels()),
                "-ar", String.valueOf(format.samplingRate()),
                "-f", "ipod", part.getAbsolutePath());

        ffmpeg.run(arguments, (key, value) -> {
            if (key.equals(WRITTEN_MICROSECONDS) && input.hasKnownDuration()) {
                progressPermil.accept(permil(value, input.durationMillis()));
            }
        });

        if (part.length() == 0) {
            throw new IOException("No audio was written");
        }
    }

    /**
     * Returns how far the written audio reaches into the whole, in thousandths, or 0 if ffmpeg reports no
     * number yet.
     */
    private static int permil(String writtenMicroseconds, long durationMillis) {
        try {
            long writtenMillis = Long.parseLong(writtenMicroseconds) / MICROSECONDS_PER_MILLISECOND;
            return (int) Math.max(0, Math.min(DONE_PERMIL, writtenMillis * DONE_PERMIL / durationMillis));
        } catch (NumberFormatException e) {
            // ffmpeg writes "N/A" until the first audio is written
            return 0;
        }
    }
}
