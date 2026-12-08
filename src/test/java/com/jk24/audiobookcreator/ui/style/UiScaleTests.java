package com.jk24.audiobookcreator.ui.style;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests for the scaling of the sizes of the user interface.
 */
public class UiScaleTests {
    private static final Pattern PIXELS = Pattern.compile("(\\d*\\.?\\d+)px");
    private static final double PRECISION = 0.001;

    @Test
    public void sizesKeepTheirProportions() {
        assertEquals(0, UiScale.of(0), PRECISION);
        assertEquals(2 * UiScale.of(10), UiScale.of(20), PRECISION);
        assertEquals(UiScale.of(10) + UiScale.of(4), UiScale.of(14), PRECISION);
    }

    @Test
    public void everySizeInPixelsInAStylesheetIsMultipliedByTheFactor() {
        String scaled = UiScale.scaleStylesheet(
                ".card { -fx-padding: 12px 14px; -fx-border-width: 1px; -fx-font-size: 11.5px; }");

        List<Double> sizes = pixels(scaled);
        assertEquals(4, sizes.size());
        assertEquals(12 * UiScale.FACTOR, sizes.get(0), PRECISION);
        assertEquals(14 * UiScale.FACTOR, sizes.get(1), PRECISION);
        assertEquals(1 * UiScale.FACTOR, sizes.get(2), PRECISION);
        assertEquals(11.5 * UiScale.FACTOR, sizes.get(3), PRECISION);
    }

    @Test
    public void everythingElseInAStylesheetIsLeftAsItIs() {
        String stylesheet = ".tooltip { -fx-opacity: 0; -fx-show-delay: 500ms; -fx-fill: -color-text; }";

        assertEquals(stylesheet, UiScale.scaleStylesheet(stylesheet));
    }

    private static List<Double> pixels(String stylesheet) {
        List<Double> sizes = new ArrayList<>();
        Matcher size = PIXELS.matcher(stylesheet);
        while (size.find()) {
            sizes.add(Double.parseDouble(size.group(1)));
        }
        return sizes;
    }
}
