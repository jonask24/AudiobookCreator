package com.jk24.audiobookcreator.processing;

import java.io.File;

/**
 * What processing an audiobook gave.
 *
 * @param file the finished M4B file
 * @param warning what the user should know about the file although it was written, for example that it
 *        has no cover because the chosen image could not be read; null if there is nothing to tell
 */
public record ProcessingResult(File file, String warning) {

    /**
     * Returns whether there is something the user should know about the file.
     */
    public boolean hasWarning() {
        return warning != null;
    }
}
