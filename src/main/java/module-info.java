/**
 * Audiobook Creator: a desktop application that joins audio files into one
 * M4B audiobook with metadata and cover art.
 */
// Two pieces of the compiler's advice do not apply here. The name follows the package, and the digits that
// end "jk24" are part of that name, not a version number. And the library that brings ffmpeg, JAVE, has no
// module descriptor of its own, so it can only be required as an automatic module.
@SuppressWarnings({"module", "requires-automatic"})
module com.jk24.audiobookcreator {
    requires javafx.controls;
    requires java.prefs;
    requires jave.core;
    requires org.slf4j;

    // JavaFX creates the application class itself and therefore needs access to its package
    exports com.jk24.audiobookcreator.ui to javafx.graphics;
}
