package com.jk24.audiobookcreator.processing;

import com.jk24.audiobookcreator.model.Audiobook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ws.schild.jave.MultimediaObject;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for joining encoded parts into an M4B file with tags, cover and chapters.
 */
public class M4bAssemblerTests {

    @TempDir
    Path tempDir;

    private final FfmpegRunner ffmpeg = new FfmpegRunner();

    @Test
    public void joinsPartsAndWritesTagsAndCover() throws Exception {
        File first = FfmpegTestSupport.createTone(tempDir.resolve("0.m4a"), 1, 22050, 1,
                "-c:a", "aac", "-metadata", "artist=Source Artist", "-metadata", "title=Chapter one", "-f", "ipod");
        File second = FfmpegTestSupport.createTone(tempDir.resolve("1.m4a"), 2, 22050, 1,
                "-c:a", "aac", "-f", "ipod");
        File cover = FfmpegTestSupport.createImage(tempDir.resolve("cover.png"));
        File output = tempDir.resolve("output.m4b").toFile();
        Audiobook audiobook = new Audiobook();
        audiobook.setTitle("Title with = sign, \"quotes\", a # and åäö; all in one");
        audiobook.setSeries("Test Series");
        audiobook.setBookNumber(3);
        List<Double> progress = Collections.synchronizedList(new ArrayList<>());

        M4bAssembler.assemble(
                ffmpeg, List.of(first, second), tempDir.toFile(), output, audiobook, cover, progress::add);

        String tags = FfmpegTestSupport.readMetadata(output, tempDir);
        assertTrue(tags.contains("title=Title with \\= sign, \"quotes\", a \\# and åäö\\; all in one"), tags);
        assertTrue(tags.contains("album=Test Series"), tags);
        assertTrue(tags.contains("track=3"), tags);
        // The author was left empty, so the artist of the first part is kept
        assertTrue(tags.contains("artist=Source Artist"), tags);
        assertTrue(FfmpegTestSupport.describe(output).contains("attached pic"), "cover image missing");
        assertEquals(3000, new MultimediaObject(output).getInfo().getDuration(), 200);
        assertEquals(1.0, progress.get(progress.size() - 1), 0.05);
    }

    @Test
    public void bookFromASingleFileKeepsItsChapters() throws Exception {
        File part = FfmpegTestSupport.createToneWithChapters(tempDir.resolve("0.m4a"), 3);
        File output = tempDir.resolve("output.m4b").toFile();

        M4bAssembler.assemble(ffmpeg, List.of(part), tempDir.toFile(), output, new Audiobook(), null, share -> { });

        assertEquals(3, FfmpegTestSupport.countChapters(output));
    }

    @Test
    public void bookFromSeveralFilesHasNoChaptersOfItsFirstFile() throws Exception {
        File first = FfmpegTestSupport.createToneWithChapters(tempDir.resolve("0.m4a"), 3);
        File second = FfmpegTestSupport.createTone(tempDir.resolve("1.m4a"), 3, 22050, 1, "-c:a", "aac", "-f", "ipod");
        File output = tempDir.resolve("output.m4b").toFile();

        M4bAssembler.assemble(ffmpeg, List.of(first, second), tempDir.toFile(), output, new Audiobook(), null,
                share -> { });

        assertEquals(0, FfmpegTestSupport.countChapters(output));
        assertEquals(6000, new MultimediaObject(output).getInfo().getDuration(), 300);
    }

    @Test
    public void tagsTheAudiobookLeavesEmptyAreNotWritten() {
        Audiobook audiobook = new Audiobook();
        audiobook.setTitle("Only a title");
        audiobook.setBookNumber(0);

        assertEquals(";FFMETADATA1\ntitle=Only a title\n", M4bAssembler.tagFileContent(audiobook));
    }

    @Test
    public void charactersWithAMeaningInATagFileAreEscaped() {
        Audiobook audiobook = new Audiobook();
        audiobook.setTitle("a=b;c#d\\e\nf");
        audiobook.setAuthor("An Author");
        audiobook.setSeries("A Series");
        audiobook.setBookNumber(12);

        assertEquals(";FFMETADATA1\ntitle=a\\=b\\;c\\#d\\\\e\\\nf\nartist=An Author\nalbum=A Series\ntrack=12\n",
                M4bAssembler.tagFileContent(audiobook));
    }

    @Test
    public void partListHasOneQuotedLinePerPartWithQuotesEscaped() {
        String content = M4bAssembler.partListContent(List.of(new File("O'Brien.m4a"), new File("1.m4a")));

        String[] lines = content.split("\n");
        assertEquals(2, lines.length);
        assertTrue(lines[0].startsWith("file '") && lines[0].endsWith("O'\\''Brien.m4a'"), lines[0]);
        assertTrue(lines[1].startsWith("file '") && lines[1].endsWith("1.m4a'"), lines[1]);
        assertTrue(content.endsWith("\n"));
    }

    @Test
    public void withoutPartsThereIsNothingToWrite() {
        File output = tempDir.resolve("output.m4b").toFile();

        assertThrows(IOException.class, () -> M4bAssembler.assemble(
                ffmpeg, List.of(), tempDir.toFile(), output, new Audiobook(), null, share -> { }));
        assertFalse(output.exists());
    }

    @Test
    public void missingPartFailsWithWhatFfmpegSaid() {
        File missingPart = tempDir.resolve("missing.m4a").toFile();
        File output = tempDir.resolve("output.m4b").toFile();

        IOException error = assertThrows(IOException.class, () -> M4bAssembler.assemble(
                ffmpeg, List.of(missingPart), tempDir.toFile(), output, new Audiobook(), null, share -> { }));

        assertTrue(error.getMessage().contains("No such file"), error.getMessage());
    }
}
