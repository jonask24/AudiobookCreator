package com.jk24.audiobookcreator.ui.component;

import com.jk24.audiobookcreator.ui.style.UiScale;
import javafx.scene.control.Tooltip;

/**
 * A tooltip that explains something in a few sentences. Its text is broken
 * into lines of a width that is easy to read, instead of running across the
 * screen on one line. A short name for a button needs no more than a plain
 * tooltip.
 * <p>
 * The width is set here and not in the stylesheet: the tooltip's text takes
 * its widest size from the tooltip itself, which the stylesheet cannot set.
 */
public final class ExplanationTooltip extends Tooltip {
    private static final double MAX_WIDTH = UiScale.of(380);

    public ExplanationTooltip(String text) {
        super(text);
        setWrapText(true);
        setMaxWidth(MAX_WIDTH);
    }
}
