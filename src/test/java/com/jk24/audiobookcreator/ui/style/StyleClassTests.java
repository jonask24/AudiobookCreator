package com.jk24.audiobookcreator.ui.style;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests that the style class names used from Java exist in the shared stylesheet.
 */
public class StyleClassTests {

    @Test
    public void everyStyleClassIsDefinedInTheApplicationStylesheet() throws Exception {
        String stylesheet = ThemeTests.read(Theme.APPLICATION_STYLESHEET);

        for (Field constant : StyleClass.class.getFields()) {
            String styleClass = (String) constant.get(null);
            Pattern selector = Pattern.compile("\\." + Pattern.quote(styleClass) + "(?![a-z-])");
            assertTrue(selector.matcher(stylesheet).find(), "no rule for the style class " + styleClass);
        }
    }
}
