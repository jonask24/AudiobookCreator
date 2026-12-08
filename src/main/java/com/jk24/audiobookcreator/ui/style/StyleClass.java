package com.jk24.audiobookcreator.ui.style;

/**
 * The names of the style classes that {@code styles/application.css}
 * defines. A style class is added to a node to give it that appearance, and
 * most of them can be used on several kinds of nodes. They are of four
 * kinds, as in the stylesheet: parts, forms, roles and text.
 */
public final class StyleClass {

    // ---- Parts: what a node is ----

    /** An area with a background and a border of its own that groups related content. */
    public static final String PANEL = "panel";

    /** One item among several, lifted from the list or panel it lies in. */
    public static final String CARD = "card";

    /** A slim item in a list that can hold many of them. */
    public static final String ROW = "row";

    /** A frame that holds a picture, or what adds one. It is drawn like the frame of a field. */
    public static final String WELL = "well";

    /** A control with its label set into the top left corner of its frame. */
    public static final String LABELED_FIELD = "labeled-field";

    /** The label that is set into the frame of a labeled field. */
    public static final String LEGEND = "legend";

    /** A button that shows an icon, instead of text or in front of it. */
    public static final String ICON_BUTTON = "icon-button";

    /**
     * A small round button set on the top right corner of a card, centred on its frame. It has the background
     * of the card, so the frame does not show through it.
     */
    public static final String CORNER_BUTTON = "corner-button";

    /** One of the buttons in the title bar that minimise, maximise and close the window. */
    public static final String WINDOW_BUTTON = "window-button";

    /** A drawn icon; it takes the text colour of the theme. */
    public static final String ICON = "icon";

    /** A small round mark in front of a status. A role gives it the colour of the status. */
    public static final String STATUS_DOT = "status-dot";

    /** A choice that is on or off: its text with a track after it, in which a knob stands left or right. */
    public static final String SWITCH = "switch";

    /** The track of a switch. */
    public static final String SWITCH_TRACK = "switch-track";

    /** The knob in the track of a switch. */
    public static final String SWITCH_KNOB = "switch-knob";

    // ---- Forms: how a part is drawn ----

    /**
     * A control without a frame of its own: a list whose rows draw themselves, for example as cards, or a
     * button that fills a frame drawn by the part it lies in.
     */
    public static final String PLAIN = "plain";

    /** A plain list whose rows lie close together. */
    public static final String COMPACT = "compact";

    /** Something that lies on a picture, such as a button or a note. It has a shaded backdrop of its own. */
    public static final String OVERLAY = "overlay";

    // ---- Roles: the colour of a purpose ----

    /** A good outcome, on a progress bar or a status dot. */
    public static final String SUCCESS = "success";

    /**
     * A failure on a progress bar or a status dot, an action that removes something on an icon button, or
     * closing on a window button.
     */
    public static final String DANGER = "danger";

    /** The action that starts the work, on an icon button: it lights up in the colour of success. */
    public static final String START = "start";

    /** Something secondary or not yet there: on a label, a button's text, a status dot, or around an icon. */
    public static final String MUTED = "muted";

    // ---- Text ----

    /** The largest text: the name of the application. */
    public static final String TEXT_TITLE = "text-title";

    /** The heading of a panel. */
    public static final String TEXT_HEADING = "text-heading";

    /** Text that stands out from the text around it. */
    public static final String TEXT_STRONG = "text-strong";

    /** Secondary text, such as a status. */
    public static final String TEXT_SMALL = "text-small";

    private StyleClass() {
    }
}
