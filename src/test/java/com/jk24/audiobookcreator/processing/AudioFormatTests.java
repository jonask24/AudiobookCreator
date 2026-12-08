package com.jk24.audiobookcreator.processing;

import com.jk24.audiobookcreator.model.AudioQuality;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests for choosing the output format from the audio quality and the input files.
 */
public class AudioFormatTests {

    @Test
    public void followsAnInputBelowTheAudioQuality() {
        AudioFormat output = AudioFormat.forOutput(AudioQuality.BEST, List.of(new AudioFormat(22050, 1, 64000)));

        assertEquals(new AudioFormat(22050, 1, 64000), output);
    }

    @Test
    public void audioQualityIsTheUpperLimit() {
        AudioFormat output = AudioFormat.forOutput(AudioQuality.BALANCED, List.of(new AudioFormat(44100, 2, 192000)));

        assertEquals(new AudioFormat(22050, 2, 64000), output);
    }

    @Test
    public void followsTheBestInputFile() {
        AudioFormat output = AudioFormat.forOutput(AudioQuality.BEST, List.of(
                new AudioFormat(22050, 1, 64000),
                new AudioFormat(24000, 2, 96000),
                new AudioFormat(44100, 1, 80000)));

        assertEquals(new AudioFormat(44100, 2, 96000), output);
    }

    @Test
    public void inputOfUnknownBitRateIsNotBroughtDownToTheOthers() {
        // FLAC reports no bit rate; it must not be written at the bit rate of the MP3 file beside it
        AudioFormat output = AudioFormat.forOutput(AudioQuality.BEST, List.of(
                new AudioFormat(44100, 2, -1),
                new AudioFormat(44100, 2, 48000)));

        assertEquals(new AudioFormat(44100, 2, 128000), output);
    }

    @Test
    public void inputOfUnknownSamplingRateOrChannelsCountsAsTheBestPossible() {
        AudioFormat output = AudioFormat.forOutput(AudioQuality.BEST, List.of(
                new AudioFormat(0, 0, 64000),
                new AudioFormat(22050, 1, 64000)));

        assertEquals(new AudioFormat(44100, 2, 64000), output);
    }

    @Test
    public void unknownInputGetsTheLimitsOfTheAudioQualityInStereo() {
        AudioFormat output = AudioFormat.forOutput(AudioQuality.BALANCED, List.of(AudioFormat.UNKNOWN));

        assertEquals(new AudioFormat(22050, 2, 64000), output);
    }

    @Test
    public void noInputGetsTheLimitsOfTheAudioQualityInStereo() {
        assertEquals(new AudioFormat(44100, 2, 128000), AudioFormat.forOutput(AudioQuality.BEST, List.of()));
    }

    @Test
    public void veryLowBitRatesAreRaisedToTheMinimum() {
        AudioFormat output = AudioFormat.forOutput(AudioQuality.BEST, List.of(new AudioFormat(16000, 1, 10677)));

        assertEquals(new AudioFormat(16000, 1, AudioFormat.MIN_BIT_RATE), output);
    }

    @Test
    public void unusualSamplingRateIsRaisedToTheNextOneTheEncoderAccepts() {
        assertEquals(44100, AudioFormat.forOutput(AudioQuality.BEST,
                List.of(new AudioFormat(37800, 2, 128000))).samplingRate());
        assertEquals(22050, AudioFormat.forOutput(AudioQuality.BALANCED,
                List.of(new AudioFormat(18900, 2, 128000))).samplingRate());
        assertEquals(8000, AudioFormat.forOutput(AudioQuality.BALANCED,
                List.of(new AudioFormat(6000, 1, 64000))).samplingRate());
    }
}
