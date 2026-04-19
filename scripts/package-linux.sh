#!/usr/bin/env bash
# =============================================================================
# package-linux.sh  –  Build a self-contained .deb installer for TMT
#
# Requirements (all available via apt):
#   • JDK 21+   (must include jpackage – standard since JDK 14)
#   • Maven 3.6+
#   • curl or wget
#   • fakeroot + dpkg-dev  (for .deb creation, usually pre-installed)
#       sudo apt-get install -y fakeroot dpkg-dev
#
# The resulting .deb:
#   • Installs to /opt/TMT/
#   • Bundles its own JRE + JavaFX – no Java installation needed on end-user machine
#   • Auto-creates the H2 database under ~/.tmt/ on first launch
# =============================================================================

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_DIR="$(cd "$SCRIPT_DIR/.." && pwd)"

APP_NAME="TMT"
APP_VERSION="1.0"
JAVAFX_VERSION="21.0.1"
JAVAFX_SDK_DIR="$PROJECT_DIR/build-tools/javafx-sdk-linux"
JAVAFX_JMODS_DIR="$PROJECT_DIR/build-tools/javafx-jmods-linux"
JAVAFX_SDK_URL="https://download2.gluonhq.com/openjfx/${JAVAFX_VERSION}/openjfx-${JAVAFX_VERSION}_linux-x64_bin-sdk.zip"
JAVAFX_JMODS_URL="https://download2.gluonhq.com/openjfx/${JAVAFX_VERSION}/openjfx-${JAVAFX_VERSION}_linux-x64_bin-jmods.zip"
JAVAFX_SDK_ZIP="$PROJECT_DIR/build-tools/openjfx-linux-sdk.zip"
JAVAFX_JMODS_ZIP="$PROJECT_DIR/build-tools/openjfx-linux-jmods.zip"

DIST_DIR="$PROJECT_DIR/dist"
INPUT_DIR="$PROJECT_DIR/build-tools/jpackage-input"
ICON="$PROJECT_DIR/src/main/resources/icons/philipps-blue-installer.png"

# ── 1. Verify prerequisites ──────────────────────────────────────────────────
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

if [[ ! -f "$ICON" ]]; then
    echo "ERROR: Installer icon not found: $ICON" && exit 1
fi

if ! dpkg -l fakeroot &>/dev/null 2>&1; then
    echo "WARNING: fakeroot not installed. jpackage may fail to create .deb."
    echo "         Run: sudo apt-get install -y fakeroot dpkg-dev"
fi

# ── 2. Download JavaFX SDK (JARs for compile) and JMODs (for jpackage runtime) ──
mkdir -p "$PROJECT_DIR/build-tools"

if [[ ! -d "$JAVAFX_SDK_DIR" ]]; then
    echo "==> Downloading JavaFX SDK $JAVAFX_VERSION for Linux..."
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
    echo "==> Downloading JavaFX JMODs $JAVAFX_VERSION for Linux (required by jpackage)..."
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

# ── 3. Build the fat JAR ─────────────────────────────────────────────────────
echo "==> Building fat JAR (mvn clean package -Pfat-jar)..."
cd "$PROJECT_DIR"
mvn clean package -Pfat-jar -DskipTests -q

FAT_JAR="$PROJECT_DIR/target/thesis-management-tool-${APP_VERSION}-fat.jar"
if [[ ! -f "$FAT_JAR" ]]; then
    echo "ERROR: Expected fat JAR not found: $FAT_JAR" && exit 1
fi

# ── 4. Prepare jpackage input directory ─────────────────────────────────────
rm -rf "$INPUT_DIR"
mkdir -p "$INPUT_DIR"
cp "$FAT_JAR" "$INPUT_DIR/app.jar"

# ── 5. Run jpackage ──────────────────────────────────────────────────────────
echo "==> Running jpackage to create .deb..."
rm -rf "$DIST_DIR"
mkdir -p "$DIST_DIR"

# JVM options forwarded to the launched application:
#   --add-modules   : expose JavaFX named modules to the app (classpath unnamed module)
#   --add-opens     : allow Hibernate/H2/POI reflective access on JDK internals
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
    --type deb \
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
    --linux-package-name "tmt" \
    --linux-app-category "Education" \
    --linux-shortcut \
    --dest "$DIST_DIR"

DEB_FILE=$(ls -1 "$DIST_DIR"/*.deb 2>/dev/null | head -n 1 || true)
if [[ -n "$DEB_FILE" ]]; then
    echo "==> Patching desktop entry WMClass hints in $(basename "$DEB_FILE")..."
    PATCH_DIR=$(mktemp -d)
    UNPACKED_DIR="$PATCH_DIR/unpacked"
    dpkg-deb -R "$DEB_FILE" "$UNPACKED_DIR"

    DESKTOP_FILES=(
        "$UNPACKED_DIR/usr/share/applications/tmt-TMT.desktop"
        "$UNPACKED_DIR/opt/tmt/lib/tmt-TMT.desktop"
    )

    for desktop_file in "${DESKTOP_FILES[@]}"; do
        if [[ ! -f "$desktop_file" ]]; then
            continue
        fi

        if grep -q '^StartupWMClass=' "$desktop_file"; then
            sed -i 's/^StartupWMClass=.*/StartupWMClass=app.Main/' "$desktop_file"
        else
            sed -i '/^Icon=/a StartupWMClass=app.Main' "$desktop_file"
        fi

        if grep -q '^X-GNOME-WMClass=' "$desktop_file"; then
            sed -i 's/^X-GNOME-WMClass=.*/X-GNOME-WMClass=app.Main/' "$desktop_file"
        else
            sed -i '/^StartupWMClass=/a X-GNOME-WMClass=app.Main' "$desktop_file"
        fi
    done

    dpkg-deb -b "$UNPACKED_DIR" "$DEB_FILE" >/dev/null
    rm -rf "$PATCH_DIR"
fi

echo ""
echo "✅  Done! Installer created in: $DIST_DIR"
if ls -lh "$DIST_DIR"/*.deb 2>/dev/null; then
    :
else
    echo "ERROR: No .deb file was produced in $DIST_DIR" >&2
    exit 1
fi
