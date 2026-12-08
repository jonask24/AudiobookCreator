package com.jk24.audiobookcreator.ui;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests for how file sizes are shown.
 */
public class FileSizeFormatterTests {
    private static final long MB = 1024L * 1024;

    @Test
    public void formatsEachUnit() {
        assertEquals("0 B", FileSizeFormatter.format(0));
        assertEquals("512 B", FileSizeFormatter.format(512));
        assertEquals("2 KB", FileSizeFormatter.format(2048));
        assertEquals("371 MB", FileSizeFormatter.format(371 * MB));
    }

    @Test
    public void gigabytesAreShownWithOneDecimal() {
        assertEquals("1.5 GB", FileSizeFormatter.format(1546 * MB));
        assertEquals("3.0 GB", FileSizeFormatter.format(3099 * MB));
    }

    @Test
    public void sizeThatWouldRoundToAThousandAndTwentyFourIsShownInTheNextUnit() {
        assertEquals("1023 B", FileSizeFormatter.format(1023));
        assertEquals("1 KB", FileSizeFormatter.format(1024));
        assertEquals("1023 KB", FileSizeFormatter.format(1023 * 1024));
        assertEquals("1 MB", FileSizeFormatter.format(MB - 1));
        assertEquals("1023 MB", FileSizeFormatter.format(1023 * MB));
        assertEquals("1.0 GB", FileSizeFormatter.format(1024 * MB - 1));
    }

    @Test
    public void negativeSizeIsShownAsZero() {
        assertEquals("0 B", FileSizeFormatter.format(-1));
    }
}
