package com.jk24.audiobookcreator.ui.component;

import com.jk24.audiobookcreator.ui.style.StyleClass;
import com.jk24.audiobookcreator.ui.style.UiScale;
import javafx.beans.InvalidationListener;
import javafx.scene.control.Button;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.StackPane;

/**
 * A small button that shows an icon instead of text. Since the icon alone
 * has to say what the button does, it always has a tooltip that says it in
 * words, and a screen reader reads the same words.
 * <p>
 * JavaFX sends no mouse events to a disabled node, so a disabled button
 * cannot show its tooltip. A button that can be disabled is therefore placed
 * in the layout through {@link #inTooltipHolder()}.
 */
public final class IconButton extends Button {

    /** The width of every icon button, so that they line up in a row or a column. */
    public static final double WIDTH = UiScale.of(40);

    /**
     * Creates a button that shows an icon.
     *
     * @param description what the button does, in a few words: its tooltip and what a screen reader says
     */
    public IconButton(Icon icon, String description) {
        setGraphic(icon.createNode());
        setTooltip(new Tooltip(description));
        setAccessibleText(description);
        getStyleClass().add(StyleClass.ICON_BUTTON);
        Layouts.setFixedWidth(this, WIDTH);
    }

    /**
     * Places the button in a holder of the same size that shows the button's tooltip while the button is
     * disabled. The pointer then reaches the holder, since a disabled button is passed over.
     *
     * @return the node to place in the layout instead of the button
     */
    public StackPane inTooltipHolder() {
        StackPane holder = new StackPane(this);
        holder.setPickOnBounds(true);

        Tooltip whileDisabled = new Tooltip();
        whileDisabled.textProperty().bind(getTooltip().textProperty());
        // Only one of the two tooltips may be installed at a time, or both would react to the pointer
        InvalidationListener installWhileDisabled = observable -> {
            if (isDisabled()) {
                Tooltip.install(holder, whileDisabled);
            } else {
                Tooltip.uninstall(holder, whileDisabled);
            }
        };
        disabledProperty().addListener(installWhileDisabled);
        installWhileDisabled.invalidated(disabledProperty());
        return holder;
    }
}
