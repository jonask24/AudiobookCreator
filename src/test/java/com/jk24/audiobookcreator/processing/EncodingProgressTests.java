package com.jk24.audiobookcreator.processing;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for the combined progress of files that are encoded in parallel.
 */
public class EncodingProgressTests {

    /**
     * Three equally large files, two encoded at a time. When the first two
     * finish, the third has barely started. The total must not reach 100% at
     * that point and fall back afterwards; it must only ever grow.
     */
    @Test
    public void totalNeverMovesBackwardsWhenFilesFinish() {
        EncodingProgress progress = new EncodingProgress(new long[] {100, 100, 100});
        double previous = 0;

        for (int permil = 0; permil <= 1000; permil += 50) {
            progress.update(0, permil);
            progress.update(1, permil);
            previous = assertNotLower(previous, progress.fraction());
        }
        progress.complete(0);
        progress.complete(1);
        previous = assertNotLower(previous, progress.fraction());
        assertEquals(2.0 / 3.0, progress.fraction(), 1e-9);

        for (int permil = 0; permil <= 1000; permil += 50) {
            progress.update(2, permil);
            previous = assertNotLower(previous, progress.fraction());
        }
        progress.complete(2);
        assertEquals(1.0, progress.fraction(), 1e-9);
    }

    @Test
    public void countsTheFilesThatAreFullyEncoded() {
        EncodingProgress progress = new EncodingProgress(new long[] {100, 100, 100});
        assertEquals(0, progress.completedCount());

        progress.update(0, 999);
        progress.complete(1);
        progress.update(2, 1000);

        assertEquals(2, progress.completedCount());
    }

    @Test
    public void filesWithMoreWeightCountForMore() {
        EncodingProgress progress = new EncodingProgress(new long[] {900, 100});

        progress.complete(1);
        assertEquals(0.1, progress.fraction(), 1e-9);

        progress.update(0, 500);
        assertEquals(0.55, progress.fraction(), 1e-9);
    }

    @Test
    public void lowerValueForSameFileIsIgnored() {
        EncodingProgress progress = new EncodingProgress(new long[] {100});

        progress.update(0, 600);
        progress.update(0, 400);

        assertEquals(0.6, progress.fraction(), 1e-9);
    }

    @Test
    public void valuesOutsideTheRangeAreBroughtIntoIt() {
        EncodingProgress progress = new EncodingProgress(new long[] {100, 100});

        progress.update(0, -1);
        progress.update(1, 5000);

        assertEquals(0.5, progress.fraction(), 1e-9);
    }

    @Test
    public void emptyFilesStillCount() {
        EncodingProgress progress = new EncodingProgress(new long[] {0, 0});

        progress.complete(0);

        assertEquals(0.5, progress.fraction(), 1e-9);
    }

    private static double assertNotLower(double previous, double current) {
        assertTrue(current >= previous, "progress fell from " + previous + " to " + current);
        return current;
    }
}
