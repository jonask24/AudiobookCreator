package com.jk24.audiobookcreator.processing;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ws.schild.jave.EncoderException;
import ws.schild.jave.MultimediaObject;
import ws.schild.jave.info.AudioInfo;
import ws.schild.jave.info.MultimediaInfo;

import java.io.File;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * What is known about the audio in a file: its format and its length.
 *
 * @param durationMillis the length of the audio in milliseconds; 0 or less if it is not known
 */
record AudioFileInfo(File file, AudioFormat format, long durationMillis) {
    private static final Logger logger = LoggerFactory.getLogger(AudioFileInfo.class);

    /** Identifies one version of a file, so that a changed file is read again. */
    private record CacheKey(String path, long size, long lastModified) {
    }

    private static final Map<CacheKey, AudioFileInfo> cache = new ConcurrentHashMap<>();

    // Reading a file starts a program and waits for it. A few threads of their own read many files quickly
    // without taking the threads that the rest of the application shares.
    private static final int READER_THREADS = Math.min(8, Runtime.getRuntime().availableProcessors());
    private static final ExecutorService readers = Executors.newFixedThreadPool(READER_THREADS, new ReaderThreads());

    /**
     * Returns whether the length of the audio is known.
     */
    boolean hasKnownDuration() {
        return durationMillis > 0;
    }

    /**
     * Reads the audio information of every file, several files at a time.
     *
     * @return the information in the order of the files
     */
    static List<AudioFileInfo> readAll(List<File> files) {
        List<CompletableFuture<AudioFileInfo>> reads = files.stream()
                .map(file -> CompletableFuture.supplyAsync(() -> read(file), readers))
                .toList();
        return reads.stream().map(CompletableFuture::join).toList();
    }

    /**
     * Reads the audio information of a file. What was read is remembered, so a file is only read again after
     * it has changed. A file that cannot be read gives a result where everything is unknown, and is read
     * again the next time.
     */
    static AudioFileInfo read(File file) {
        CacheKey key = new CacheKey(file.getAbsolutePath(), file.length(), file.lastModified());
        AudioFileInfo remembered = cache.get(key);
        if (remembered != null) {
            return remembered;
        }
        try {
            AudioFileInfo info = readFromFile(file);
            cache.put(key, info);
            return info;
        } catch (EncoderException | RuntimeException e) {
            // The whole exception: the ones of the library often come without a message
            logger.warn("Could not read audio information from {}: {}", file.getName(), e.toString());
            return new AudioFileInfo(file, AudioFormat.UNKNOWN, 0);
        }
    }

    /**
     * Lets ffmpeg describe the file and takes the format and the length of its audio from the description.
     */
    private static AudioFileInfo readFromFile(File file) throws EncoderException {
        MultimediaInfo info = new MultimediaObject(file).getInfo();
        AudioInfo audio = info.getAudio();
        if (audio == null) {
            return new AudioFileInfo(file, AudioFormat.UNKNOWN, 0);
        }
        // Raw AAC files have no header with length or bit rate; what ffmpeg reports for them is a guess
        if ("aac".equalsIgnoreCase(info.getFormat())) {
            return new AudioFileInfo(file, new AudioFormat(audio.getSamplingRate(), audio.getChannels(), 0), 0);
        }
        return new AudioFileInfo(file,
                new AudioFormat(audio.getSamplingRate(), audio.getChannels(), audio.getBitRate()),
                info.getDuration());
    }

    /**
     * Names the threads that read files and lets them end with the application.
     */
    private static final class ReaderThreads implements ThreadFactory {
        private final AtomicInteger count = new AtomicInteger();

        @Override
        public Thread newThread(Runnable runnable) {
            Thread thread = new Thread(runnable, "audio-info-" + count.incrementAndGet());
            thread.setDaemon(true);
            return thread;
        }
    }
}
