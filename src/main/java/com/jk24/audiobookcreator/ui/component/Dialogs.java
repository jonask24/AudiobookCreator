package com.jk24.audiobookcreator.ui.component;

import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.stage.Window;

/**
 * Message dialogs that have the theme of the window they belong to. The
 * methods return when the user has closed the dialog.
 */
public final class Dialogs {

    private Dialogs() {
    }

    /**
     * Tells the user about something that has to be done before the application can go on.
     *
     * @param owner the window the dialog belongs to
     */
    public static void showWarning(Window owner, String title, String message) {
        create(Alert.AlertType.WARNING, owner, title, message).showAndWait();
    }

    /**
     * Tells the user that something went wrong.
     *
     * @param owner the window the dialog belongs to
     */
    public static void showError(Window owner, String title, String message) {
        create(Alert.AlertType.ERROR, owner, title, message).showAndWait();
    }

    /**
     * Asks the user whether to go on with something that cannot be undone. The Enter key answers no, so that
     * nothing is lost by a key pressed out of habit.
     *
     * @param owner the window the dialog belongs to
     * @param confirmText the text on the button that goes on, for example "Replace"
     * @return true if the user chose to go on
     */
    public static boolean confirm(Window owner, String title, String message, String confirmText) {
        ButtonType confirm = new ButtonType(confirmText, ButtonBar.ButtonData.OK_DONE);
        Alert alert = create(Alert.AlertType.CONFIRMATION, owner, title, message);
        alert.getButtonTypes().setAll(confirm, ButtonType.CANCEL);
        ((Button) alert.getDialogPane().lookupButton(confirm)).setDefaultButton(false);
        ((Button) alert.getDialogPane().lookupButton(ButtonType.CANCEL)).setDefaultButton(true);
        return alert.showAndWait().filter(confirm::equals).isPresent();
    }

    private static Alert create(Alert.AlertType type, Window owner, String title, String message) {
        Alert alert = new Alert(type);
        alert.initOwner(owner);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        // A dialog is a window of its own and does not get the stylesheets of its owner by itself
        alert.getDialogPane().getStylesheets().setAll(owner.getScene().getStylesheets());
        return alert;
    }
}
