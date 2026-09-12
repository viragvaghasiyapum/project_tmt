package app.services;

import app.entities.Thesis;
import app.config.LogManager;
import app.utils.I18nManager;

import java.awt.Desktop;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;

/**
 * Service for generating and opening mailto links
 * Replaces automated email sending with user-initiated email composition
 */
public class MailtoLinkService {
    
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private static MailtoLinkService instance;
    private ConfigService configService;
    private I18nManager i18n;
    
    private MailtoLinkService() {
        this.configService = new ConfigService();
        this.i18n = I18nManager.getInstance();
    }
    
    public static synchronized MailtoLinkService getInstance() {
        if (instance == null) {
            instance = new MailtoLinkService();
        }
        return instance;
    }
    
    /**
     * Open email client with deadline reminder for a thesis
     */
    public void openDeadlineReminderEmail(Thesis thesis) {
        new Thread(() -> {
            try {
                String studentEmail = thesis.getUniEmail();
                String studentName = thesis.getName() + " " + thesis.getSurname();
                String thesisTitle = thesis.getTitle();
                String deadline = thesis.getEffectiveDeadline().format(DATE_FORMATTER);
                
                // Get template
                String template = configService.getValue("email_and_templates", "thesis_reminder_template",
                    "Dear {student_name},\\n\\nThis is a reminder that your thesis \"{thesis_title}\" is due on {deadline}.\\n\\nPlease ensure timely submission.");
                
                // Replace placeholders
                String body = template
                    .replace("{student_name}", studentName)
                    .replace("{thesis_title}", thesisTitle)
                    .replace("{deadline}", deadline)
                    .replace("\\n", "\n");
                
                String subject = "Thesis Deadline Reminder: " + thesisTitle;
                
                openMailtoLink(studentEmail, subject, body);
                
                LogManager.logSystemInfo("Opened deadline reminder email for: " + studentName);
                
                // Show success notification
                javafx.application.Platform.runLater(() -> {
                    app.services.DesktopNotificationService.getInstance()
                        .notifyImportExport(
                            i18n.getString("notification.email.opened.title"),
                            "success",
                            i18n.getString("notification.email.deadline.opened", studentName)
                        );
                });
            } catch (Exception e) {
                LogManager.logSystemError("Failed to open deadline reminder email", e);
                
                // Show error notification
                javafx.application.Platform.runLater(() -> {
                    app.services.DesktopNotificationService.getInstance()
                        .notifyImportExport(
                            i18n.getString("notification.email.error.title"),
                            "failed",
                            i18n.getString("notification.email.client.failed", e.getMessage())
                        );
                });
            }
        }).start();
    }
    
    /**
     * Open email client with registration confirmation for a thesis
     */
    public void openRegistrationConfirmationEmail(Thesis thesis) {
        new Thread(() -> {
            try {
                String studentEmail = thesis.getUniEmail();
                String studentName = thesis.getName() + " " + thesis.getSurname();
                String thesisTitle = thesis.getTitle();
                String supervisor = thesis.getExaminer(); // Using examiner as supervisor
                String startDate = thesis.getStartDate().format(DATE_FORMATTER);
                String endDate = thesis.getEndDate().format(DATE_FORMATTER);
                
                // Get template
                String template = configService.getValue("email_and_templates", "registration_confirmation_template",
                    "Dear {student_name},\\n\\nYour thesis registration has been confirmed.\\n\\nThesis Title: {thesis_title}\\nSupervisor: {supervisor_name}\\nStart Date: {start_date}\\nEnd Date: {end_date}\\n\\nBest regards");
                
                // Replace placeholders
                String body = template
                    .replace("{student_name}", studentName)
                    .replace("{thesis_title}", thesisTitle)
                    .replace("{supervisor_name}", supervisor != null ? supervisor : "N/A")
                    .replace("{start_date}", startDate)
                    .replace("{end_date}", endDate)
                    .replace("\\n", "\n");
                
                String subject = "Thesis Registration Confirmed: " + thesisTitle;
                
                openMailtoLink(studentEmail, subject, body);
                
                LogManager.logSystemInfo("Opened registration confirmation email for: " + studentName);
                
                // Show success notification
                javafx.application.Platform.runLater(() -> {
                    app.services.DesktopNotificationService.getInstance()
                        .notifyImportExport(
                            i18n.getString("notification.email.opened.title"),
                            "success",
                            i18n.getString("notification.email.registration.opened", studentName)
                        );
                });
            } catch (Exception e) {
                LogManager.logSystemError("Failed to open registration confirmation email", e);
                
                // Show error notification
                javafx.application.Platform.runLater(() -> {
                    app.services.DesktopNotificationService.getInstance()
                        .notifyImportExport(
                            i18n.getString("notification.email.error.title"),
                            "failed",
                            i18n.getString("notification.email.client.failed", e.getMessage())
                        );
                });
            }
        }).start();
    }
    
    /**
     * Open email client with submission confirmation for a thesis
     */
    public void openSubmissionConfirmationEmail(Thesis thesis) {
        new Thread(() -> {
            try {
                String studentEmail = thesis.getUniEmail();
                String studentName = thesis.getName() + " " + thesis.getSurname();
                String thesisTitle = thesis.getTitle();
                String submissionDate = thesis.getSubmittedDate() != null ? 
                    thesis.getSubmittedDate().format(DATE_FORMATTER) : "N/A";
                
                // Get template
                String template = configService.getValue("email_and_templates", "submission_received_template",
                    "Dear {student_name},\\n\\nWe confirm receipt of your thesis submission.\\n\\nThesis Title: {thesis_title}\\nSubmission Date: {submission_date}\\n\\nBest regards");
                
                // Replace placeholders
                String body = template
                    .replace("{student_name}", studentName)
                    .replace("{thesis_title}", thesisTitle)
                    .replace("{submission_date}", submissionDate)
                    .replace("\\n", "\n");
                
                String subject = "Thesis Submission Received: " + thesisTitle;
                
                openMailtoLink(studentEmail, subject, body);
                
                LogManager.logSystemInfo("Opened submission confirmation email for: " + studentName);
                
                // Show success notification
                javafx.application.Platform.runLater(() -> {
                    app.services.DesktopNotificationService.getInstance()
                        .notifyImportExport(
                            i18n.getString("notification.email.opened.title"),
                            "success",
                            i18n.getString("notification.email.submission.opened", studentName)
                        );
                });
            } catch (Exception e) {
                LogManager.logSystemError("Failed to open submission confirmation email", e);
                
                // Show error notification
                javafx.application.Platform.runLater(() -> {
                    app.services.DesktopNotificationService.getInstance()
                        .notifyImportExport(
                            i18n.getString("notification.email.error.title"),
                            "failed",
                            i18n.getString("notification.email.client.failed", e.getMessage())
                        );
                });
            }
        }).start();
    }
    
    /**
     * Open email client for bulk deadline reminders
     */
    public void openBulkDeadlineReminders(java.util.List<Thesis> theses) {
        if (theses.isEmpty()) {
            LogManager.logSystemInfo("No theses to send deadline reminders for");
            return;
        }
        
        try {
            // Collect all emails (BCC approach)
            String emails = theses.stream()
                .map(Thesis::getUniEmail)
                .distinct()
                .collect(java.util.stream.Collectors.joining(";"));
            
            String subject = "Thesis Deadline Reminder";
            String body = "Dear Students,\n\n" +
                         "This is a reminder about your upcoming thesis deadlines.\n\n" +
                         "Please check the system for specific details.\n\n" +
                         "Best regards";
            
            openMailtoLink(emails, subject, body);
            
            LogManager.logSystemInfo("Opened bulk deadline reminder for " + theses.size() + " theses");
        } catch (Exception e) {
            LogManager.logSystemError("Failed to open bulk deadline reminders", e);
        }
    }
    
    /**
     * Builds a percent-encoded mailto URI (package-visible for tests).
     */
    static String buildMailtoUri(String to, String subject, String body) {
        String encodedTo = URLEncoder.encode(to, StandardCharsets.UTF_8).replace("+", "%20");
        String encodedSubject = URLEncoder.encode(subject, StandardCharsets.UTF_8).replace("+", "%20");
        String encodedBody = URLEncoder.encode(body, StandardCharsets.UTF_8).replace("+", "%20");
        return String.format("mailto:%s?subject=%s&body=%s", encodedTo, encodedSubject, encodedBody);
    }

    /**
     * Core method to open mailto link
     */
    private void openMailtoLink(String to, String subject, String body) throws Exception {
        String mailtoLink = buildMailtoUri(to, subject, body);
        
        String os = System.getProperty("os.name").toLowerCase();
        
        // Try platform-specific commands first (more reliable)
        try {
            ProcessBuilder pb = null;
            
            if (os.contains("win")) {
                // Windows: use rundll32
                pb = new ProcessBuilder("rundll32", "url.dll,FileProtocolHandler", mailtoLink);
            } else if (os.contains("mac") || os.contains("darwin")) {
                // macOS: use open command
                pb = new ProcessBuilder("open", mailtoLink);
            } else if (os.contains("nix") || os.contains("nux") || os.contains("aix")) {
                // Linux/Unix: use xdg-open
                pb = new ProcessBuilder("xdg-open", mailtoLink);
            }
            
            if (pb != null) {
                pb.start();
                LogManager.logSystemInfo("Opened mailto link using platform command on " + os);
                return;
            }
        } catch (Exception e) {
            LogManager.logSystemWarning("Platform-specific command failed: " + e.getMessage());
        }
        
        // Fallback to Java Desktop API
        if (!Desktop.isDesktopSupported()) {
            throw new UnsupportedOperationException("Desktop is not supported on this system. Please configure a default email client.");
        }
        
        Desktop desktop = Desktop.getDesktop();
        if (!desktop.isSupported(Desktop.Action.MAIL)) {
            throw new UnsupportedOperationException("Mail action is not supported on this system. Please configure a default email client.");
        }
        
        URI mailtoUri = new URI(mailtoLink);
        desktop.mail(mailtoUri);
        LogManager.logSystemInfo("Opened mailto link using Java Desktop API");
    }
    
    /**
     * Check if mailto links are supported on this system
     */
    public boolean isMailtoSupported() {
        return Desktop.isDesktopSupported() && 
               Desktop.getDesktop().isSupported(Desktop.Action.MAIL);
    }
    
    /**
     * Get a simple mailto link string (for hyperlinks in UI)
     */
    public String getSimpleMailtoLink(String email) {
        return "mailto:" + email;
    }
}
