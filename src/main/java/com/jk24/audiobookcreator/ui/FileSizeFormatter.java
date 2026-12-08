package com.jk24.audiobookcreator.ui;

import java.util.Locale;

/**
 * Formats file sizes for display.
 */
final class FileSizeFormatter {
    private static final long UNIT_STEP = 1024;
    private static final double KB = UNIT_STEP;
    private static final double MB = KB * UNIT_STEP;
    private static final double GB = MB * UNIT_STEP;

    private FileSizeFormatter() {
    }

    /**
     * Formats a size in bytes as, for example, "512 KB", "371 MB" or "1.5 GB". A size that would round to
     * 1024 of a unit is shown in the next unit. A negative size is shown as "0 B".
     */
    static String format(long bytes) {
        if (bytes < 0) {
            return "0 B";
        }
        if (bytes < UNIT_STEP) {
            return bytes + " B";
        }
        if (Math.round(bytes / KB) < UNIT_STEP) {
            return Math.round(bytes / KB) + " KB";
        }
        if (Math.round(bytes / MB) < UNIT_STEP) {
            return Math.round(bytes / MB) + " MB";
        }
        // Whole gigabytes are too coarse for audiobooks: 1.5 GB and 2.4 GB would both show as "2 GB"
        return String.format(Locale.ROOT, "%.1f GB", bytes / GB);
    }
}
