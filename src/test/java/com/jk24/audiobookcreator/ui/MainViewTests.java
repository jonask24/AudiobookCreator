package com.jk24.audiobookcreator.ui;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests for how the main view shares its width between the editor and the processing panel.
 */
public class MainViewTests {
    private static final double PRECISION = 1e-9;

    @Test
    public void editorGetsTheWantedWidthWhenThereIsRoom() {
        // 500 for the editor, 10 for the divider and 490 for the other side: the middle of the divider is at 505
        assertEquals(0.505, MainView.dividerPosition(1000, 10, 500, 400, 300), PRECISION);
    }

    @Test
    public void editorGivesWayWhenTheOtherSideNeedsTheRoom() {
        // The other side needs 450 of 900, the divider 10, which leaves 440 for the editor
        assertEquals((440 + 5) / 900.0, MainView.dividerPosition(900, 10, 500, 400, 450), PRECISION);
    }

    @Test
    public void editorIsNeverNarrowerThanItsSmallestWidth() {
        assertEquals((400 + 5) / 700.0, MainView.dividerPosition(700, 10, 500, 400, 450), PRECISION);
    }
}
