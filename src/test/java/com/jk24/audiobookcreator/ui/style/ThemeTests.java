package com.jk24.audiobookcreator.ui.style;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for the themes and for how their stylesheets fit together with the shared stylesheet.
 */
public class ThemeTests {
    private static final Pattern COMMENT = Pattern.compile("/\\*.*?\\*/", Pattern.DOTALL);
    private static final Pattern THEME_COLOR = Pattern.compile("-color-[a-z-]+");
    private static final Pattern THEME_COLOR_DEFINITION = Pattern.compile("(-color-[a-z-]+)\\s*:");

    /**
     * A declaration of something that takes a colour: its name ends in "color" or "fill", or JavaFX derives
     * colours from it.
     */
    private static final Pattern COLOR_DECLARATION = Pattern.compile(
            "(-[a-z-]*(?:color|fill)|-fx-base|-fx-accent|-fx-control-inner-background)\\s*:\\s*([^;]+);");

    /**
     * What the shared stylesheet may give as a colour: a colour of the theme, the surface it is derived from,
     * or none.
     */
    private static final Pattern ALLOWED_COLOR = Pattern.compile("-color-[a-z-]+|-surface-color|transparent");

    /** A theme: one rule for the root, holding definitions of theme colours and nothing else. */
    private static final Pattern PALETTE =
            Pattern.compile("\\s*\\.root\\s*\\{(\\s*-color-[a-z-]+\\s*:[^;{}]+;)+\\s*}\\s*");

    @Test
    public void themeIsFoundByItsId() {
        for (Theme theme : Theme.values()) {
            assertEquals(theme, Theme.fromId(theme.getId()));
        }
    }

    @Test
    public void unknownOrMissingIdGivesTheDefaultTheme() {
        assertEquals(Theme.DEFAULT, Theme.fromId("a theme that was removed"));
        assertEquals(Theme.DEFAULT, Theme.fromId(null));
    }

    @Test
    public void everyThemeGivesItsOwnColorsFirstAndThenTheSharedStylesheet() throws IOException {
        for (Theme theme : Theme.values()) {
            List<String> stylesheets = theme.getStylesheets();

            assertEquals(2, stylesheets.size());
            assertTrue(stylesheets.get(0).endsWith("/styles/themes/" + theme.getId() + ".css"), stylesheets.get(0));
            try (InputStream palette = URI.create(stylesheets.get(0)).toURL().openStream()) {
                assertTrue(palette.read() >= 0, "the colours of the theme " + theme.getId() + " can be read");
            }
            assertEquals(Theme.values()[0].getStylesheets().get(1), stylesheets.get(1));
        }
    }

    @Test
    public void sharedStylesheetIsGivenScaledWithTheFullLocationsOfItsFiles() throws IOException {
        String location = Theme.DARK.getStylesheets().get(1);
        String prefix = "data:text/css;base64,";
        assertTrue(location.startsWith(prefix), location);
        String given = new String(
                Base64.getDecoder().decode(location.substring(prefix.length())), StandardCharsets.UTF_8);

        assertTrue(given.contains("-fx-font-size: " + UiScale.scaleStylesheet("14px")), "the size of ordinary text");
        Matcher typeface = Pattern.compile("url\\(\"([^\"]+)\"\\)").matcher(given);
        assertTrue(typeface.find(), "the typeface is named");
        try (InputStream stream = URI.create(typeface.group(1)).toURL().openStream()) {
            assertTrue(stream.read() >= 0, "the typeface can be read from " + typeface.group(1));
        }
    }

    @Test
    public void everyThemeDefinesExactlyTheColorsTheApplicationUses() throws IOException {
        Set<String> used = matches(THEME_COLOR, 0, read(Theme.APPLICATION_STYLESHEET));

        for (Theme theme : Theme.values()) {
            Set<String> defined = matches(THEME_COLOR_DEFINITION, 1, read(theme.getPaletteStylesheet()));
            assertEquals(used, defined, "the colours of the theme " + theme.getId());
        }
    }

    @Test
    public void everyThemeHoldsColorsAndNothingElse() throws IOException {
        for (Theme theme : Theme.values()) {
            assertTrue(PALETTE.matcher(read(theme.getPaletteStylesheet())).matches(),
                    "the theme " + theme.getId() + " is one .root rule of -color- definitions");
        }
    }

    @Test
    public void applicationStylesheetWritesNoColorsOfItsOwn() throws IOException {
        Matcher declaration = COLOR_DECLARATION.matcher(read(Theme.APPLICATION_STYLESHEET));

        int declarations = 0;
        while (declaration.find()) {
            declarations++;
            for (String color : declaration.group(2).trim().split("[\\s,]+")) {
                assertTrue(ALLOWED_COLOR.matcher(color).matches(),
                        "colours belong in the themes: " + declaration.group().trim());
            }
        }
        assertTrue(declarations > 50, "found only " + declarations + " declarations of colours");
    }

    /**
     * Returns the content of a stylesheet without its comments.
     */
    static String read(String path) throws IOException {
        try (InputStream stream = Theme.class.getResourceAsStream(path)) {
            assertNotNull(stream, path);
            String content = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
            return COMMENT.matcher(content).replaceAll("");
        }
    }

    private static Set<String> matches(Pattern pattern, int group, String text) {
        Set<String> found = new TreeSet<>();
        Matcher matcher = pattern.matcher(text);
        while (matcher.find()) {
            found.add(matcher.group(group));
        }
        return found;
    }
}
