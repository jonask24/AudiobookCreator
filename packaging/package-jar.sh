#!/bin/bash
# Builds the JAR of a release: one file that runs on Linux and on Windows, wherever Java 25 or newer is
# installed. The other packaging scripts start from it.
#
# The version is the one in pom.xml. The result is .local/release/audiobook-creator-<version>.jar.
#
# Needs a JDK 25 or newer and unzip. Maven is fetched by ./mvnw.

set -euo pipefail
cd "$(dirname "$0")/.."

# Prints a value of the Maven project, such as its version
evaluate() {
    ./mvnw -q help:evaluate -Dexpression="$1" -DforceStdout
}

VERSION="$(evaluate project.version)"
BUILT_JAR=".local/build/audiobook-creator.jar"
RELEASE_DIR=".local/release"
RELEASE_JAR="$RELEASE_DIR/audiobook-creator-$VERSION.jar"

echo "Building and testing version $VERSION"
./mvnw clean verify

# The JAR takes only the Windows-specific parts from the Windows library of JavaFX; pom.xml lists them. A
# new version of JavaFX may bring parts that the list does not know, and they must not be left out unnoticed.
JAVAFX_VERSION="$(evaluate javafx.version)"
WINDOWS_LIBRARY="$(evaluate settings.localRepository)/org/openjfx/javafx-graphics/$JAVAFX_VERSION"
WINDOWS_LIBRARY="$WINDOWS_LIBRARY/javafx-graphics-$JAVAFX_VERSION-win.jar"
# One fixed sorting order for both lists, whatever the language settings of the system
export LC_ALL=C
MISSING="$(comm -23 \
    <(unzip -Z1 "$WINDOWS_LIBRARY" | grep -v -e '/$' -e '^module-info\.class$' | sort) \
    <(unzip -Z1 "$BUILT_JAR" | sort))"
if [ -n "$MISSING" ]; then
    echo "The JAR lacks these files of the Windows library of JavaFX. Add them to the list in pom.xml:" >&2
    echo "$MISSING" >&2
    exit 1
fi

mkdir -p "$RELEASE_DIR"
cp "$BUILT_JAR" "$RELEASE_JAR"
echo "Created $RELEASE_JAR"
