package com.jk24.audiobookcreator.ui.component;

import com.jk24.audiobookcreator.ui.style.Spacing;
import com.jk24.audiobookcreator.ui.style.StyleClass;
import com.jk24.audiobookcreator.ui.style.UiScale;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;

/**
 * A choice that is either on or off, shown as its text with a small switch
 * after it: a track in which a knob stands to the left while the choice is
 * off and to the right while it is on. A click on the text or on the switch
 * changes the choice, and so does the space bar when the switch was reached
 * with the keyboard.
 */
public final class ToggleSwitch extends ToggleButton {
    private static final double TRACK_WIDTH = UiScale.of(38);
    private static final double TRACK_HEIGHT = UiScale.of(22);
    private static final double KNOB_SIZE = UiScale.of(12);

    /**
     * Creates a switch that is off.
     */
    public ToggleSwitch(String text) {
        super(text);

        Region knob = new Region();
        knob.getStyleClass().add(StyleClass.SWITCH_KNOB);
        Layouts.setFixedSize(knob, KNOB_SIZE, KNOB_SIZE);

        // The stylesheet places the knob at the left or the right end of the track
        StackPane track = new StackPane(knob);
        track.getStyleClass().add(StyleClass.SWITCH_TRACK);
        Layouts.setFixedSize(track, TRACK_WIDTH, TRACK_HEIGHT);

        setGraphic(track);
        setContentDisplay(ContentDisplay.RIGHT);
        setGraphicTextGap(Spacing.STANDARD);
        // The style class of a toggle button is replaced, so that nothing of its standard look is left
        getStyleClass().setAll(StyleClass.SWITCH);
    }
}
