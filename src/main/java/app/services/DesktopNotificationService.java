package app.services;

import app.utils.I18nManager;

import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.Image;
import java.awt.SystemTray;
import java.awt.TrayIcon;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import javax.imageio.ImageIO;

import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.util.Duration;
import org.controlsfx.control.Notifications;

/**
 * Service for showing desktop notifications using ControlsFX
 */
public class DesktopNotificationService {

    private static final String APP_NAME = "TMT";
    private static final String APP_ICON_PNG_RESOURCE = "/icons/philipps-blue.png";
    private static final String APP_ICON_ICO_RESOURCE = "/icons/philipps-blue.ico";
    private static final ExecutorService NOTIFICATION_EXECUTOR = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "tmt-notification-dispatcher");
        thread.setDaemon(true);
        return thread;
    });
    
    private static DesktopNotificationService instance;
    private ConfigService configService;
    private I18nManager i18n;
    private TrayIcon trayIcon;
    private String linuxIconPath;
    private String windowsIconPath;
    
    private DesktopNotificationService() {
        this.configService = new ConfigService();
        this.i18n = I18nManager.getInstance();
    }

    private enum NotificationLevel {
        INFO,
        SUCCESS,
        WARNING,
        ERROR
    }
    
    public static DesktopNotificationService getInstance() {
        if (instance == null) {
            instance = new DesktopNotificationService();
        }
        return instance;
    }
    
    /**
     * Show backup notification
     */
    public void notifyBackup(String status, String message) {
        if (!isBackupNotificationsEnabled()) {
            return;
        }
        
        String title = i18n.getString("notification.backup.title");
        String fullMessage = message;
        
        switch (status.toLowerCase()) {
            case "success":
            case "successful":
                showSuccessNotification(title, fullMessage);
                break;
            case "failed":
                showErrorNotification(title, fullMessage);
                break;
            case "exception":
            case "warning":
                showWarningNotification(title, fullMessage);
                break;
            default:
                showInfoNotification(title, fullMessage);
        }
    }
    
    /**
     * Show import/export notification
     */
    public void notifyImportExport(String operation, String status, String details) {
        if (!isImportExportNotificationsEnabled()) {
            return;
        }
        
        String title = operation;
        String message = details;
        
        switch (status.toLowerCase()) {
            case "success":
            case "successful":
                showSuccessNotification(title, message);
                break;
            case "failed":
                showErrorNotification(title, message);
                break;
            case "exception":
            case "warning":
                showWarningNotification(title, message);
                break;
            default:
                showInfoNotification(title, message);
        }
    }
    
    /**
     * Generic notification method for any operation
     * @param title Notification title
     * @param status Status level: "success", "error", "warning", or "info"
     * @param message Notification message
     */
    public void notify(String title, String status, String message) {
        if (!isDesktopNotificationsEnabled()) {
            return;
        }
        
        switch (status.toLowerCase()) {
            case "success":
            case "successful":
                showSuccessNotification(title, message);
                break;
            case "error":
            case "failed":
                showErrorNotification(title, message);
                break;
            case "warning":
                showWarningNotification(title, message);
                break;
            case "info":
            default:
                showInfoNotification(title, message);
        }
    }
    
    /**
     * Show success notification (green)
     */
    private void showSuccessNotification(String title, String message) {
        showNotification(title, message, NotificationLevel.SUCCESS);
    }
    
    /**
     * Show error notification (red)
     */
    private void showErrorNotification(String title, String message) {
        showNotification(title, message, NotificationLevel.ERROR);
    }
    
    /**
     * Show warning notification (orange)
     */
    private void showWarningNotification(String title, String message) {
        showNotification(title, message, NotificationLevel.WARNING);
    }
    
    /**
     * Show info notification (blue)
     */
    private void showInfoNotification(String title, String message) {
        showNotification(title, message, NotificationLevel.INFO);
    }

    private void showNotification(String title, String message, NotificationLevel level) {
        String safeTitle = sanitize(title, i18n.getString("notification.default.title"));
        String safeMessage = sanitize(message, "");
        String brandedTitle = createBrandedTitle(safeTitle);

        NOTIFICATION_EXECUTOR.execute(() -> {
            try {
                if (tryNativeOsNotification(brandedTitle, safeMessage, level)) {
                    return;
                }

                if (trySystemTrayNotification(brandedTitle, safeMessage, level)) {
                    return;
                }

                showControlsFxNotification(brandedTitle, safeMessage, level);
            } catch (Exception e) {
                showControlsFxNotification(brandedTitle, safeMessage, level);
            }
        });
    }

    private void showControlsFxNotification(String title, String message, NotificationLevel level) {
        Platform.runLater(() -> {
            try {
                Notifications notification = Notifications.create()
                    .title(title)
                    .text(message)
                    .position(Pos.TOP_RIGHT);

                switch (level) {
                    case ERROR:
                        notification.hideAfter(Duration.seconds(7)).showError();
                        break;
                    case WARNING:
                        notification.hideAfter(Duration.seconds(6)).showWarning();
                        break;
                    case SUCCESS:
                    case INFO:
                    default:
                        notification.hideAfter(Duration.seconds(5)).showInformation();
                        break;
                }
            } catch (Exception e) {
                // Notification failed silently
            }
        });
    }

    private String createBrandedTitle(String title) {
        if (title.equalsIgnoreCase(APP_NAME) || title.startsWith(APP_NAME + " - ")) {
            return title;
        }
        return APP_NAME + " - " + title;
    }

    private String sanitize(String value, String fallback) {
        if (value == null) {
            return fallback;
        }
        String trimmed = value.trim();
        if (trimmed.isEmpty()) {
            return fallback;
        }
        return trimmed;
    }

    private boolean tryNativeOsNotification(String title, String message, NotificationLevel level) {
        String osName = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);

        if (osName.contains("linux")) {
            return tryLinuxNotification(title, message, level);
        }

        if (osName.contains("mac")) {
            return tryMacNotification(title, message, level);
        }

        if (osName.contains("win")) {
            return tryWindowsNotification(title, message, level);
        }

        return false;
    }

    private boolean tryLinuxNotification(String title, String message, NotificationLevel level) {
        List<String> command = new ArrayList<>();
        command.add("notify-send");
        command.add("--app-name");
        command.add(APP_NAME);

        String iconPath = getLinuxIconPath();
        if (iconPath != null) {
            command.add("--icon");
            command.add(iconPath);
        }

        command.add("--urgency");
        command.add(toLinuxUrgency(level));
        command.add("-h");
        command.add("string:sound-name:" + toLinuxSoundName(level));
        command.add(title);
        command.add(message);
        return runCommand(command);
    }

    private String toLinuxUrgency(NotificationLevel level) {
        switch (level) {
            case ERROR:
                return "critical";
            case WARNING:
                return "normal";
            case SUCCESS:
            case INFO:
            default:
                return "normal";
        }
    }

    private String toLinuxSoundName(NotificationLevel level) {
        switch (level) {
            case ERROR:
                return "dialog-error";
            case WARNING:
                return "dialog-warning";
            case SUCCESS:
                return "complete";
            case INFO:
            default:
                return "message-new-instant";
        }
    }

    private boolean tryMacNotification(String title, String message, NotificationLevel level) {
        String soundName = toMacSoundName(level);
        String script = "display notification \"" + escapeForAppleScript(message)
            + "\" with title \"" + escapeForAppleScript(title) + "\""
            + " sound name \"" + escapeForAppleScript(soundName) + "\"";
        return runCommand(List.of("osascript", "-e", script));
    }

    private String toMacSoundName(NotificationLevel level) {
        switch (level) {
            case ERROR:
                return "Basso";
            case WARNING:
                return "Funk";
            case SUCCESS:
                return "Glass";
            case INFO:
            default:
                return "Submarine";
        }
    }

    private String escapeForAppleScript(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private boolean tryWindowsNotification(String title, String message, NotificationLevel level) {
        String iconName = toWindowsIcon(level);
        String soundName = toWindowsSoundName(level);
        String customIconPath = getWindowsIconPath();

        String iconAssignment;
        if (customIconPath != null) {
            iconAssignment = "$notify.Icon = New-Object System.Drawing.Icon('"
                + escapeForPowerShell(customIconPath) + "'); ";
        } else {
            iconAssignment = "$notify.Icon = [System.Drawing.SystemIcons]::" + iconName + "; ";
        }

        String script = "Add-Type -AssemblyName System.Windows.Forms; "
            + "Add-Type -AssemblyName System.Drawing; "
            + "$notify = New-Object System.Windows.Forms.NotifyIcon; "
            + iconAssignment
            + "$notify.BalloonTipTitle = '" + escapeForPowerShell(title) + "'; "
            + "$notify.BalloonTipText = '" + escapeForPowerShell(message) + "'; "
            + "$notify.Visible = $true; "
            + "[System.Media.SystemSounds]::" + soundName + ".Play(); "
            + "$notify.ShowBalloonTip(4000); "
            + "Start-Sleep -Milliseconds 4500; "
            + "$notify.Dispose();";

        List<String> command = new ArrayList<>();
        command.add("powershell");
        command.add("-NoProfile");
        command.add("-ExecutionPolicy");
        command.add("Bypass");
        command.add("-Command");
        command.add(script);
        return runCommand(command);
    }

    private String toWindowsIcon(NotificationLevel level) {
        switch (level) {
            case ERROR:
                return "Error";
            case WARNING:
                return "Warning";
            case SUCCESS:
            case INFO:
            default:
                return "Information";
        }
    }

    private String toWindowsSoundName(NotificationLevel level) {
        switch (level) {
            case ERROR:
                return "Hand";
            case WARNING:
                return "Exclamation";
            case SUCCESS:
                return "Asterisk";
            case INFO:
            default:
                return "Beep";
        }
    }

    private String escapeForPowerShell(String value) {
        return value.replace("'", "''");
    }

    private boolean runCommand(List<String> command) {
        try {
            new ProcessBuilder(command).start();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private boolean trySystemTrayNotification(String title, String message, NotificationLevel level) {
        try {
            if (GraphicsEnvironment.isHeadless() || !SystemTray.isSupported()) {
                return false;
            }

            TrayIcon icon = getOrCreateTrayIcon();
            if (icon == null) {
                return false;
            }

            icon.displayMessage(title, message, toTrayMessageType(level));
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private synchronized TrayIcon getOrCreateTrayIcon() {
        if (trayIcon != null) {
            return trayIcon;
        }

        try {
            Image trayImage = loadTrayImage();
            if (trayImage == null) {
                BufferedImage fallbackImage = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
                Graphics2D graphics = fallbackImage.createGraphics();
                graphics.dispose();
                trayImage = fallbackImage;
            }

            TrayIcon newTrayIcon = new TrayIcon(trayImage, APP_NAME);
            newTrayIcon.setImageAutoSize(true);
            SystemTray.getSystemTray().add(newTrayIcon);
            trayIcon = newTrayIcon;
            return trayIcon;
        } catch (Exception e) {
            return null;
        }
    }

    private Image loadTrayImage() {
        try (InputStream iconStream = DesktopNotificationService.class.getResourceAsStream(APP_ICON_PNG_RESOURCE)) {
            if (iconStream == null) {
                return null;
            }

            BufferedImage sourceImage = ImageIO.read(iconStream);
            if (sourceImage == null) {
                return null;
            }

            return sourceImage.getScaledInstance(16, 16, Image.SCALE_SMOOTH);
        } catch (Exception e) {
            return null;
        }
    }

    private synchronized String getLinuxIconPath() {
        if (linuxIconPath != null) {
            return linuxIconPath;
        }
        linuxIconPath = extractResourceIconToTempFile(APP_ICON_PNG_RESOURCE, ".png");
        return linuxIconPath;
    }

    private synchronized String getWindowsIconPath() {
        if (windowsIconPath != null) {
            return windowsIconPath;
        }
        windowsIconPath = extractResourceIconToTempFile(APP_ICON_ICO_RESOURCE, ".ico");
        return windowsIconPath;
    }

    private String extractResourceIconToTempFile(String resourcePath, String suffix) {
        try (InputStream iconStream = DesktopNotificationService.class.getResourceAsStream(resourcePath)) {
            if (iconStream == null) {
                return null;
            }

            Path tempIconPath = Files.createTempFile("tmt-notification-icon-", suffix);
            Files.copy(iconStream, tempIconPath, StandardCopyOption.REPLACE_EXISTING);
            tempIconPath.toFile().deleteOnExit();
            return tempIconPath.toAbsolutePath().toString();
        } catch (Exception e) {
            return null;
        }
    }

    private TrayIcon.MessageType toTrayMessageType(NotificationLevel level) {
        switch (level) {
            case ERROR:
                return TrayIcon.MessageType.ERROR;
            case WARNING:
                return TrayIcon.MessageType.WARNING;
            case SUCCESS:
            case INFO:
            default:
                return TrayIcon.MessageType.INFO;
        }
    }
    
    /**
     * Check if desktop notifications are enabled globally
     */
    private boolean isDesktopNotificationsEnabled() {
        // Master toggle - if this is false, no desktop notifications will be shown
        return true; // Can be controlled by a global setting if needed
    }
    
    /**
     * Check if backup notifications are enabled
     */
    private boolean isBackupNotificationsEnabled() {
        return isDesktopNotificationsEnabled() && 
               Boolean.parseBoolean(configService.getValue("general", "notify_backup", "true"));
    }
    
    /**
     * Check if import/export notifications are enabled
     */
    private boolean isImportExportNotificationsEnabled() {
        return isDesktopNotificationsEnabled() && 
               Boolean.parseBoolean(configService.getValue("general", "notify_export_import", "true"));
    }
}
