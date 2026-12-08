package com.jk24.audiobookcreator.ui;

import com.jk24.audiobookcreator.model.Audiobook;
import com.jk24.audiobookcreator.ui.component.LabeledField;
import com.jk24.audiobookcreator.ui.component.Layouts;
import com.jk24.audiobookcreator.ui.style.Spacing;
import com.jk24.audiobookcreator.ui.style.UiScale;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * Form for editing an audiobook's title, author, series and book number.
 * What is typed is written to the audiobook right away.
 */
final class MetadataForm extends VBox {
    private static final double BOOK_NUMBER_WIDTH = UiScale.of(90);

    // More digits than any series has books, and few enough to fit the field and a whole number
    private static final int MAX_BOOK_NUMBER_DIGITS = 4;

    private final Audiobook audiobook;
    private final TextField titleField;
    private final TextField authorField;
    private final TextField seriesField;
    private final TextField bookNumberField;

    // Called when the author or the series has changed, after the audiobook has got the new text
    private Runnable onAuthorOrSeriesChanged = () -> { };

    MetadataForm(Audiobook audiobook) {
        super(Spacing.FIELD_ROWS);
        this.audiobook = audiobook;

        titleField = new TextField();
        authorField = new TextField();
        seriesField = new TextField();
        bookNumberField = new TextField();
        // Only digits can be typed or pasted, so the field always shows the number the audiobook has
        bookNumberField.setTextFormatter(new TextFormatter<>(change ->
                change.getControlNewText().matches("\\d{0," + MAX_BOOK_NUMBER_DIGITS + "}") ? change : null));
        refresh();

        // The series and the number of the book in it belong together and share a row
        LabeledField series = new LabeledField("Series", seriesField);
        HBox.setHgrow(series, Priority.ALWAYS);
        LabeledField bookNumber = new LabeledField("Book #", bookNumberField);
        Layouts.setFixedWidth(bookNumber, BOOK_NUMBER_WIDTH);

        getChildren().addAll(
                new LabeledField("Title", titleField),
                new LabeledField("Author", authorField),
                new HBox(Spacing.STANDARD, series, bookNumber));

        titleField.textProperty().addListener((observable, oldValue, newValue) -> audiobook.setTitle(newValue));
        authorField.textProperty().addListener((observable, oldValue, newValue) -> {
            audiobook.setAuthor(newValue);
            onAuthorOrSeriesChanged.run();
        });
        seriesField.textProperty().addListener((observable, oldValue, newValue) -> {
            audiobook.setSeries(newValue);
            onAuthorOrSeriesChanged.run();
        });
        // An empty field means that the book has no number
        bookNumberField.textProperty().addListener((observable, oldValue, newValue) ->
                audiobook.setBookNumber(newValue.isEmpty() ? 0 : Integer.parseInt(newValue)));
    }

    /**
     * Sets what happens when the author or the series has been changed in the form.
     */
    void setOnAuthorOrSeriesChanged(Runnable onAuthorOrSeriesChanged) {
        this.onAuthorOrSeriesChanged = onAuthorOrSeriesChanged;
    }

    /**
     * Shows the audiobook's current metadata in the fields, after it has been changed from outside the form.
     */
    void refresh() {
        titleField.setText(audiobook.getTitle());
        authorField.setText(audiobook.getAuthor());
        seriesField.setText(audiobook.getSeries());
        bookNumberField.setText(audiobook.hasBookNumber() ? String.valueOf(audiobook.getBookNumber()) : "");
    }
}
