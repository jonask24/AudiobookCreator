package com.jk24.audiobookcreator.ui.style;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * How large the user interface is drawn. Every size in the interface, in the
 * Java code as in the stylesheet, is written for the design and multiplied by
 * the one factor here: text, icons, frames, gaps and the window alike. The
 * whole interface therefore grows or shrinks in step when the factor is
 * changed.
 * <p>
 * The Java code passes its sizes through {@link #of(double)}. The stylesheet
 * is written in the pixels of the design and is scaled as it is loaded.
 * JavaFX places what it lays out on whole pixels, so a size that the factor
 * makes fractional does not blur the layout.
 */
public final class UiScale {

    /** How many times larger than its design the interface is drawn. */
    public static final double FACTOR = 1.2;

    private static final Pattern PIXELS = Pattern.compile("(\\d*\\.?\\d+)px");
    private static final int DECIMALS = 3;

    private UiScale() {
    }

    /**
     * Returns the size that a size of the design is drawn in.
     *
     * @param designPixels a size in the pixels of the design
     */
    public static double of(double designPixels) {
        return designPixels * FACTOR;
    }

    /**
     * Returns a stylesheet with every size in pixels multiplied by the factor.
     *
     * @param stylesheet the text of a stylesheet written in the pixels of the design
     */
    static String scaleStylesheet(String stylesheet) {
        Matcher size = PIXELS.matcher(stylesheet);
        StringBuilder scaled = new StringBuilder();
        while (size.find()) {
            BigDecimal pixels = new BigDecimal(size.group(1)).multiply(BigDecimal.valueOf(FACTOR))
                    .setScale(DECIMALS, RoundingMode.HALF_UP).stripTrailingZeros();
            size.appendReplacement(scaled, pixels.toPlainString() + "px");
        }
        size.appendTail(scaled);
        return scaled.toString();
    }
}
