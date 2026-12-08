#!/bin/bash
# Builds the Windows installer of a release: an .exe that installs the application together with its own
# Java runtime, so nothing else has to be installed.
#
# It is built on Linux. NSIS writes the installer from windows-installer.nsi. The runtime is the latest
# Windows build of Eclipse Temurin for the Java release below. It is downloaded, checked against its
# published checksum and kept in .local/cache, so it is only downloaded again when a newer one is out.
#
# The version is the one in pom.xml. The result is .local/release/audiobook-creator-<version>.exe.
#
# Needs a JDK 25 or newer, NSIS (sudo apt install nsis), curl and unzip. Maven is fetched by ./mvnw.

set -euo pipefail
cd "$(dirname "$0")/.."

JAVA_RELEASE=25
RUNTIME_ADDRESS="https://api.adoptium.net/v3/binary/latest/$JAVA_RELEASE/ga/windows/x64/jre/hotspot/normal/eclipse"
RUNTIME_ARCHIVE=".local/cache/windows-java-runtime.zip"
RELEASE_DIR=".local/release"

if ! command -v makensis > /dev/null; then
    echo "NSIS is needed to build the Windows installer. Install it with: sudo apt install nsis" >&2
    exit 1
fi

VERSION="$(./mvnw -q help:evaluate -Dexpression=project.version -DforceStdout)"
if ! [[ "$VERSION" =~ ^[0-9]+(\.[0-9]+){1,3}$ ]]; then
    echo "Windows needs a version made of numbers, such as 2.0. The version in pom.xml is $VERSION." >&2
    exit 1
fi
# Windows records the version of a file as four numbers; the ones that the version lacks are zero
WINDOWS_VERSION="$VERSION"
while [[ "$WINDOWS_VERSION" != *.*.*.* ]]; do
    WINDOWS_VERSION="$WINDOWS_VERSION.0"
done

packaging/package-jar.sh

echo "Fetching the Java runtime for Windows"
# The address above leads on to the file of the latest build, and its checksum is published beside it
DOWNLOAD_ADDRESS="$(curl -fsS -o /dev/null -w '%{redirect_url}' "$RUNTIME_ADDRESS")"
CHECKSUM="$(curl -fsSL "$DOWNLOAD_ADDRESS.sha256.txt" | cut -d' ' -f1)"

# Tells whether the runtime in the cache is the latest build, unharmed
runtime_matches_checksum() {
    [ -f "$RUNTIME_ARCHIVE" ] && echo "$CHECKSUM  $RUNTIME_ARCHIVE" | sha256sum --check --status
}

if ! runtime_matches_checksum; then
    mkdir -p "$(dirname "$RUNTIME_ARCHIVE")"
    curl -fL --progress-bar -o "$RUNTIME_ARCHIVE" "$DOWNLOAD_ADDRESS"
    if ! runtime_matches_checksum; then
        rm -f "$RUNTIME_ARCHIVE"
        echo "The downloaded Java runtime does not match its published checksum." >&2
        exit 1
    fi
fi

# What the installer installs: the JAR, the icon of the shortcuts and the runtime
SOURCE_DIR="$(mktemp -d)"
trap 'rm -rf "$SOURCE_DIR"' EXIT
cp "$RELEASE_DIR/audiobook-creator-$VERSION.jar" "$SOURCE_DIR/audiobook-creator.jar"
cp packaging/audiobook-creator.ico "$SOURCE_DIR/"
# The archive holds one folder, named after the version of the runtime
unzip -q "$RUNTIME_ARCHIVE" -d "$SOURCE_DIR/unpacked"
mv "$SOURCE_DIR"/unpacked/* "$SOURCE_DIR/runtime"
rmdir "$SOURCE_DIR/unpacked"

echo "Creating the Windows installer"
INSTALLER="$RELEASE_DIR/audiobook-creator-$VERSION.exe"
makensis -V2 -DVERSION="$VERSION" -DWINDOWS_VERSION="$WINDOWS_VERSION" -DSOURCE="$SOURCE_DIR" \
    -DOUTPUT="$PWD/$INSTALLER" packaging/windows-installer.nsi

echo "Created $INSTALLER"
