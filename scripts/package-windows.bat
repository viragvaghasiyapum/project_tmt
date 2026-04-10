@echo off
:: =============================================================================
:: package-windows.bat  –  Build a self-contained .exe installer for TMT
::
:: MUST be run on a Windows machine with:
::   • JDK 21+   (jpackage must be on PATH)
::   • Maven 3.6+
::   • WiX Toolset 3.x  (for .exe via NSIS) OR WiX 4 (for .msi)
::       Download: https://github.com/wixtoolset/wix3/releases
::       Or NSIS:  https://nsis.sourceforge.io/Download
::   • PowerShell (for downloading JavaFX SDK)
::
:: The resulting .exe:
::   • Installs to %ProgramFiles%\TMT\
::   • Bundles its own JRE + JavaFX – no Java installation needed on end-user machine
::   • Auto-creates the H2 database under %USERPROFILE%\.tmt\ on first launch
:: =============================================================================

setlocal enabledelayedexpansion

set "SCRIPT_DIR=%~dp0"
set "PROJECT_DIR=%SCRIPT_DIR%.."
set "APP_NAME=TMT"
set "APP_VERSION=1.0"
set "JAVAFX_VERSION=21.0.1"
set "JAVAFX_SDK_DIR=%PROJECT_DIR%\build-tools\javafx-sdk-windows"
set "JAVAFX_DOWNLOAD_URL=https://download2.gluonhq.com/openjfx/%JAVAFX_VERSION%/openjfx-%JAVAFX_VERSION%_windows-x64_bin-sdk.zip"
set "JAVAFX_ZIP=%PROJECT_DIR%\build-tools\openjfx-windows.zip"
set "DIST_DIR=%PROJECT_DIR%\dist"
set "INPUT_DIR=%PROJECT_DIR%\build-tools\jpackage-input"
set "ICON=%PROJECT_DIR%\src\main\resources\icons\philipps-blue.ico"
set "FAT_JAR=%PROJECT_DIR%\target\thesis-management-tool-%APP_VERSION%-fat.jar"

:: ── 1. Verify prerequisites ──────────────────────────────────────────────────
echo =^> Checking prerequisites...

where java >nul 2>&1 || (echo ERROR: java not found. Install JDK 21+. && exit /b 1)
where jpackage >nul 2>&1 || (echo ERROR: jpackage not found. Ensure JAVA_HOME\bin is on PATH. && exit /b 1)
where mvn >nul 2>&1 || (echo ERROR: mvn not found. Install Maven 3.6+. && exit /b 1)
if not exist "%ICON%" (echo ERROR: Installer icon not found: %ICON% && exit /b 1)

:: ── 2. Download JavaFX SDK if not already present ───────────────────────────
if not exist "%PROJECT_DIR%\build-tools" mkdir "%PROJECT_DIR%\build-tools"

if not exist "%JAVAFX_SDK_DIR%" (
    echo =^> Downloading JavaFX SDK %JAVAFX_VERSION% for Windows...
    powershell -Command "Invoke-WebRequest -Uri '%JAVAFX_DOWNLOAD_URL%' -OutFile '%JAVAFX_ZIP%'"
    if errorlevel 1 (echo ERROR: Download failed. Check your internet connection. && exit /b 1)

    echo =^> Extracting JavaFX SDK...
    powershell -Command "Expand-Archive -Path '%JAVAFX_ZIP%' -DestinationPath '%PROJECT_DIR%\build-tools\fx-extract' -Force"
    :: The zip contains a single directory like javafx-sdk-21.0.1\
    for /d %%d in ("%PROJECT_DIR%\build-tools\fx-extract\*") do (
        move "%%d" "%JAVAFX_SDK_DIR%"
    )
    rd /s /q "%PROJECT_DIR%\build-tools\fx-extract"
    del /q "%JAVAFX_ZIP%"
    echo =^> JavaFX SDK ready at %JAVAFX_SDK_DIR%
) else (
    echo =^> JavaFX SDK already present at %JAVAFX_SDK_DIR%
)

:: ── 3. Build the fat JAR ─────────────────────────────────────────────────────
echo =^> Building fat JAR (mvn clean package -Pfat-jar)...
cd /d "%PROJECT_DIR%"
call mvn clean package -Pfat-jar -DskipTests -q
if errorlevel 1 (echo ERROR: Maven build failed. && exit /b 1)

if not exist "%FAT_JAR%" (
    echo ERROR: Expected fat JAR not found: %FAT_JAR%
    exit /b 1
)

:: ── 4. Prepare jpackage input directory ─────────────────────────────────────
if exist "%INPUT_DIR%" rd /s /q "%INPUT_DIR%"
mkdir "%INPUT_DIR%"
copy "%FAT_JAR%" "%INPUT_DIR%\app.jar" >nul

:: ── 5. Run jpackage ──────────────────────────────────────────────────────────
echo =^> Running jpackage to create .exe installer...
if exist "%DIST_DIR%" rd /s /q "%DIST_DIR%"
mkdir "%DIST_DIR%"

jpackage ^
    --type exe ^
    --name "%APP_NAME%" ^
    --app-version "%APP_VERSION%" ^
    --description "Thesis Management Tool - Universitaet Marburg" ^
    --vendor "Uni Marburg" ^
    --copyright "Universitaet Marburg" ^
    --input "%INPUT_DIR%" ^
    --main-jar "app.jar" ^
    --main-class "app.Main" ^
    --module-path "%JAVAFX_SDK_DIR%\lib" ^
    --add-modules "javafx.controls,javafx.fxml,javafx.base,javafx.graphics,javafx.media,javafx.web,jdk.unsupported,java.sql,java.naming,java.management,java.desktop,java.net.http,java.xml,jdk.localedata,jdk.charsets,jdk.crypto.ec,jdk.zipfs" ^
    --java-options "--add-modules javafx.controls,javafx.fxml,javafx.base,javafx.graphics,javafx.media,javafx.web" ^
    --java-options "--add-opens java.base/java.lang=ALL-UNNAMED" ^
    --java-options "--add-opens java.base/java.util=ALL-UNNAMED" ^
    --java-options "--add-opens java.base/java.io=ALL-UNNAMED" ^
    --java-options "--add-opens java.base/java.math=ALL-UNNAMED" ^
    --java-options "--add-opens java.base/java.time=ALL-UNNAMED" ^
    --java-options "--add-opens java.base/java.lang.reflect=ALL-UNNAMED" ^
    --java-options "--add-exports jdk.unsupported/sun.misc=ALL-UNNAMED" ^
    --java-options "-Dprism.lcdtext=true" ^
    --java-options "-Dprism.allowhidpi=true" ^
    --java-options "-Dglass.win.minHiDPI=1.0" ^
    --java-options "-Dtmt.windows.aumid=UniMarburg.TMT" ^
    --icon "%ICON%" ^
    --win-dir-chooser ^
    --win-menu ^
    --win-shortcut ^
    --win-shortcut-prompt ^
    --dest "%DIST_DIR%"

if errorlevel 1 (
    echo ERROR: jpackage failed. Make sure WiX Toolset or NSIS is installed.
    echo Get WiX 3: https://github.com/wixtoolset/wix3/releases
    exit /b 1
)

echo.
echo Done! Installer created in: %DIST_DIR%
dir /b "%DIST_DIR%\*.exe" 2>nul || echo (no .exe found - check jpackage output above)
