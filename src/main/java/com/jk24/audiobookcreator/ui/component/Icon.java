package com.jk24.audiobookcreator.ui.component;

import com.jk24.audiobookcreator.ui.style.StyleClass;
import com.jk24.audiobookcreator.ui.style.UiScale;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.shape.SVGPath;

/**
 * The icons of the application. An icon is drawn from SVG path data, so it
 * is sharp at any size and takes its colour from the theme.
 * <p>
 * The four window icons are drawn for this application. The other shapes
 * come from Material Design Icons (pictogrammers.com), which are published
 * under the Apache License 2.0.
 */
public enum Icon {
    PROCESS("M23,12L19,8V11H10V13H19V16M1,18V6C1,4.89 1.9,4 3,4H15A2,2 0 0,1 17,6V9H15V6H3V18H15V15H17V18"
            + "A2,2 0 0,1 15,20H3A2,2 0 0,1 1,18Z"),
    ADD("M19,13H13V19H11V13H5V11H11V5H13V11H19V13Z"),
    REMOVE("M6,19C6,20.1 6.9,21 8,21H16C17.1,21 18,20.1 18,19V7H6V19M8,9H16V19H8V9"
            + "M15.5,4L14.5,3H9.5L8.5,4H5V6H19V4H15.5Z"),
    ADD_IMAGE("M13 19C13 19.7 13.13 20.37 13.35 21H5C3.9 21 3 20.11 3 19V5C3 3.9 3.9 3 5 3H19C20.11 3 21 3.9 21 5V13.35"
            + "C20.37 13.13 19.7 13 19 13V5H5V19H13M13.96 12.29L11.21 15.83L9.25 13.47L6.5 17H13.35"
            + "C13.75 15.88 14.47 14.91 15.4 14.21L13.96 12.29M20 18V15H18V18H15V20H18V23H20V20H23V18H20Z"),
    CLOSE("M19,6.41L17.59,5L12,10.59L6.41,5L5,6.41L10.59,12L5,17.59L6.41,19L12,13.41L17.59,19L19,17.59"
            + "L13.41,12L19,6.41Z"),
    RETRY("M17.65,6.35C16.2,4.9 14.21,4 12,4A8,8 0 0,0 4,12A8,8 0 0,0 12,20C15.73,20 18.84,17.45 19.73,14H17.65"
            + "C16.83,16.33 14.61,18 12,18A6,6 0 0,1 6,12A6,6 0 0,1 12,6C13.66,6 15.14,6.69 16.22,7.78"
            + "L13,11H20V4L17.65,6.35Z"),
    GITHUB("M12,2A10,10 0 0,0 2,12C2,16.42 4.87,20.17 8.84,21.5C9.34,21.58 9.5,21.27 9.5,21"
            + "C9.5,20.77 9.5,20.14 9.5,19.31"
            + "C6.73,19.91 6.14,17.97 6.14,17.97C5.68,16.81 5.03,16.5 5.03,16.5C4.12,15.88 5.1,15.9 5.1,15.9"
            + "C6.1,15.97 6.63,16.93 6.63,16.93C7.5,18.45 8.97,18 9.54,17.76C9.63,17.11 9.89,16.67 10.17,16.42"
            + "C7.95,16.17 5.62,15.31 5.62,11.5C5.62,10.39 6,9.5 6.65,8.79C6.55,8.54 6.2,7.5 6.75,6.15"
            + "C6.75,6.15 7.59,5.88 9.5,7.17C10.29,6.95 11.15,6.84 12,6.84C12.85,6.84 13.71,6.95 14.5,7.17"
            + "C16.41,5.88 17.25,6.15 17.25,6.15C17.8,7.5 17.45,8.54 17.35,8.79C18,9.5 18.38,10.39 18.38,11.5"
            + "C18.38,15.32 16.04,16.16 13.81,16.41C14.17,16.72 14.5,17.33 14.5,18.26C14.5,19.6 14.5,20.68 14.5,21"
            + "C14.5,21.27 14.66,21.59 15.17,21.5C19.14,20.16 22,16.42 22,12A10,10 0 0,0 12,2Z"),
    FOLDER("M20,18H4V8H20M20,6H12L10,4H4C2.89,4 2,4.89 2,6V18A2,2 0 0,0 4,20H20A2,2 0 0,0 22,18V8"
            + "C22,6.89 21.1,6 20,6Z"),
    DRAG("M9,3H11V5H9V3M13,3H15V5H13V3M9,7H11V9H9V7M13,7H15V9H13V7M9,11H11V13H9V11M13,11H15V13H13V11"
            + "M9,15H11V17H9V15M13,15H15V17H13V15M9,19H11V21H9V19M13,19H15V21H13V19Z"),
    MINIMIZE_WINDOW("M5,11.3H19V12.7H5Z"),
    MAXIMIZE_WINDOW("M5,5H19V19H5ZM6.4,6.4V17.6H17.6V6.4Z"),
    RESTORE_WINDOW("M8.5,5H19V15.5H16.5V14.1H17.6V6.4H9.9V7.5H8.5ZM5,8.5H15.5V19H5ZM6.4,9.9V17.6H14.1V9.9Z"),
    CLOSE_WINDOW("M6,5L12,11L18,5L19,6L13,12L19,18L18,19L12,13L6,19L5,18L11,12L5,6Z"),
    PREVIOUS_IMAGE("M15.41,16.58L10.83,12L15.41,7.41L14,6L8,12L14,18L15.41,16.58Z"),
    NEXT_IMAGE("M8.59,16.58L13.17,12L8.59,7.41L10,6L16,12L10,18L8.59,16.58Z");

    /** The side of the square every shape is drawn in, in the units of its path. It does not follow the scale. */
    private static final double DRAWN_SIZE = 24;

    /** The size an icon is shown in unless a place asks for another. */
    private static final double NORMAL_SIZE = UiScale.of(24);

    private final String svgPath;

    Icon(String svgPath) {
        this.svgPath = svgPath;
    }

    /**
     * Creates a node that shows the icon in its normal size. A node can only
     * be in one place at a time, so every place that shows the icon needs a
     * node of its own.
     */
    public Node createNode() {
        return createNode(NORMAL_SIZE);
    }

    /**
     * Creates a node that shows the icon in the given size.
     *
     * @param size the side, in pixels, that the square the shape is drawn in gets. The shape seldom fills
     *        its square, and the node is only as large as the shape: a layout places the icon by what is
     *        seen of it.
     */
    public Node createNode(double size) {
        SVGPath shape = new SVGPath();
        shape.setContent(svgPath);
        shape.setScaleX(size / DRAWN_SIZE);
        shape.setScaleY(size / DRAWN_SIZE);
        shape.getStyleClass().add(StyleClass.ICON);
        // A group takes the size of the scaled shape; the shape alone would keep its original size in a layout
        return new Group(shape);
    }
}
