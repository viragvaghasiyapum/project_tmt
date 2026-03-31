package app.services;

import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.util.Duration;
import org.controlsfx.control.Notifications;

/**
 * Service for showing desktop notifications using ControlsFX
 */
public class DesktopNotificationService {
    
    private static DesktopNotificationService instance;
    private ConfigService configService;
    
    private DesktopNotificationService() {
        this(new ConfigService());
    }

    DesktopNotificationService(ConfigService configService) {
        this.configService = configService;
    }
    
    public static DesktopNotificationService getInstance() {
        if (instance == null) {
            instance = new DesktopNotificationService();
        }
        return instance;
    }
    
    /**
     * Show email activity notification with counts
     */
    public void notifyEmailActivity(int sentCount, int failedCount, String category) {
        if (!isEmailActivityNotificationsEnabled()) {
            return;
        }
        
        String title = "Email Activity - " + category;
        String message = String.format("Sent: %d\nFailed: %d", sentCount, failedCount);
        
        if (sentCount > 0 && failedCount == 0) {
            showSuccessNotification(title, message);
        } else if (failedCount > 0) {
            showWarningNotification(title, message);
        } else {
            showInfoNotification(title, message);
        }
    }
    
    /**
     * Show backup notification
     */
    public void notifyBackup(String status, String message) {
        if (!isBackupNotificationsEnabled()) {
            return;
        }
        
        String title = "Backup Operation";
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
        
        String title = operation + " Operation";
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
    protected void showSuccessNotification(String title, String message) {
        Platform.runLater(() -> {
            try {
                Notifications.create()
                    .title(title)
                    .text(message)
                    .hideAfter(Duration.seconds(5))
                    .position(Pos.TOP_RIGHT)
                    .showInformation();
            } catch (Exception e) {
                System.out.println("[SUCCESS] " + title + ": " + message);
            }
        });
    }
    
    /**
     * Show error notification (red)
     */
    protected void showErrorNotification(String title, String message) {
        Platform.runLater(() -> {
            try {
                Notifications.create()
                    .title(title)
                    .text(message)
                    .hideAfter(Duration.seconds(7))
                    .position(Pos.TOP_RIGHT)
                    .showError();
            } catch (Exception e) {
                System.out.println("[ERROR] " + title + ": " + message);
            }
        });
    }
    
    /**
     * Show warning notification (orange)
     */
    protected void showWarningNotification(String title, String message) {
        Platform.runLater(() -> {
            try {
                Notifications.create()
                    .title(title)
                    .text(message)
                    .hideAfter(Duration.seconds(6))
                    .position(Pos.TOP_RIGHT)
                    .showWarning();
            } catch (Exception e) {
                System.out.println("[WARNING] " + title + ": " + message);
            }
        });
    }
    
    /**
     * Show info notification (blue)
     */
    protected void showInfoNotification(String title, String message) {
        Platform.runLater(() -> {
            try {
                Notifications.create()
                    .title(title)
                    .text(message)
                    .hideAfter(Duration.seconds(5))
                    .position(Pos.TOP_RIGHT)
                    .showInformation();
            } catch (Exception e) {
                System.out.println("[INFO] " + title + ": " + message);
            }
        });
    }
    
    /**
     * Check if desktop notifications are enabled globally
     */
    private boolean isDesktopNotificationsEnabled() {
        // Master toggle - if this is false, no desktop notifications will be shown
        return true; // Can be controlled by a global setting if needed
    }
    
    /**
     * Check if email activity notifications are enabled
     */
    private boolean isEmailActivityNotificationsEnabled() {
        return isDesktopNotificationsEnabled() && 
               Boolean.parseBoolean(configService.getValue("general", "notify_email_activity", "true"));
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
