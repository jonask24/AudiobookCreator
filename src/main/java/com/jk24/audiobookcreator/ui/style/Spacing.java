package com.jk24.audiobookcreator.ui.style;

/**
 * The distances used between the parts of the user interface, in pixels as
 * they are drawn: each is a distance of the design scaled by {@link UiScale}.
 * Layouts use these instead of numbers of their own, so that gaps are the
 * same everywhere.
 */
public final class Spacing {

    /** Between rows of labeled fields, whose labels stick out above their frames. */
    public static final double FIELD_ROWS = UiScale.of(14);

    /** Between the parts of a view, and around the content of a view. */
    public static final double STANDARD = UiScale.of(10);

    /** Between parts that belong closely together, such as an icon and its text, or two lines about one thing. */
    public static final double SMALL = UiScale.of(5);

    /** Between parts that stand right beside each other, such as the grip of a row and the number after it. */
    public static final double TIGHT = UiScale.of(3);

    private Spacing() {
    }
}
