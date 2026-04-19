#!/usr/bin/env bash
# =============================================================================
# package-macos.sh  –  Build a self-contained .dmg installer for TMT
#
# Requirements:
#   • macOS machine with JDK 21+ (jpackage must be on PATH)
#   • Maven 3.6+
#   • curl or wget
#
# The resulting .dmg:
#   • Bundles its own JRE + JavaFX
#   • Uses branded installer/app icon from resources/icons
# =============================================================================

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_DIR="$(cd "$SCRIPT_DIR/.." && pwd)"

APP_NAME="TMT"
APP_VERSION="1.0"
JAVAFX_VERSION="21.0.1"
DIST_DIR="$PROJECT_DIR/dist"
INPUT_DIR="$PROJECT_DIR/build-tools/jpackage-input"
ICON="$PROJECT_DIR/src/main/resources/icons/philipps-blue.icns"

ARCH="$(uname -m)"
case "$ARCH" in
    arm64|aarch64)
        JAVAFX_PLATFORM_SUFFIX="osx-aarch64"
        JAVAFX_ARCH_TAG="macos-aarch64"
        ;;
    x86_64|amd64)
        JAVAFX_PLATFORM_SUFFIX="osx-x64"
        JAVAFX_ARCH_TAG="macos-x64"
        ;;
    *)
        echo "ERROR: Unsupported macOS architecture: $ARCH"
        exit 1
        ;;
esac

JAVAFX_SDK_DIR="$PROJECT_DIR/build-tools/javafx-sdk-${JAVAFX_ARCH_TAG}"
JAVAFX_JMODS_DIR="$PROJECT_DIR/build-tools/javafx-jmods-${JAVAFX_ARCH_TAG}"
JAVAFX_SDK_URL="https://download2.gluonhq.com/openjfx/${JAVAFX_VERSION}/openjfx-${JAVAFX_VERSION}_${JAVAFX_PLATFORM_SUFFIX}_bin-sdk.zip"
JAVAFX_JMODS_URL="https://download2.gluonhq.com/openjfx/${JAVAFX_VERSION}/openjfx-${JAVAFX_VERSION}_${JAVAFX_PLATFORM_SUFFIX}_bin-jmods.zip"
JAVAFX_SDK_ZIP="$PROJECT_DIR/build-tools/openjfx-${JAVAFX_ARCH_TAG}-sdk.zip"
JAVAFX_JMODS_ZIP="$PROJECT_DIR/build-tools/openjfx-${JAVAFX_ARCH_TAG}-jmods.zip"

echo "==> Checking prerequisites..."
if ! command -v java &>/dev/null; then
    echo "ERROR: java not found. Install JDK 21+." && exit 1
fi

JAVA_VER=$(java -version 2>&1 | awk -F '"' '/version/ {print $2}' | cut -d. -f1)
if [[ "$JAVA_VER" -lt 21 ]]; then
    echo "ERROR: JDK 21+ required (found Java $JAVA_VER)." && exit 1
fi

if ! command -v jpackage &>/dev/null; then
    echo "ERROR: jpackage not found. Ensure JAVA_HOME/bin is on PATH." && exit 1
fi

if ! command -v mvn &>/dev/null; then
    echo "ERROR: mvn not found. Install Maven 3.6+." && exit 1
fi

if ! command -v unzip &>/dev/null; then
    echo "ERROR: unzip not found. Install unzip." && exit 1
fi

if [[ ! -f "$ICON" ]]; then
    echo "ERROR: Installer icon not found: $ICON" && exit 1
fi

mkdir -p "$PROJECT_DIR/build-tools"

if [[ ! -d "$JAVAFX_SDK_DIR" ]]; then
    echo "==> Downloading JavaFX SDK $JAVAFX_VERSION for macOS ($ARCH)..."
    if command -v curl &>/dev/null; then
        curl -L -o "$JAVAFX_SDK_ZIP" "$JAVAFX_SDK_URL"
    else
        wget -O "$JAVAFX_SDK_ZIP" "$JAVAFX_SDK_URL"
    fi
    echo "==> Extracting JavaFX SDK..."
    unzip -q "$JAVAFX_SDK_ZIP" -d "$PROJECT_DIR/build-tools/fx-sdk-extract"
    EXTRACTED=$(find "$PROJECT_DIR/build-tools/fx-sdk-extract" -maxdepth 1 -mindepth 1 -type d | head -1)
    mv "$EXTRACTED" "$JAVAFX_SDK_DIR"
    rm -rf "$PROJECT_DIR/build-tools/fx-sdk-extract" "$JAVAFX_SDK_ZIP"
    echo "==> JavaFX SDK ready at $JAVAFX_SDK_DIR"
else
    echo "==> JavaFX SDK already present at $JAVAFX_SDK_DIR"
fi

if [[ ! -d "$JAVAFX_JMODS_DIR" ]]; then
    echo "==> Downloading JavaFX JMODs $JAVAFX_VERSION for macOS ($ARCH)..."
    if command -v curl &>/dev/null; then
        curl -L -o "$JAVAFX_JMODS_ZIP" "$JAVAFX_JMODS_URL"
    else
        wget -O "$JAVAFX_JMODS_ZIP" "$JAVAFX_JMODS_URL"
    fi
    echo "==> Extracting JavaFX JMODs..."
    unzip -q "$JAVAFX_JMODS_ZIP" -d "$PROJECT_DIR/build-tools/fx-jmods-extract"
    EXTRACTED=$(find "$PROJECT_DIR/build-tools/fx-jmods-extract" -maxdepth 1 -mindepth 1 -type d | head -1)
    mv "$EXTRACTED" "$JAVAFX_JMODS_DIR"
    rm -rf "$PROJECT_DIR/build-tools/fx-jmods-extract" "$JAVAFX_JMODS_ZIP"
    echo "==> JavaFX JMODs ready at $JAVAFX_JMODS_DIR"
else
    echo "==> JavaFX JMODs already present at $JAVAFX_JMODS_DIR"
fi

echo "==> Building fat JAR (mvn clean package -Pfat-jar)..."
cd "$PROJECT_DIR"
mvn clean package -Pfat-jar -DskipTests -q

FAT_JAR="$PROJECT_DIR/target/thesis-management-tool-${APP_VERSION}-fat.jar"
if [[ ! -f "$FAT_JAR" ]]; then
    echo "ERROR: Expected fat JAR not found: $FAT_JAR" && exit 1
fi

rm -rf "$INPUT_DIR"
mkdir -p "$INPUT_DIR"
cp "$FAT_JAR" "$INPUT_DIR/app.jar"

echo "==> Running jpackage to create .dmg..."
rm -rf "$DIST_DIR"
mkdir -p "$DIST_DIR"

JAVA_OPTS=(
    "--add-modules javafx.controls,javafx.fxml,javafx.base,javafx.graphics,javafx.media,javafx.web"
    "--add-opens java.base/java.lang=ALL-UNNAMED"
    "--add-opens java.base/java.util=ALL-UNNAMED"
    "--add-opens java.base/java.io=ALL-UNNAMED"
    "--add-opens java.base/java.math=ALL-UNNAMED"
    "--add-opens java.base/java.time=ALL-UNNAMED"
    "--add-opens java.base/java.lang.reflect=ALL-UNNAMED"
    "--add-exports jdk.unsupported/sun.misc=ALL-UNNAMED"
)

JAVA_OPTS_ARGS=()
for opt in "${JAVA_OPTS[@]}"; do
    JAVA_OPTS_ARGS+=(--java-options "$opt")
done

jpackage \
    --type dmg \
    --name "$APP_NAME" \
    --app-version "$APP_VERSION" \
    --description "Thesis Management Tool – Universität Marburg" \
    --vendor "Uni Marburg" \
    --copyright "Universität Marburg" \
    --input "$INPUT_DIR" \
    --main-jar "app.jar" \
    --main-class "app.Main" \
    --module-path "$JAVAFX_JMODS_DIR" \
    --add-modules "javafx.controls,javafx.fxml,javafx.base,javafx.graphics,javafx.media,javafx.web,jdk.unsupported,java.sql,java.naming,java.management,java.desktop,java.net.http,java.xml,jdk.localedata,jdk.charsets,jdk.crypto.ec,jdk.zipfs" \
    "${JAVA_OPTS_ARGS[@]}" \
    --icon "$ICON" \
    --mac-package-identifier "de.unimarburg.tmt" \
    --dest "$DIST_DIR"

echo ""
echo "✅  Done! Installer created in: $DIST_DIR"
if ls -lh "$DIST_DIR"/*.dmg 2>/dev/null; then
    :
else
    echo "ERROR: No .dmg file was produced in $DIST_DIR" >&2
    exit 1
fi
