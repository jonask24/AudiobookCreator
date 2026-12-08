package com.jk24.audiobookcreator.ui.component;

import com.jk24.audiobookcreator.ui.style.StyleClass;
import com.jk24.audiobookcreator.ui.style.UiScale;
import javafx.beans.InvalidationListener;
import javafx.beans.binding.Bindings;
import javafx.css.PseudoClass;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.ComboBoxBase;
import javafx.scene.control.Label;
import javafx.scene.control.TextInputControl;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;

/**
 * A control with its label set into the top left corner of its frame, the
 * way a legend sits in the border of a group of form fields. The label takes
 * no room beside the control. The field lights up while it is in use: while
 * the pointer is over a control that takes input, while text is typed in it,
 * while its drop-down list is open and while it was reached with the keyboard.
 * A drop-down or a spinner that was used with the mouse does not stay lit
 * when the pointer has left it.
 * <p>
 * The label sticks out above the frame by half its height, so whatever is
 * placed above the field has to leave that much room.
 */
public final class LabeledField extends StackPane {

    /** The height of the frame of a labeled field, whatever control it holds. */
    public static final double HEIGHT = UiScale.of(36);

    /**
     * How far the label of a field reaches above its frame: about half the height of its text. A row of
     * fields needs this much room above it.
     */
    public static final double LABEL_OVERHANG = UiScale.of(8);

    private static final PseudoClass ACTIVE = PseudoClass.getPseudoClass("active");
    private static final double LEGEND_INSET = UiScale.of(8);

    /**
     * Creates a field around a control.
     *
     * @param control the control inside the frame; it is stretched to the width of the field
     */
    public LabeledField(String label, Region control) {
        Label legend = new Label(label);
        legend.getStyleClass().add(StyleClass.LEGEND);
        legend.setMouseTransparent(true);
        // Centres the label on the top line of the frame, which is as wide as the top inset of the field, and
        // places it on a whole pixel so that its text stays sharp
        legend.translateYProperty().bind(Bindings.createDoubleBinding(
                () -> (double) Math.round(-legend.getHeight() / 2 - getInsets().getTop()),
                legend.heightProperty(), insetsProperty()));
        StackPane.setAlignment(legend, Pos.TOP_LEFT);
        StackPane.setMargin(legend, new Insets(0, 0, 0, LEGEND_INSET));

        control.setMaxWidth(Double.MAX_VALUE);
        // A control that only shows a value cannot be focused, and does not react to the pointer either
        boolean takesInput = control.isFocusTraversable();
        // Text is typed with the focus in the control, however the focus got there
        boolean takesText = control instanceof TextInputControl;
        ComboBoxBase<?> dropDown = control instanceof ComboBoxBase<?> comboBox ? comboBox : null;

        InvalidationListener activeWhenUsed = observable -> {
            // All are read every time: a property that is not read does not report its next change
            boolean underPointer = isHover();
            boolean focused = control.isFocused();
            boolean reachedWithKeyboard = control.isFocusVisible();
            boolean open = dropDown != null && dropDown.isShowing();
            pseudoClassStateChanged(ACTIVE,
                    (takesInput && underPointer) || open || (focused && (takesText || reachedWithKeyboard)));
        };
        hoverProperty().addListener(activeWhenUsed);
        control.focusedProperty().addListener(activeWhenUsed);
        control.focusVisibleProperty().addListener(activeWhenUsed);
        if (dropDown != null) {
            dropDown.showingProperty().addListener(activeWhenUsed);
        }

        getChildren().addAll(control, legend);
        getStyleClass().add(StyleClass.LABELED_FIELD);
        setMinHeight(HEIGHT);
    }
}
