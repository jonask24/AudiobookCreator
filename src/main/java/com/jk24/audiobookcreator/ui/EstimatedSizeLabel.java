package com.jk24.audiobookcreator.ui;

import com.jk24.audiobookcreator.model.AudioFile;
import com.jk24.audiobookcreator.model.AudioQuality;
import com.jk24.audiobookcreator.processing.OutputSizeEstimator;
import com.jk24.audiobookcreator.ui.style.StyleClass;
import javafx.scene.control.Label;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.util.List;

/**
 * Shows the estimated size of the finished audiobook for a set of audio
 * files and an audio quality.
 */
final class EstimatedSizeLabel extends Label {
    private static final Logger logger = LoggerFactory.getLogger(EstimatedSizeLabel.class);
    private static final String NO_SIZE_TEXT = "--";

    // Counts the estimates that were asked for, so that only the latest one is shown
    private int requestCount;

    EstimatedSizeLabel() {
        super(NO_SIZE_TEXT);
        getStyleClass().add(StyleClass.TEXT_STRONG);
    }

    /**
     * Shows the estimate for the given files and quality, as soon as it has been calculated. The estimate
     * reads the audio files, so it is calculated in the background. Must be called on the JavaFX
     * application thread.
     */
    void estimate(List<AudioFile> audioFiles, AudioQuality quality) {
        int request = ++requestCount;
        List<File> files = audioFiles.stream().map(AudioFile::getFile).toList();
        if (files.isEmpty()) {
            setText(NO_SIZE_TEXT);
            return;
        }
        Background.run(() -> OutputSizeEstimator.estimateBytes(files, quality), (estimatedSize, failure) -> {
            // The files or the quality may have changed while the estimate was calculated
            if (request != requestCount) {
                return;
            }
            if (failure != null) {
                logger.warn("Could not estimate the file size", failure);
                setText(NO_SIZE_TEXT);
            } else {
                setText(FileSizeFormatter.format(estimatedSize));
            }
        });
    }
}
