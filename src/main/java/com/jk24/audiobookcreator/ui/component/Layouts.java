package com.jk24.audiobookcreator.ui.component;

import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;

/**
 * Small pieces of layout that several views need.
 */
public final class Layouts {

    private Layouts() {
    }

    /**
     * Gives a region a width and a height that no layout stretches or shrinks.
     */
    public static void setFixedSize(Region region, double width, double height) {
        setFixedWidth(region, width);
        setFixedHeight(region, height);
    }

    /**
     * Gives a region a width that no layout stretches or shrinks.
     */
    public static void setFixedWidth(Region region, double width) {
        region.setMinWidth(width);
        region.setPrefWidth(width);
        region.setMaxWidth(width);
    }

    /**
     * Gives a region a height that no layout stretches or shrinks.
     */
    public static void setFixedHeight(Region region, double height) {
        region.setMinHeight(height);
        region.setPrefHeight(height);
        region.setMaxHeight(height);
    }

    /**
     * Returns an empty region for a row. It takes all the room that is left, so what comes after it in the
     * row stands at the end of the row.
     */
    public static Region spacer() {
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        return spacer;
    }
}
