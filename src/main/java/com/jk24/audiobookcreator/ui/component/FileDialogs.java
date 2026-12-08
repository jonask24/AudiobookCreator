package com.jk24.audiobookcreator.ui.component;

import javafx.stage.DirectoryChooser;
import javafx.stage.FileChooser;
import javafx.stage.Window;

import java.io.File;
import java.util.List;

/**
 * The dialogs of the system for choosing files and folders. The methods
 * return when the user has closed the dialog.
 */
public final class FileDialogs {

    private FileDialogs() {
    }

    /**
     * Lets the user choose one or more files of some kinds.
     *
     * @param owner the window the dialog belongs to
     * @param kind what the files are called in the dialog, for example "Audio Files"
     * @param extensions the file name extensions of the files that can be chosen, without the dot
     * @param startFolder the folder the dialog opens in; null or a folder that does not exist leaves it to
     *        the system
     * @return the chosen files; none if the user closed the dialog without choosing
     */
    public static List<File> chooseFiles(
            Window owner, String title, String kind, List<String> extensions, File startFolder) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle(title);
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter(
                kind, extensions.stream().map(extension -> "*." + extension).toList()));
        if (startFolder != null && startFolder.isDirectory()) {
            chooser.setInitialDirectory(startFolder);
        }
        List<File> chosen = chooser.showOpenMultipleDialog(owner);
        return chosen == null ? List.of() : chosen;
    }

    /**
     * Lets the user choose a folder.
     *
     * @param owner the window the dialog belongs to
     * @param startFolder the folder the dialog opens in; null or a folder that does not exist leaves it to
     *        the system
     * @return the chosen folder, or null if the user closed the dialog without choosing
     */
    public static File chooseFolder(Window owner, String title, File startFolder) {
        DirectoryChooser chooser = new DirectoryChooser();
        chooser.setTitle(title);
        if (startFolder != null && startFolder.isDirectory()) {
            chooser.setInitialDirectory(startFolder);
        }
        return chooser.showDialog(owner);
    }
}
