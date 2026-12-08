package com.jk24.audiobookcreator.processing;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ws.schild.jave.process.ffmpeg.DefaultFFMPEGLocator;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.function.BiConsumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Runs the ffmpeg program that comes with the application, for one
 * audiobook. All the runs of a runner can be stopped at once.
 * <p>
 * ffmpeg is told to report its progress as lines of the form key=value, on
 * the stream it also writes its error messages to. A run hands the progress
 * to its caller and keeps the other lines: they are ffmpeg's own account of
 * what went wrong, and become the message of the failure.
 */
final class FfmpegRunner {
    private static final Logger logger = LoggerFactory.getLogger(FfmpegRunner.class);

    /** For every run: ask nothing on standard input, print errors only, report progress as key=value lines. */
    private static final List<String> COMMON_OPTIONS =
            List.of("-nostdin", "-loglevel", "error", "-nostats", "-progress", "pipe:2");

    private static final Pattern PROGRESS_LINE = Pattern.compile("([a-z0-9_]+)=(.*)");

    /** What ffmpeg writes before a message to tell which of its parts speaks, as in "[in#0 @ 0x7f3a] ". */
    private static final Pattern SPEAKER = Pattern.compile("^(\\[[^\\]]*\\]\\s*)+");

    // ffmpeg names the cause first and what followed from it afterwards, so the first messages are the ones
    // to show
    private static final int MESSAGES_SHOWN = 2;

    // A stopped ffmpeg ends within a second; one that does not is ended by force
    private static final long EXIT_TIMEOUT_SECONDS = 5;

    // Every ffmpeg that is running, for any audiobook, so that none is left running when the application ends
    private static final Set<Process> allRunning = ConcurrentHashMap.newKeySet();

    static {
        Runtime.getRuntime().addShutdownHook(
                new Thread(() -> allRunning.forEach(Process::destroy), "ffmpeg-shutdown"));
    }

    private static String executablePath;

    private final Set<Process> running = ConcurrentHashMap.newKeySet();
    private volatile boolean stopped;

    /**
     * Runs ffmpeg and returns when it has ended.
     *
     * @param arguments what ffmpeg is to do, after the options that every run gets
     * @param progress receives the key and the value of every line of ffmpeg's progress reports, on the
     *        calling thread
     * @throws CancellationException if the runner was stopped, before or during the run
     * @throws IOException if ffmpeg could not be started, or ended with a failure; the message is what
     *         ffmpeg said about it
     */
    void run(List<String> arguments, BiConsumer<String, String> progress) throws IOException {
        if (stopped) {
            throw new CancellationException("ffmpeg was stopped");
        }
        List<String> command = new ArrayList<>();
        command.add(executablePath());
        command.addAll(COMMON_OPTIONS);
        command.addAll(arguments);

        Process ffmpeg = new ProcessBuilder(command).redirectErrorStream(true).start();
        running.add(ffmpeg);
        allRunning.add(ffmpeg);
        try {
            if (stopped) {
                // Stopped between the check above and the start
                ffmpeg.destroy();
            }
            List<String> messages = readOutput(ffmpeg, progress);
            int exitCode = ffmpeg.waitFor();
            if (stopped) {
                throw new CancellationException("ffmpeg was stopped");
            }
            if (exitCode != 0) {
                throw new IOException(describeFailure(exitCode, messages));
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new CancellationException("Interrupted while ffmpeg was running");
        } finally {
            end(ffmpeg);
            running.remove(ffmpeg);
            allRunning.remove(ffmpeg);
        }
    }

    /**
     * Stops every run that is under way and lets no new one start. The runs end with a
     * {@link CancellationException}, each after its ffmpeg has ended.
     */
    void stop() {
        stopped = true;
        running.forEach(Process::destroy);
    }

    /**
     * Reads what ffmpeg prints until it closes the stream, which it does when it ends.
     *
     * @return the first messages among the lines, each one once and without the name of the part of ffmpeg
     *         that wrote it
     */
    private List<String> readOutput(Process ffmpeg, BiConsumer<String, String> progress) throws IOException {
        // ffmpeg is given nothing on its standard input
        ffmpeg.getOutputStream().close();

        List<String> messages = new ArrayList<>();
        try (BufferedReader output = new BufferedReader(
                new InputStreamReader(ffmpeg.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = output.readLine()) != null) {
                Matcher progressLine = PROGRESS_LINE.matcher(line);
                if (progressLine.matches()) {
                    progress.accept(progressLine.group(1), progressLine.group(2));
                } else if (!line.isBlank()) {
                    logger.debug("ffmpeg: {}", line);
                    String message = SPEAKER.matcher(line.strip()).replaceFirst("");
                    if (messages.size() < MESSAGES_SHOWN && !messages.contains(message)) {
                        messages.add(message);
                    }
                }
            }
        } catch (IOException e) {
            // Stopping ffmpeg closes the stream under the reader
            if (!stopped) {
                throw e;
            }
        }
        return messages;
    }

    private static String describeFailure(int exitCode, List<String> messages) {
        return messages.isEmpty()
                ? "ffmpeg ended with exit code " + exitCode
                : String.join(" ", messages);
    }

    /**
     * Makes sure that ffmpeg has ended before the caller goes on, so that nothing is still writing to the
     * files the caller may be about to remove.
     */
    private static void end(Process ffmpeg) {
        if (!ffmpeg.isAlive()) {
            return;
        }
        ffmpeg.destroy();
        boolean interrupted = false;
        try {
            if (!ffmpeg.waitFor(EXIT_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                logger.warn("ffmpeg did not end when asked to and is ended by force");
                ffmpeg.destroyForcibly().waitFor(EXIT_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            }
        } catch (InterruptedException e) {
            interrupted = true;
            ffmpeg.destroyForcibly();
        }
        if (interrupted) {
            Thread.currentThread().interrupt();
        }
    }

    /**
     * Returns the location of the ffmpeg program. The first call unpacks the program that comes with the
     * application for this system.
     *
     * @throws IOException if the application has no ffmpeg for this system
     */
    private static synchronized String executablePath() throws IOException {
        if (executablePath == null) {
            try {
                executablePath = new DefaultFFMPEGLocator().getExecutablePath();
            } catch (RuntimeException e) {
                throw new IOException("The ffmpeg program is not available for this system: " + e.getMessage(), e);
            }
        }
        return executablePath;
    }
}
