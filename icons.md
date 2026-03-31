https://creatorsrepo.com/icons?system=material

## Installer icon mapping (all platforms)

- Linux installer script (`scripts/package-linux.sh`) uses:
	- `src/main/resources/icons/philipps-blue-installer.png`
- Windows installer script (`scripts/package-windows.bat`) uses:
	- `src/main/resources/icons/philipps-blue.ico`
- macOS installer script (`scripts/package-macos.sh`) uses:
	- `src/main/resources/icons/philipps-blue.icns`

## Linux dock mapping note

- Linux packaging (`scripts/package-linux.sh` and CI workflow) patches generated desktop entries with:
	- `StartupWMClass=app.Main`
	- `X-GNOME-WMClass=app.Main`
- This is required so GNOME dock/taskbar maps the running JavaFX window to the installed launcher icon.