#!/bin/bash
# Builds the Linux installer of a release: a .deb package that brings its own Java runtime, so nothing else
# has to be installed.
#
# The version is the one in pom.xml. The result is
# .local/release/audiobook-creator_<version>_<architecture>.deb.
#
# Needs a JDK 25 or newer (for jpackage), fakeroot, dpkg-deb and unzip. Maven is fetched by ./mvnw.

set -euo pipefail
cd "$(dirname "$0")/.."

packaging/package-jar.sh

VERSION="$(./mvnw -q help:evaluate -Dexpression=project.version -DforceStdout)"
RELEASE_DIR=".local/release"
JAR_NAME="audiobook-creator.jar"

# jpackage bundles everything in its input folder, so the folder holds the application JAR alone
INPUT_DIR="$(mktemp -d)"
trap 'rm -rf "$INPUT_DIR"' EXIT
cp "$RELEASE_DIR/audiobook-creator-$VERSION.jar" "$INPUT_DIR/$JAR_NAME"

echo "Creating the Linux installer"
jpackage --input "$INPUT_DIR" \
  --name "Audiobook Creator" \
  --linux-package-name "audiobook-creator" \
  --main-jar "$JAR_NAME" \
  --main-class com.jk24.audiobookcreator.AudiobookCreatorLauncher \
  --java-options "--enable-native-access=ALL-UNNAMED" \
  --type deb \
  --icon src/main/resources/icons/audiobook-creator.png \
  --app-version "$VERSION" \
  --vendor "jk24" \
  --description "Joins audio files into one M4B audiobook with metadata and cover art" \
  --linux-shortcut \
  --linux-menu-group "AudioVideo;Audio" \
  --dest "$RELEASE_DIR"

echo "Created $RELEASE_DIR/audiobook-creator_${VERSION}_$(dpkg --print-architecture).deb"
