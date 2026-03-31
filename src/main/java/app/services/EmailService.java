package app.services;

import jakarta.mail.*;
import jakarta.mail.internet.*;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.interactive.form.PDAcroForm;
import org.apache.pdfbox.pdmodel.interactive.form.PDField;
import java.io.File;
import java.io.IOException;
import java.util.Properties;
import java.util.logging.Logger;
import app.config.LogManager;

/**
 * Email service for sending notifications via SMTP
 */
public class EmailService {
    
    private static final Logger LOGGER = LogManager.getEmailLogger();
    
    private final ConfigService configService;
    
    public EmailService() {
        this(new ConfigService());
    }

    EmailService(ConfigService configService) {
        this.configService = configService;
    }
    
    /**
     * Send a plain text email
     */
    public boolean sendEmail(String to, String subject, String body) {
        return sendEmail(to, subject, body, false);
    }
    
    /**
     * Send an email with HTML support option
     */
    public boolean sendEmail(String to, String subject, String body, boolean isHtml) {
        return sendEmail(to, subject, body, isHtml, null);
    }
    
    /**
     * Send an email with optional attachment
     */
    public boolean sendEmail(String to, String subject, String body, boolean isHtml, File attachment) {
        if (!isEmailEnabled()) {
            LogManager.logEmailWarning("Email notifications are disabled");
            return false;
        }
        return sendEmailInternal(to, subject, body, isHtml, attachment);
    }
    
    /**
     * Internal method to send email - bypasses enabled check
     * Used by Direct methods for manual sends
     */
    protected boolean sendEmailInternal(String to, String subject, String body, boolean isHtml, File attachment) {
        try {
            // Get SMTP configuration
            String smtpServer = configService.getValue("email_and_templates", "smtp_server", "smtp.gmail.com");
            String smtpPort = configService.getValue("email_and_templates", "smtp_port", "587");
            String fromEmail = configService.getValue("email_and_templates", "email_address", "");
            String password = configService.getValue("email_and_templates", "email_password", "");
            boolean useSSL = Boolean.parseBoolean(configService.getValue("email_and_templates", "use_ssl", "true"));
            
            // Validate configuration
            if (fromEmail.isEmpty() || password.isEmpty()) {
                LogManager.logEmailWarning("Email address or password not configured");
                return false;
            }
            
            // Setup mail properties
            Properties props = new Properties();
            props.put("mail.smtp.host", smtpServer);
            props.put("mail.smtp.port", smtpPort);
            props.put("mail.smtp.auth", "true");
            
            if (useSSL) {
                props.put("mail.smtp.starttls.enable", "true");
                props.put("mail.smtp.ssl.protocols", "TLSv1.2");
            }
            
            // Create session with authentication
            Session session = createMailSession(props, new Authenticator() {
                @Override
                protected PasswordAuthentication getPasswordAuthentication() {
                    return new PasswordAuthentication(fromEmail, password);
                }
            });
            
            // Create message
            Message message = new MimeMessage(session);
            message.setFrom(new InternetAddress(fromEmail));
            message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(to));
            message.setSubject(subject);
            
            if (attachment != null && attachment.exists()) {
                // Create multipart message with attachment
                Multipart multipart = new MimeMultipart();
                
                // Add text/html part
                MimeBodyPart textPart = new MimeBodyPart();
                if (isHtml) {
                    textPart.setContent(body, "text/html; charset=utf-8");
                } else {
                    textPart.setText(body);
                }
                multipart.addBodyPart(textPart);
                
                // Add attachment
                MimeBodyPart attachmentPart = new MimeBodyPart();
                attachmentPart.attachFile(attachment);
                multipart.addBodyPart(attachmentPart);
                
                message.setContent(multipart);
            } else {
                // No attachment - simple message
                if (isHtml) {
                    message.setContent(body, "text/html; charset=utf-8");
                } else {
                    message.setText(body);
                }
            }
            
            // Send message
            sendMailMessage(message);
            
            LogManager.logEmailInfo("Email sent successfully to: " + to);
            return true;
            
        } catch (Exception e) {
            LogManager.logEmailError("Failed to send email to " + to, e);
            return false;
        }
    }

    protected Session createMailSession(Properties props, Authenticator authenticator) {
        return Session.getInstance(props, authenticator);
    }

    protected void sendMailMessage(Message message) throws MessagingException {
        Transport.send(message);
    }
    
    /**
     * Send test email to verify configuration
     */
    public EmailTestResult sendTestEmail() {
        String toEmail = configService.getValue("email_and_templates", "email_address", "");
        
        if (toEmail.isEmpty()) {
            return new EmailTestResult(false, "Email address not configured");
        }
        
        String subject = "TMT - Test Email";
        String body = "This is a test email from Thesis Management Tool.\n\n" +
                     "If you receive this message, your SMTP configuration is working correctly!\n\n" +
                     "Date: " + java.time.LocalDateTime.now() + "\n" +
                     "Server: " + configService.getValue("email_and_templates", "smtp_server", "N/A");
        
        boolean success = sendEmail(toEmail, subject, body);
        
        if (success) {
            return new EmailTestResult(true, "Test email sent successfully to " + toEmail);
        } else {
            return new EmailTestResult(false, "Failed to send test email. Check your SMTP settings and credentials.");
        }
    }
    
    /**
     * Send test email with thesis template attachment
     */
    public EmailTestResult sendTestEmailWithTemplate() {
        String toEmail = configService.getValue("email_and_templates", "email_address", "");
        
        if (toEmail.isEmpty()) {
            return new EmailTestResult(false, "Email address not configured");
        }
        
        // Get thesis template path
        String templatePath = configService.getValue("email_and_templates", "thesis_template", "");
        
        if (templatePath.isEmpty()) {
            return new EmailTestResult(false, "Thesis registration confirmation template not configured. Please set the template path in Settings.");
        }
        
        File templateFile = new File(templatePath);
        
        if (!templateFile.exists()) {
            return new EmailTestResult(false, "Thesis template file not found at: " + templatePath);
        }
        
        String subject = "TMT - Test Email with Thesis Template";
        
        // Email body with test variable values
        String body = "This is a test email from Thesis Management Tool with a filled thesis template attachment.\n\n" +
                     "If you receive this message with the filled template, your SMTP configuration is working correctly!\n\n" +
                     "Test Data Variables:\n" +
                     "  {student_id} → 3455657\n" +
                     "  {student_name} → Test Student\n" +
                     "  {thesis_title} → Sample Thesis Title\n" +
                     "  {supervisor_name} → Dr. Test Supervisor\n" +
                     "  {examiner} → Dr. Test Examiner\n" +
                     "  {reviewer} → Dr. Test Reviewer\n" +
                     "  {start_date} → 01.01.2025\n" +
                     "  {end_date} → 31.12.2025\n" +
                     "  {submission_date} → 07.12.2025\n\n" +
                     "Attached: Filled_" + templateFile.getName() + "\n" +
                     "Date: " + java.time.LocalDateTime.now() + "\n" +
                     "Server: " + configService.getValue("email_and_templates", "smtp_server", "N/A");
        
        // Fill template
        File fileToSend = templateFile;
        String fileName = templateFile.getName().toLowerCase();
        
        try {
            if (fileName.endsWith(".pdf")) {
                fileToSend = fillPdfTemplate(templateFile);
                LogManager.logEmailInfo("PDF template filled successfully: " + fileToSend.getAbsolutePath());
            } else {
                LogManager.logEmailWarning("Unsupported template format: " + fileName + ", sending original file");
            }
        } catch (Exception e) {
            LogManager.logEmailWarning("Could not fill template, sending original: " + e.getMessage());
            fileToSend = templateFile;
        }
        
        boolean success = sendEmail(toEmail, subject, body, false, fileToSend);
        
        // Clean up temporary filled PDF
        if (fileToSend != templateFile && fileToSend.exists()) {
            fileToSend.delete();
        }
        
        if (success) {
            return new EmailTestResult(true, "Test email with filled template sent successfully to " + toEmail);
        } else {
            return new EmailTestResult(false, "Failed to send test email with template. Check your SMTP settings and credentials.");
        }
    }
    
    /**
     * List all field names in a PDF for debugging
     */
    private void listPdfFields(File pdfFile) {
        try (PDDocument document = Loader.loadPDF(pdfFile)) {
            PDAcroForm acroForm = document.getDocumentCatalog().getAcroForm();
            
            if (acroForm != null) {
                LogManager.logEmailInfo("=== PDF Form Fields Found ===");
                for (PDField field : acroForm.getFields()) {
                    String fieldName = field.getFullyQualifiedName();
                    String fieldValue = field.getValueAsString();
                    String fieldType = field.getFieldType();
                    LogManager.logEmailInfo("  Field Name: '" + fieldName + "' | Type: " + fieldType + " | Current Value: '" + fieldValue + "'");
                }
                LogManager.logEmailInfo("=== Total Fields: " + acroForm.getFields().size() + " ===");
            } else {
                LogManager.logEmailWarning("PDF does not contain any form fields (AcroForm is null) - this PDF likely has text placeholders instead");
            }
        } catch (Exception e) {
            LogManager.logEmailError("Error listing PDF fields: " + e.getMessage());
        }
    }
    
    /**
     * Fill PDF template with test data
     */
    private File fillPdfTemplate(File templateFile) throws IOException {
        // First, list all available fields for debugging
        LogManager.logEmailInfo("Analyzing PDF template structure...");
        listPdfFields(templateFile);
        
        // Create temporary file for filled PDF
        File filledPdf = File.createTempFile("filled_thesis_", ".pdf");
        
        try (PDDocument document = Loader.loadPDF(templateFile)) {
            PDAcroForm acroForm = document.getDocumentCatalog().getAcroForm();
            
            boolean hasFormFields = false;
            
            // Try to fill form fields first
            if (acroForm != null) {
                // Auto-fill fields that contain placeholders
                for (PDField field : acroForm.getFields()) {
                    String fieldName = field.getFullyQualifiedName();
                    String currentValue = field.getValueAsString();
                    
                    if (currentValue != null && !currentValue.isEmpty()) {
                        // Replace placeholders in the current value
                        String newValue = replacePlaceholders(currentValue);
                        if (!newValue.equals(currentValue)) {
                            fillField(acroForm, fieldName, newValue);
                            LogManager.logEmailInfo("Auto-filled field '" + fieldName + "': " + currentValue + " → " + newValue);
                        }
                    }
                }
                
                // Flatten the form (make fields non-editable)
                acroForm.flatten();
                hasFormFields = true;
                LogManager.logEmailInfo("Filled PDF form fields successfully");
            }
            
            if (!hasFormFields) {
                LogManager.logEmailWarning("No form fields found in PDF");
            }
            
            document.save(filledPdf);
        }
        
        return filledPdf;
    }
    
    /**
     * Replace placeholders in text with actual values (for testing)
     */
    private String replacePlaceholders(String text) {
        if (text == null) return text;
        
        return text
            .replace("{student_id}", "3455657")
            .replace("{student_name}", "Test Student")
            .replace("{thesis_title}", "Sample Thesis Title")
            .replace("{supervisor_name}", "Dr. Test Supervisor")
            .replace("{examiner}", "Dr. Test Examiner")
            .replace("{reviewer}", "Dr. Test Reviewer")
            .replace("{start_date}", "01.01.2025")
            .replace("{end_date}", "31.12.2025")
            .replace("{submission_date}", "07.12.2025");
    }
    
    /**
     * Replace placeholders with actual thesis data
     */
    private String replacePlaceholdersWithThesisData(String text, app.entities.Thesis thesis) {
        if (text == null) return text;
        
        app.entities.Student student = thesis.getStudent();
        java.time.format.DateTimeFormatter formatter = java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy");
        
        String studentName = student.getName() + " " + student.getSurname();
        String startDate = thesis.getStartDate() != null ? thesis.getStartDate().format(formatter) : "N/A";
        String endDate = thesis.getEndDate() != null ? thesis.getEndDate().format(formatter) : "N/A";
        String submissionDate = thesis.getSubmittedDate() != null ? thesis.getSubmittedDate().format(formatter) : "N/A";
        
        return text
            .replace("{student_id}", student.getStudentId() != null ? student.getStudentId() : "")
            .replace("{student_name}", studentName)
            .replace("{thesis_title}", thesis.getTitle() != null ? thesis.getTitle() : "")
            .replace("{supervisor_name}", thesis.getExaminer() != null ? thesis.getExaminer() : "")
            .replace("{examiner}", thesis.getExaminer() != null ? thesis.getExaminer() : "")
            .replace("{reviewer}", thesis.getReviewer() != null ? thesis.getReviewer() : "")
            .replace("{start_date}", startDate)
            .replace("{end_date}", endDate)
            .replace("{submission_date}", submissionDate)
            .replace("{degree}", student.getDegree() != null ? student.getDegree() : "")
            .replace("{field_of_study}", student.getFieldOfStudy() != null ? student.getFieldOfStudy() : "")
            .replace("{uni_email}", student.getUniEmail() != null ? student.getUniEmail() : "")
            .replace("{private_email}", student.getPrivateEmail() != null ? student.getPrivateEmail() : "")
            .replace("{phone}", student.getPhone() != null ? student.getPhone() : "")
            .replace("{postal_address}", student.getPostalAddress() != null ? student.getPostalAddress() : "")
            .replace("{birth_place}", student.getBirthPlace() != null ? student.getBirthPlace() : "")
            .replace("{dob}", student.getDob() != null ? student.getDob().format(formatter) : "");
    }
    
    /**
     * Fill PDF template with actual thesis data
     */
    private File fillPdfTemplateWithThesisData(File templateFile, app.entities.Thesis thesis) throws IOException {
        // Create temporary file for filled PDF
        File filledPdf = File.createTempFile("thesis_", ".pdf");
        
        try (PDDocument document = Loader.loadPDF(templateFile)) {
            PDAcroForm acroForm = document.getDocumentCatalog().getAcroForm();
            
            if (acroForm != null) {
                // Fill form fields with thesis data
                for (PDField field : acroForm.getFields()) {
                    String fieldName = field.getFullyQualifiedName();
                    String currentValue = field.getValueAsString();
                    
                    if (currentValue != null && !currentValue.isEmpty()) {
                        // Replace placeholders in the current value
                        String newValue = replacePlaceholdersWithThesisData(currentValue, thesis);
                        if (!newValue.equals(currentValue)) {
                            fillField(acroForm, fieldName, newValue);
                            LogManager.logEmailInfo("Filled field '" + fieldName + "': " + currentValue + " → " + newValue);
                        }
                    }
                }
                
                // Flatten the form (make fields non-editable)
                acroForm.flatten();
                LogManager.logEmailInfo("PDF form fields filled and flattened successfully");
            } else {
                LogManager.logEmailWarning("No form fields found in PDF template");
            }
            
            document.save(filledPdf);
        }
        
        return filledPdf;
    }
    
    /**
     * Fill a single PDF field
     */
    private void fillField(PDAcroForm acroForm, String fieldName, String value) {
        try {
            PDField field = acroForm.getField(fieldName);
            if (field != null) {
                field.setValue(value);
                LogManager.logEmailInfo("Filled field: " + fieldName + " = " + value);
            } else {
                LogManager.logEmailWarning("Field not found in PDF: " + fieldName);
            }
        } catch (IOException e) {
            LogManager.logEmailWarning("Could not fill field " + fieldName + ": " + e.getMessage());
        }
    }
    
    /**
     * Check if email notifications are enabled
     */
    public boolean isEmailEnabled() {
        return Boolean.parseBoolean(configService.getValue("email_and_templates", "email_notifications", "false"));
    }
    
    /**
     * Send backup notification
     */
    public void sendBackupNotification(String backupPath, boolean success) {
        if (!isEmailEnabled()) return;
        
        boolean notifyBackup = Boolean.parseBoolean(configService.getValue("general", "notify_backup", "true"));
        if (!notifyBackup) return;
        
        String toEmail = configService.getValue("email_and_templates", "email_address", "");
        String subject = success ? "TMT - Backup Completed Successfully" : "TMT - Backup Failed";
        
        String body;
        if (success) {
            body = "Automated backup completed successfully.\n\n" +
                   "Backup Location: " + backupPath + "\n" +
                   "Date/Time: " + java.time.LocalDateTime.now() + "\n\n" +
                   "Your thesis data has been safely backed up.";
        } else {
            body = "Automated backup failed.\n\n" +
                   "Date/Time: " + java.time.LocalDateTime.now() + "\n\n" +
                   "Please check the backup settings and try again.";
        }
        
        sendEmail(toEmail, subject, body);
    }
    
    /**
     * Send thesis deadline reminder
     */
    public void sendDeadlineReminder(String studentEmail, String studentName, 
                                     String thesisTitle, String deadline) {
        if (!isEmailEnabled()) return;
        
        // Check if thesis deadline notifications are enabled
        boolean notifyDeadline = Boolean.parseBoolean(configService.getValue("email_and_templates", "notify_thesis_deadline", "true"));
        if (!notifyDeadline) {
            LogManager.logEmailInfo("Thesis deadline notifications disabled - skipping reminder");
            return;
        }
        
        String template = configService.getValue("email_and_templates", "thesis_reminder_template", 
            "Dear {student_name},\n\n" +
            "This is a reminder that your thesis \"{thesis_title}\" is due on {deadline}.\n\n" +
            "Please ensure timely submission.");
        
        // Replace template variables
        String body = template
            .replace("{student_name}", studentName)
            .replace("{thesis_title}", thesisTitle)
            .replace("{deadline}", deadline);
        
        String subject = "Thesis Deadline Reminder - " + thesisTitle;
        
        sendEmail(studentEmail, subject, body);
    }
    
    /**
     * Send thesis registration confirmation email with filled PDF document
     */
    public boolean sendThesisRegistrationConfirmation(app.entities.Thesis thesis) {
        if (!isEmailEnabled()) return false;
        
        boolean notifyRegistration = Boolean.parseBoolean(configService.getValue("email_and_templates", "notify_thesis_registration", "true"));
        if (!notifyRegistration) return false;
        
        app.entities.Student student = thesis.getStudent();
        String studentEmail = student.getUniEmail();
        
        // Get email template
        String template = configService.getValue("email_and_templates", "registration_confirmation_template",
            "Dear {student_name},\n\n" +
            "Your thesis registration has been confirmed.\n\n" +
            "Thesis Title: {thesis_title}\n" +
            "Supervisor: {supervisor_name}\n" +
            "Start Date: {start_date}\n" +
            "End Date: {end_date}\n\n" +
            "Best regards");
        
        // Replace template placeholders
        String body = replacePlaceholdersWithThesisData(template, thesis);
        String subject = "Thesis Registration Confirmation - " + thesis.getTitle();
        
        // Get and fill document template
        String templatePath = configService.getValue("email_and_templates", "thesis_template", "");
        File attachment = null;
        File tempFile = null;
        
        if (!templatePath.isEmpty()) {
            File templateFile = new File(templatePath);
            if (templateFile.exists()) {
                try {
                    tempFile = fillPdfTemplateWithThesisData(templateFile, thesis);
                    attachment = tempFile;
                    LogManager.logEmailInfo("Direct: Registration document prepared: " + tempFile.getAbsolutePath());
                } catch (Exception e) {
                    LogManager.logEmailError("Could not fill registration document template", e);
                }
            } else {
                LogManager.logEmailWarning("Registration document template not found at: " + templatePath);
            }
        }
        
        // Send email with attachment
        boolean success = sendEmail(studentEmail, subject, body, false, attachment);
        
        // Clean up temporary file
        if (tempFile != null && tempFile.exists()) {
            tempFile.delete();
        }
        
        if (success) {
            thesis.setRegistrationEmailSent(true);
            new ThesisService().save(thesis);
            LogManager.logEmailInfo("Registration confirmation email sent to: " + studentEmail);
        } else {
            LogManager.logEmailWarning("Failed to send registration confirmation email to: " + studentEmail);
        }
        
        return success;
    }
    
    /**
     * Send thesis submission received confirmation email with filled PDF document
     */
    public boolean sendThesisSubmissionConfirmation(app.entities.Thesis thesis) {
        if (!isEmailEnabled()) return false;
        
        boolean notifySubmission = Boolean.parseBoolean(configService.getValue("email_and_templates", "notify_thesis_submission_received", "true"));
        if (!notifySubmission) return false;
        
        app.entities.Student student = thesis.getStudent();
        String studentEmail = student.getUniEmail();
        
        // Get email template
        String template = configService.getValue("email_and_templates", "submission_received_template",
            "Dear {student_name},\n\n" +
            "We have received your thesis submission.\n\n" +
            "Thesis Title: {thesis_title}\n" +
            "Submission Date: {submission_date}\n\n" +
            "Your submission will be reviewed soon.\n\n" +
            "Best regards");
        
        // Replace template placeholders
        String body = replacePlaceholdersWithThesisData(template, thesis);
        String subject = "Thesis Submission Received - " + thesis.getTitle();
        
        // Get and fill document template
        String templatePath = configService.getValue("emailAndTemplates", "certificateTemplateField", "");
        File attachment = null;
        File tempFile = null;
        
        if (!templatePath.isEmpty()) {
            File templateFile = new File(templatePath);
            if (templateFile.exists()) {
                try {
                    tempFile = fillPdfTemplateWithThesisData(templateFile, thesis);
                    attachment = tempFile;
                    LogManager.logEmailInfo("Submission document prepared: " + tempFile.getAbsolutePath());
                } catch (Exception e) {
                    LogManager.logEmailError("Could not fill submission document template", e);
                }
            } else {
                LogManager.logEmailWarning("Submission document template not found at: " + templatePath);
            }
        }
        
        // Send email with attachment
        boolean success = sendEmail(studentEmail, subject, body, false, attachment);
        
        // Clean up temporary file
        if (tempFile != null && tempFile.exists()) {
            tempFile.delete();
        }
        
        if (success) {
            thesis.setSubmissionEmailSent(true);
            new ThesisService().save(thesis);
            LogManager.logEmailInfo("Submission confirmation email sent to: " + studentEmail);
        } else {
            LogManager.logEmailWarning("Failed to send submission confirmation email to: " + studentEmail);
        }
        
        return success;
    }
    
    /**
     * Send deadline reminder directly (bypasses notification settings check)
     * Used for manual email sending from UI
     */
    public void sendDeadlineReminderDirect(String studentEmail, String studentName, 
                                           String thesisTitle, String deadline) {
        String template = configService.getValue("email_and_templates", "thesis_reminder_template", 
            "Dear {student_name},\n\n" +
            "This is a reminder that your thesis \"{thesis_title}\" is due on {deadline}.\n\n" +
            "Please ensure timely submission.");
        
        // Replace template variables
        String body = template
            .replace("{student_name}", studentName)
            .replace("{thesis_title}", thesisTitle)
            .replace("{deadline}", deadline);
        
        String subject = "Thesis Deadline Reminder - " + thesisTitle;
        
        sendEmailInternal(studentEmail, subject, body, false, null);
        LogManager.logEmailInfo("Deadline reminder sent directly (manual) to: " + studentEmail);
    }
    
    /**
     * Send thesis registration confirmation directly (bypasses notification settings check)
     * Used for manual email sending from UI
     */
    public boolean sendThesisRegistrationConfirmationDirect(app.entities.Thesis thesis) {
        app.entities.Student student = thesis.getStudent();
        String studentEmail = student.getUniEmail();
        
        // Get email template
        String template = configService.getValue("emailAndTemplates", "registrationConfirmationTemplateArea",
            "Dear {student_name},\n\n" +
            "Your thesis registration has been confirmed.\n\n" +
            "Thesis Title: {thesis_title}\n" +
            "Supervisor: {supervisor_name}\n" +
            "Start Date: {start_date}\n" +
            "End Date: {end_date}\n\n" +
            "Best regards");
        
        // Replace template placeholders
        String body = replacePlaceholdersWithThesisData(template, thesis);
        String subject = "Thesis Registration Confirmation - " + thesis.getTitle();
        
        // Get and fill document template
        String templatePath = configService.getValue("email_and_templates", "thesis_template", "");
        File attachment = null;
        File tempFile = null;
        
        if (!templatePath.isEmpty()) {
            File templateFile = new File(templatePath);
            if (templateFile.exists()) {
                try {
                    tempFile = fillPdfTemplateWithThesisData(templateFile, thesis);
                    attachment = tempFile;
                    LogManager.logEmailInfo("Registration document prepared: " + tempFile.getAbsolutePath());
                } catch (Exception e) {
                    LogManager.logEmailError("Could not fill registration document template", e);
                }
            } else {
                LogManager.logEmailWarning("Registration document template not found at: " + templatePath);
            }
        }
        
        // Send email with attachment (bypass enabled check)
        boolean success = sendEmailInternal(studentEmail, subject, body, false, attachment);
        
        // Clean up temporary file
        if (tempFile != null && tempFile.exists()) {
            tempFile.delete();
        }
        
        if (success) {
            thesis.setRegistrationEmailSent(true);
            new ThesisService().save(thesis);
            LogManager.logEmailInfo("Registration confirmation sent directly (manual) to: " + studentEmail);
        } else {
            LogManager.logEmailWarning("Failed to send registration confirmation directly to: " + studentEmail);
        }
        
        return success;
    }
    
    /**
     * Send thesis submission confirmation directly (bypasses notification settings check)
     * Used for manual email sending from UI
     */
    public boolean sendThesisSubmissionConfirmationDirect(app.entities.Thesis thesis) {
        app.entities.Student student = thesis.getStudent();
        String studentEmail = student.getUniEmail();
        
        // Get email template
        String template = configService.getValue("email_and_templates", "submission_received_template",
            "Dear {student_name},\n\n" +
            "We have received your thesis submission.\n\n" +
            "Thesis Title: {thesis_title}\n" +
            "Submission Date: {submission_date}\n\n" +
            "Your submission will be reviewed soon.\n\n" +
            "Best regards");
        
        // Replace template placeholders
        String body = replacePlaceholdersWithThesisData(template, thesis);
        String subject = "Thesis Submission Received - " + thesis.getTitle();
        
        // Get and fill document template
        String templatePath = configService.getValue("email_and_templates", "certificate_template", "");
        File attachment = null;
        File tempFile = null;
        
        if (!templatePath.isEmpty()) {
            File templateFile = new File(templatePath);
            if (templateFile.exists()) {
                try {
                    tempFile = fillPdfTemplateWithThesisData(templateFile, thesis);
                    attachment = tempFile;
                    LogManager.logEmailInfo("Submission document prepared: " + tempFile.getAbsolutePath());
                } catch (Exception e) {
                    LogManager.logEmailError("Could not fill submission document template", e);
                }
            } else {
                LogManager.logEmailWarning("Submission document template not found at: " + templatePath);
            }
        }
        
        // Send email with attachment (bypass enabled check)
        boolean success = sendEmailInternal(studentEmail, subject, body, false, attachment);
        
        // Clean up temporary file
        if (tempFile != null && tempFile.exists()) {
            tempFile.delete();
        }
        
        if (success) {
            thesis.setSubmissionEmailSent(true);
            new ThesisService().save(thesis);
            LogManager.logEmailInfo("Submission confirmation sent directly (manual) to: " + studentEmail);
        } else {
            LogManager.logEmailWarning("Failed to send submission confirmation directly to: " + studentEmail);
        }
        
        return success;
    }
    
    /**
     * Result of email test operation
     */
    public static class EmailTestResult {
        private final boolean success;
        private final String message;
        
        public EmailTestResult(boolean success, String message) {
            this.success = success;
            this.message = message;
        }
        
        public boolean isSuccess() {
            return success;
        }
        
        public String getMessage() {
            return message;
        }
    }
}
