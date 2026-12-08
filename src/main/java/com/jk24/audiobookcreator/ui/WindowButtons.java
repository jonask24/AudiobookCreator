package com.jk24.audiobookcreator.ui;

import com.jk24.audiobookcreator.ui.component.Icon;
import com.jk24.audiobookcreator.ui.style.StyleClass;
import com.jk24.audiobookcreator.ui.style.UiScale;
import javafx.scene.control.Button;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.HeaderBar;
import javafx.scene.layout.HeaderButtonType;
import javafx.stage.Stage;

/**
 * The buttons at the right of the title bar that minimise, maximise and
 * close the window. The application draws them itself, in place of the ones
 * the system supplies, so that they look the same on every system.
 * <p>
 * What each button does comes from its type: JavaFX carries out the action
 * and tells the system which button is which.
 */
@SuppressWarnings("deprecation") // JavaFX marks its preview features as deprecated; the header bar is one
final class WindowButtons extends HBox {
    private static final double BUTTON_WIDTH = UiScale.of(46);
    private static final double ICON_SIZE = UiScale.of(18);
    private static final String MAXIMIZE_TEXT = "Maximize";
    private static final String RESTORE_TEXT = "Restore Down";

    /**
     * Creates the buttons of a window.
     *
     * @param stage the window the buttons act on
     */
    WindowButtons(Stage stage) {
        Button minimize = createButton(Icon.MINIMIZE_WINDOW, HeaderButtonType.ICONIFY, "Minimize");
        Button maximize = createButton(Icon.MAXIMIZE_WINDOW, HeaderButtonType.MAXIMIZE, MAXIMIZE_TEXT);
        Button close = createButton(Icon.CLOSE_WINDOW, HeaderButtonType.CLOSE, "Close");
        close.getStyleClass().add(StyleClass.DANGER);

        // A maximised window shows the symbol and the words for going back to its earlier size
        stage.maximizedProperty().addListener((observable, wasMaximized, isMaximized) -> {
            maximize.setGraphic((isMaximized ? Icon.RESTORE_WINDOW : Icon.MAXIMIZE_WINDOW).createNode(ICON_SIZE));
            maximize.getTooltip().setText(isMaximized ? RESTORE_TEXT : MAXIMIZE_TEXT);
        });

        getChildren().addAll(minimize, maximize, close);
    }

    /**
     * Creates a button of the title bar. It is as tall as the title bar and is not reached with the Tab key,
     * as the window buttons of a system are not.
     *
     * @param type what the button does to the window
     */
    private static Button createButton(Icon icon, HeaderButtonType type, String description) {
        Button button = new Button();
        button.setGraphic(icon.createNode(ICON_SIZE));
        button.setTooltip(new Tooltip(description));
        button.accessibleTextProperty().bind(button.getTooltip().textProperty());
        button.setMinWidth(BUTTON_WIDTH);
        button.setPrefWidth(BUTTON_WIDTH);
        button.setMaxHeight(Double.MAX_VALUE);
        button.setFocusTraversable(false);
        button.getStyleClass().add(StyleClass.WINDOW_BUTTON);
        HeaderBar.setButtonType(button, type);
        return button;
    }
}
