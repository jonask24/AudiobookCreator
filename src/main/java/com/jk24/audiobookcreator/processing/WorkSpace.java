package com.jk24.audiobookcreator.processing;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.FileStore;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/**
 * Finds room for the work directories of all the audiobooks that are
 * processed, and keeps count of the room that is promised to them.
 * <p>
 * An audiobook asks for its room before it starts, when the audiobooks
 * before it may not have written anything yet. The free space of that moment
 * says too much, so what the others have been promised and not yet filled is
 * taken off it. While an audiobook writes its parts they count twice, as
 * promised and as written; the count errs on the side of asking for too much
 * room, never too little.
 */
final class WorkSpace {
    private static final Logger logger = LoggerFactory.getLogger(WorkSpace.class);

    private final Path tempDirectory;
    private final Map<FileStore, Long> promised = new HashMap<>();

    /**
     * Creates a work space that uses the system's directory for temporary files.
     */
    WorkSpace() {
        this(Path.of(System.getProperty("java.io.tmpdir")));
    }

    /**
     * Creates a work space with a directory of its own for temporary files.
     *
     * @param tempDirectory the directory that work directories are placed in when they fit there
     */
    WorkSpace(Path tempDirectory) {
        this.tempDirectory = tempDirectory;
    }

    /**
     * Finds room for the parts of an audiobook and for its finished file, and promises it to the audiobook.
     *
     * @param audioBytes the estimated size of the encoded audio
     * @param outputDirectory the directory the finished file is saved in
     * @return the room; closing it gives back what has not been given back before
     * @throws IOException if there is not enough free space, with a message for the user
     */
    synchronized Room claim(long audioBytes, Path outputDirectory) throws IOException {
        long bytesNeeded = WorkDirectoryLocation.bytesNeeded(audioBytes);

        FileStore tempStore;
        FileStore outputStore;
        long tempFree;
        long outputFree;
        try {
            tempStore = Files.getFileStore(tempDirectory);
            outputStore = Files.getFileStore(outputDirectory);
            tempFree = tempStore.getUsableSpace() - promised.getOrDefault(tempStore, 0L);
            outputFree = outputStore.getUsableSpace() - promised.getOrDefault(outputStore, 0L);
        } catch (IOException e) {
            logger.warn("Could not check the free space, continuing without the check: {}", e.getMessage());
            return new Room(tempDirectory, null, 0, null, 0);
        }

        WorkDirectoryLocation location =
                WorkDirectoryLocation.choose(bytesNeeded, tempFree, outputFree, tempStore.equals(outputStore));
        boolean inTempDirectory = location == WorkDirectoryLocation.TEMP_DIRECTORY;
        Room room = new Room(inTempDirectory ? tempDirectory : outputDirectory,
                inTempDirectory ? tempStore : outputStore, bytesNeeded, outputStore, bytesNeeded);
        promise(room.partsStore, room.partsBytes);
        promise(room.outputStore, room.outputBytes);
        return room;
    }

    private void promise(FileStore store, long bytes) {
        promised.merge(store, bytes, Long::sum);
    }

    private synchronized void giveBack(FileStore store, long bytes) {
        if (store != null && bytes > 0) {
            promised.computeIfPresent(store, (key, total) -> total - bytes > 0 ? total - bytes : null);
        }
    }

    /**
     * The room one audiobook has been promised: for its parts and for its finished file.
     */
    final class Room implements AutoCloseable {
        private final Path workDirectoryParent;
        private final FileStore partsStore;
        private final FileStore outputStore;
        private long partsBytes;
        private long outputBytes;

        private Room(Path workDirectoryParent, FileStore partsStore, long partsBytes,
                     FileStore outputStore, long outputBytes) {
            this.workDirectoryParent = workDirectoryParent;
            this.partsStore = partsStore;
            this.partsBytes = partsBytes;
            this.outputStore = outputStore;
            this.outputBytes = outputBytes;
        }

        /**
         * Returns the directory to create the work directory in.
         */
        Path workDirectoryParent() {
            return workDirectoryParent;
        }

        /**
         * Tells that the parts are written. Their room is no longer a promise: it shows in the free space.
         */
        void partsWritten() {
            giveBack(partsStore, partsBytes);
            partsBytes = 0;
        }

        /**
         * Gives back the room that is still promised, when the audiobook is finished or has given up.
         */
        @Override
        public void close() {
            partsWritten();
            giveBack(outputStore, outputBytes);
            outputBytes = 0;
        }
    }
}
