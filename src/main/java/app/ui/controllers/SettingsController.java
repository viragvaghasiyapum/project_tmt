package app.ui.controllers;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.DirectoryChooser;
import javafx.stage.FileChooser;
import app.services.ConfigService;
import app.services.BackupSchedulerService;
import app.services.EmailService;
import app.services.UserService;
import app.services.DataInitializationService;
import app.entities.AppUser;
import app.config.DatabaseIndexManager;
import app.utils.ValidationUtils;
import app.ui.FontSizeManager;
import java.io.File;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

public class SettingsController {
    
    private static SettingsController instance;
    
    private ConfigService configService;
    private UserService userService;
    private AppUser currentUser;
    
    // General Settings
    @FXML private ComboBox<String> language;
    @FXML private ComboBox<String> ui_font_size;
    @FXML private CheckBox notify_email_activity;
    @FXML private CheckBox notify_backup;
    @FXML private CheckBox notify_export_import;
    @FXML private Spinner<Integer> deadline_reminder_days;
    
    // Backup Settings
    @FXML private CheckBox auto_backup;
    @FXML private ComboBox<String> backup_frequency;
    @FXML private TextField backup_time;
    @FXML private TextField backup_location;
    @FXML private Spinner<Integer> backup_retention;
    
    // Scheduler Settings
    @FXML private TextField scheduler_start_time;
    @FXML private ComboBox<String> scheduler_frequency;
    @FXML private Spinner<Integer> scheduler_interval;
    
    // Templates
    @FXML private TextArea thesis_reminder_template;
    @FXML private TextField thesis_template;
    @FXML private TextField certificate_template;
    @FXML private TextArea registration_confirmation_template;
    @FXML private TextArea submission_received_template;
    
    // Notifications
    @FXML private CheckBox email_notifications;
    @FXML private TextField smtp_server;
    @FXML private TextField smtp_port;
    @FXML private TextField email_address;
    @FXML private PasswordField email_password;
    @FXML private CheckBox use_ssl;
    @FXML private CheckBox notify_thesis_deadline;
    @FXML private CheckBox notify_thesis_registration;
    @FXML private CheckBox notify_thesis_submission_received;
    
    // User Account
    @FXML private TextField username;
    @FXML private TextField email;
    @FXML private PasswordField account_update_password;
    @FXML private PasswordField current_password;
    @FXML private PasswordField new_password;
    @FXML private PasswordField confirm_new_password;
    
    // Buttons
    @FXML private Button save;
    @FXML private Button reset;
    @FXML private TabPane settings_tabs;
    
    @FXML
    public void initialize() {
        instance = this;
        configService = new ConfigService();
        userService = new UserService();
        setupSpinners();
        loadSettings();
        loadCurrentUserData();
        setupListeners();
        
        // Start schedulers
        BackupSchedulerService.getInstance().startScheduler();
        app.services.EmailSchedulerService.getInstance().startScheduler();
    }
    
    public static SettingsController getInstance() {
        return instance;
    }
    
    private void setupSpinners() {
        // Setup spinner value factories
        backup_retention.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 365, 30, 1));
        deadline_reminder_days.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 30, 7, 1));
        scheduler_interval.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 12, 6, 1));
        
        // Populate ComboBoxes
        language.getItems().addAll("English", "German", "French", "Spanish");
        ui_font_size.getItems().addAll("Off (Use CSS)", "Small (11px)", "Medium (13px)", "Large (15px)", "Extra Large (17px)");
        backup_frequency.getItems().addAll("Daily", "Weekly", "Monthly");
        scheduler_frequency.getItems().addAll("Once", "Twice", "Thrice");
    }
    
    private void loadSettings() {
        // General Settings - using FXML IDs as config_key
        language.setValue(configService.getValue("general", "language", "English"));
        ui_font_size.setValue(configService.getValue("general", "ui_font_size", "Off (Use CSS)"));
        notify_email_activity.setSelected(Boolean.parseBoolean(configService.getValue("general", "notify_email_activity", "true")));
        notify_backup.setSelected(Boolean.parseBoolean(configService.getValue("general", "notify_backup", "true")));
        notify_export_import.setSelected(Boolean.parseBoolean(configService.getValue("general", "notify_export_import", "true")));
        deadline_reminder_days.getValueFactory().setValue(Integer.parseInt(configService.getValue("general", "deadline_reminder_days", "7")));
        
        // Backup Settings
        auto_backup.setSelected(Boolean.parseBoolean(configService.getValue("backup", "auto_backup", "false")));
        backup_frequency.setValue(configService.getValue("backup", "backup_frequency", "Daily"));
        backup_time.setText(configService.getValue("backup", "backup_time", "02:00"));
        backup_location.setText(configService.getValue("backup", "backup_location", "./backups"));
        backup_retention.getValueFactory().setValue(Integer.parseInt(configService.getValue("backup", "backup_retention", "30")));
        
        // Scheduler Settings
        scheduler_start_time.setText(configService.getValue("scheduler", "scheduler_start_time", "09:00"));
        scheduler_frequency.setValue(configService.getValue("scheduler", "scheduler_frequency", "Once"));
        scheduler_interval.getValueFactory().setValue(Integer.parseInt(configService.getValue("scheduler", "scheduler_interval", "6")));
        
        // Email & Templates - Templates
        thesis_reminder_template.setText(configService.getValue("email_and_templates", "thesis_reminder_template", 
            "Dear {student_name},\\n\\nThis is a reminder that your thesis \"{thesis_title}\" is due on {deadline}.\\n\\nPlease ensure timely submission."));
        registration_confirmation_template.setText(configService.getValue("email_and_templates", "registration_confirmation_template",
            "Dear {student_name},\\n\\nYour thesis registration has been confirmed.\\n\\nThesis Title: {thesis_title}\\nSupervisor: {supervisor_name}\\nStart Date: {start_date}\\nEnd Date: {end_date}\\n\\nBest regards"));
        submission_received_template.setText(configService.getValue("email_and_templates", "submission_received_template",
            "Dear {student_name},\\n\\nWe have received your thesis submission.\\n\\nThesis Title: {thesis_title}\\nSubmission Date: {submission_date}\\n\\nYour submission will be reviewed soon.\\n\\nBest regards"));
        
        // Document Templates
        thesis_template.setText(configService.getValue("email_and_templates", "thesis_template", ""));
        certificate_template.setText(configService.getValue("email_and_templates", "certificate_template", ""));
        
        // Email SMTP Configuration
        email_notifications.setSelected(Boolean.parseBoolean(configService.getValue("email_and_templates", "email_notifications", "false")));
        smtp_server.setText(configService.getValue("email_and_templates", "smtp_server", "smtp.gmail.com"));
        smtp_port.setText(configService.getValue("email_and_templates", "smtp_port", "587"));
        email_address.setText(configService.getValue("email_and_templates", "email_address", ""));
        email_password.setText(configService.getValue("email_and_templates", "email_password", ""));
        use_ssl.setSelected(Boolean.parseBoolean(configService.getValue("email_and_templates", "use_ssl", "true")));
        
        // Email Notification Preferences
        notify_thesis_deadline.setSelected(Boolean.parseBoolean(configService.getValue("email_and_templates", "notify_thesis_deadline", "true")));
        notify_thesis_registration.setSelected(Boolean.parseBoolean(configService.getValue("email_and_templates", "notify_thesis_registration", "true")));
        notify_thesis_submission_received.setSelected(Boolean.parseBoolean(configService.getValue("email_and_templates", "notify_thesis_submission_received", "true")));
    }
    
    /**
     * Public method to reload settings from cache
     * Called when settings page is selected to ensure fresh data
     */
    public void reloadSettings() {
        loadSettings();
        loadCurrentUserData();
    }
    
    private void loadCurrentUserData() {
        currentUser = app.config.SessionManager.getInstance().getCurrentUser();
        if (currentUser != null) {
            username.setText(currentUser.getUsername());
            email.setText(currentUser.getEmail() != null ? currentUser.getEmail() : "");
        }
    }
    
    private void setupListeners() {
        // Enable/disable related fields based on checkboxes
        backup_frequency.setDisable(!auto_backup.isSelected());
        backup_time.setDisable(!auto_backup.isSelected());
        backup_location.setDisable(!auto_backup.isSelected());
        backup_retention.setDisable(!auto_backup.isSelected());
        auto_backup.selectedProperty().addListener((obs, old, newVal) -> {
            backup_frequency.setDisable(!newVal);
            backup_time.setDisable(!newVal);
            backup_location.setDisable(!newVal);
            backup_retention.setDisable(!newVal);
        });
        
        // Email notification fields
        smtp_server.setDisable(!email_notifications.isSelected());
        smtp_port.setDisable(!email_notifications.isSelected());
        email_address.setDisable(!email_notifications.isSelected());
        email_password.setDisable(!email_notifications.isSelected());
        use_ssl.setDisable(!email_notifications.isSelected());
        email_notifications.selectedProperty().addListener((obs, old, newVal) -> {
            smtp_server.setDisable(!newVal);
            smtp_port.setDisable(!newVal);
            email_address.setDisable(!newVal);
            email_password.setDisable(!newVal);
            use_ssl.setDisable(!newVal);
        });
    }
    
    private boolean validateSettings() {
        StringBuilder errors = new StringBuilder();
        
        // Validate backup time format (HH:MM)
        String backupTime = ValidationUtils.sanitize(backup_time.getText());
        if (!backupTime.isEmpty() && !backupTime.matches("^([01]?[0-9]|2[0-3]):[0-5][0-9]$")) {
            errors.append("• Backup time must be in HH:MM format (e.g., 09:00)\n");
        }
        
        // Validate backup location
        String backupLocation = ValidationUtils.sanitize(backup_location.getText());
        if (!backupLocation.isEmpty()) {
            File backupDir = new File(backupLocation);
            if (!backupDir.exists() || !backupDir.isDirectory()) {
                errors.append("• Backup location must be a valid directory path\n");
            }
        }
        
        // Validate scheduler start time format (HH:MM)
        String schedulerTime = ValidationUtils.sanitize(scheduler_start_time.getText());
        if (!schedulerTime.isEmpty() && !schedulerTime.matches("^([01]?[0-9]|2[0-3]):[0-5][0-9]$")) {
            errors.append("• Scheduler start time must be in HH:MM format (e.g., 09:00)\n");
        }
        
        // Validate email configuration if email notifications are enabled
        if (email_notifications.isSelected()) {
            String smtpServer = ValidationUtils.sanitize(smtp_server.getText());
            if (smtpServer.isEmpty()) {
                errors.append("• SMTP server is required when email notifications are enabled\n");
            }
            
            String smtpPort = ValidationUtils.sanitize(smtp_port.getText());
            if (smtpPort.isEmpty()) {
                errors.append("• SMTP port is required when email notifications are enabled\n");
            } else if (!smtpPort.matches("^[0-9]{1,5}$")) {
                errors.append("• SMTP port must be a valid number (1-65535)\n");
            } else {
                try {
                    int port = Integer.parseInt(smtpPort);
                    if (port < 1 || port > 65535) {
                        errors.append("• SMTP port must be between 1 and 65535\n");
                    }
                } catch (NumberFormatException e) {
                    errors.append("• SMTP port must be a valid number\n");
                }
            }
            
            String emailAddr = ValidationUtils.sanitizeEmail(email_address.getText());
            if (emailAddr.isEmpty()) {
                errors.append("• Email address is required when email notifications are enabled\n");
            } else if (!ValidationUtils.isValidEmail(emailAddr)) {
                errors.append("• Email address must be a valid email format\n");
            }
            
            if (email_password.getText().isEmpty()) {
                errors.append("• Email password is required when email notifications are enabled\n");
            }
        }
        
        // Validate template paths if provided
        String thesisTemplate = ValidationUtils.sanitize(thesis_template.getText());
        if (!thesisTemplate.isEmpty()) {
            File file = new File(thesisTemplate);
            if (!file.exists() || !file.isFile()) {
                errors.append("• Thesis template file does not exist\n");
            }
        }
        
        String certTemplate = ValidationUtils.sanitize(certificate_template.getText());
        if (!certTemplate.isEmpty()) {
            File file = new File(certTemplate);
            if (!file.exists() || !file.isFile()) {
                errors.append("• Certificate template file does not exist\n");
            }
        }
        
        if (errors.length() > 0) {
            app.services.DesktopNotificationService.getInstance()
                .notifyImportExport("Validation Error", "failed", 
                    "Please correct the following errors:\n" + errors.toString());
            return false;
        }
        
        return true;
    }
    
    @FXML
    private void handleSave() {
        // Validate settings before saving
        if (!validateSettings()) {
            return;
        }
        
        try {
            // Save General Settings - using FXML IDs as config_key
            configService.saveSettingWithCategory("general", "language", language.getValue());
            configService.saveSettingWithCategory("general", "ui_font_size", ui_font_size.getValue());
            configService.saveSettingWithCategory("general", "notify_email_activity", String.valueOf(notify_email_activity.isSelected()));
            configService.saveSettingWithCategory("general", "notify_backup", String.valueOf(notify_backup.isSelected()));
            configService.saveSettingWithCategory("general", "notify_export_import", String.valueOf(notify_export_import.isSelected()));
            configService.saveSettingWithCategory("general", "deadline_reminder_days", String.valueOf(deadline_reminder_days.getValue()));
            
            // Save Backup Settings (sanitized)
            configService.saveSettingWithCategory("backup", "auto_backup", String.valueOf(auto_backup.isSelected()));
            configService.saveSettingWithCategory("backup", "backup_frequency", backup_frequency.getValue());
            configService.saveSettingWithCategory("backup", "backup_time", ValidationUtils.sanitize(backup_time.getText()));
            configService.saveSettingWithCategory("backup", "backup_location", ValidationUtils.sanitize(backup_location.getText()));
            configService.saveSettingWithCategory("backup", "backup_retention", String.valueOf(backup_retention.getValue()));
            
            // Save Scheduler Settings (sanitized)
            configService.saveSettingWithCategory("scheduler", "scheduler_start_time", ValidationUtils.sanitize(scheduler_start_time.getText()));
            configService.saveSettingWithCategory("scheduler", "scheduler_frequency", scheduler_frequency.getValue());
            configService.saveSettingWithCategory("scheduler", "scheduler_interval", String.valueOf(scheduler_interval.getValue()));
            
            // Save Email & Templates (sanitized)
            configService.saveSettingWithCategory("email_and_templates", "thesis_reminder_template", ValidationUtils.sanitize(thesis_reminder_template.getText()));
            configService.saveSettingWithCategory("email_and_templates", "registration_confirmation_template", ValidationUtils.sanitize(registration_confirmation_template.getText()));
            configService.saveSettingWithCategory("email_and_templates", "submission_received_template", ValidationUtils.sanitize(submission_received_template.getText()));
            configService.saveSettingWithCategory("email_and_templates", "thesis_template", ValidationUtils.sanitize(thesis_template.getText()));
            configService.saveSettingWithCategory("email_and_templates", "certificate_template", ValidationUtils.sanitize(certificate_template.getText()));
            
            // Save Email SMTP Configuration (sanitized)
            configService.saveSettingWithCategory("email_and_templates", "email_notifications", String.valueOf(email_notifications.isSelected()));
            configService.saveSettingWithCategory("email_and_templates", "smtp_server", ValidationUtils.sanitize(smtp_server.getText()));
            configService.saveSettingWithCategory("email_and_templates", "smtp_port", ValidationUtils.sanitize(smtp_port.getText()));
            configService.saveSettingWithCategory("email_and_templates", "email_address", ValidationUtils.sanitizeEmail(email_address.getText()));
            configService.saveSettingWithCategory("email_and_templates", "email_password", email_password.getText()); // Don't sanitize password
            configService.saveSettingWithCategory("email_and_templates", "use_ssl", String.valueOf(use_ssl.isSelected()));
            
            // Save Email Notification Preferences
            configService.saveSettingWithCategory("email_and_templates", "notify_thesis_deadline", String.valueOf(notify_thesis_deadline.isSelected()));
            configService.saveSettingWithCategory("email_and_templates", "notify_thesis_registration", String.valueOf(notify_thesis_registration.isSelected()));
            configService.saveSettingWithCategory("email_and_templates", "notify_thesis_submission_received", String.valueOf(notify_thesis_submission_received.isSelected()));
            
            // Restart schedulers if settings changed
            BackupSchedulerService.getInstance().restartScheduler();
            app.services.EmailSchedulerService.getInstance().restartScheduler();
            
            // Refresh font sizes across the application
            FontSizeManager.getInstance().refresh();
            javafx.application.Platform.runLater(() -> {
                try {
                    javafx.scene.Parent root = save.getScene().getRoot();
                    FontSizeManager.getInstance().applyFontSizes(root);
                } catch (Exception ex) {
                    System.err.println("Failed to apply font sizes: " + ex.getMessage());
                }
            });
            
            app.services.DesktopNotificationService.getInstance()
                .notifyImportExport("Settings", "success", "All settings have been saved successfully!");
            
        } catch (Exception e) {
            e.printStackTrace();
            app.services.DesktopNotificationService.getInstance()
                .notifyImportExport("Settings", "failed", "Failed to save settings: " + e.getMessage());
        }
    }
    
    @FXML
    private void handleReset() {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Reset Settings");
        confirm.setHeaderText("Reset to Default Settings");
        confirm.setContentText("Are you sure you want to reset all settings to their default values?");
        FontSizeManager.getInstance().applyToAlert(confirm);
        
        confirm.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                // Clear all application settings from database
                ConfigService configService = new ConfigService();
                configService.clearApplicationSettings();
                
                // Reinitialize with defaults
                DataInitializationService initService = new DataInitializationService();
                initService.initializeDefaultData();
                
                // Reload the UI with new defaults
                loadSettings();
                
                // Refresh font sizes with defaults
                FontSizeManager.getInstance().refresh();
                javafx.application.Platform.runLater(() -> {
                    try {
                        javafx.scene.Parent root = reset.getScene().getRoot();
                        FontSizeManager.getInstance().applyFontSizes(root);
                    } catch (Exception ex) {
                        System.err.println("Failed to apply font sizes: " + ex.getMessage());
                    }
                });
                
                app.services.DesktopNotificationService.getInstance()
                    .notifyImportExport("Settings", "success", "All settings have been reset to defaults.");
            }
        });
    }
    
    @FXML
    private void handleBrowseBackupLocation() {
        DirectoryChooser chooser = new DirectoryChooser();
        chooser.setTitle("Select Backup Location");
        File selectedDir = chooser.showDialog(backup_location.getScene().getWindow());
        if (selectedDir != null) {
            backup_location.setText(selectedDir.getAbsolutePath());
        }
    }
    
    @FXML
    private void handleBrowseThesisTemplate() {
        browseForFile(thesis_template, "Select Thesis Registration Confirmation Template");
    }
    
    @FXML
    private void handleBrowseCertificateTemplate() {
        browseForFile(certificate_template, "Select Certificate Template");
    }
    
    private void browseForFile(TextField field, String title) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle(title);
        chooser.getExtensionFilters().addAll(
            new FileChooser.ExtensionFilter("Document Files", "*.docx", "*.doc", "*.pdf"),
            new FileChooser.ExtensionFilter("All Files", "*.*")
        );
        File selectedFile = chooser.showOpenDialog(field.getScene().getWindow());
        if (selectedFile != null) {
            field.setText(selectedFile.getAbsolutePath());
        }
    }
    
    
    @FXML
    private void handleOptimizeDatabase() {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Optimize Database");
        confirm.setHeaderText("Database Optimization");
        confirm.setContentText("This will rebuild indexes and update statistics. Continue?");
        FontSizeManager.getInstance().applyToAlert(confirm);
        
        confirm.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                try {
                    // Run database optimization
                    DatabaseIndexManager.createSearchIndexes();
                    DatabaseIndexManager.analyzeStatistics();
                    
                    app.services.DesktopNotificationService.getInstance()
                        .notifyImportExport("Database Optimization", "success", 
                            "Database optimization completed successfully!");
                } catch (Exception e) {
                    app.services.DesktopNotificationService.getInstance()
                        .notifyImportExport("Database Optimization", "failed", 
                            "Database optimization failed: " + e.getMessage());
                }
            }
        });
    }
    
    // Dropdown Management Methods
    
    @FXML
    private void manageExaminers() {
        app.ui.dialogs.ManageDropdownDialog.show("examiner", "Examiners");
    }
    
    @FXML
    private void manageReviewers() {
        app.ui.dialogs.ManageDropdownDialog.show("reviewer", "Reviewers");
    }
    
    @FXML
    private void manageLanguages() {
        app.ui.dialogs.ManageDropdownDialog.show("language", "Preferred Languages");
    }
    
    @FXML
    private void manageDegrees() {
        app.ui.dialogs.ManageDropdownDialog.show("degree", "Degrees");
    }
    
    @FXML
    private void manageFieldsOfStudy() {
        app.ui.dialogs.ManageDropdownDialog.show("field_of_study", "Fields of Study");
    }
    
    @FXML
    private void handleManualBackup() {
        // Validate backup location
        String backupLocation = backup_location.getText();
        if (backupLocation == null || backupLocation.trim().isEmpty()) {
            app.services.DesktopNotificationService.getInstance()
                .notifyImportExport("Backup", "warning", 
                    "You must set a backup location before performing a backup.");
            return;
        }
        
        // Save current backup location if changed
        configService.saveSetting("backup_location", backupLocation);
        
        // Show progress notification
        app.services.DesktopNotificationService.getInstance()
            .notifyImportExport("Backup", "info", "Creating backup, please wait...");
        
        // Perform backup in background thread
        new Thread(() -> {
            try {
                BackupSchedulerService.BackupResult result = 
                    BackupSchedulerService.getInstance().performManualBackup();
                
                // Update UI on JavaFX thread
                javafx.application.Platform.runLater(() -> {
                    if (result.isSuccess()) {
                        app.services.DesktopNotificationService.getInstance()
                            .notifyBackup("success", "Backup completed successfully. Saved to: " + result.getBackupPath());
                    } else {
                        app.services.DesktopNotificationService.getInstance()
                            .notifyBackup("failed", "Failed to create backup: " + result.getErrorMessage());
                    }
                });
            } catch (Exception e) {
                javafx.application.Platform.runLater(() -> {
                    app.services.DesktopNotificationService.getInstance()
                        .notifyBackup("exception", "An error occurred during backup: " + e.getMessage());
                });
            }
        }).start();
    }
    
    @FXML
    private void handleTestEmail() {
        // Validate email configuration
        if (!email_notifications.isSelected()) {
            app.services.DesktopNotificationService.getInstance()
                .notifyImportExport("Email Test", "warning", 
                    "Please enable email notifications before testing.");
            return;
        }
        
        String emailAddress = email_address.getText();
        String emailPassword = email_password.getText();
        String smtpServer = smtp_server.getText();
        String smtpPort = smtp_port.getText();
        
        if (emailAddress == null || emailAddress.trim().isEmpty()) {
            app.services.DesktopNotificationService.getInstance()
                .notifyImportExport("Email Test", "warning", 
                    "You must configure your email address before testing.");
            return;
        }
        
        if (emailPassword == null || emailPassword.trim().isEmpty()) {
            app.services.DesktopNotificationService.getInstance()
                .notifyImportExport("Email Test", "warning", 
                    "You must configure your email password before testing.");
            return;
        }
        
        // Save current settings first
        configService.saveSetting("email_notifications", "true");
        configService.saveSetting("smtp_server", smtpServer);
        configService.saveSetting("smtp_port", smtpPort);
        configService.saveSetting("email_address", emailAddress);
        configService.saveSetting("email_password", emailPassword);
        configService.saveSetting("use_ssl", String.valueOf(use_ssl.isSelected()));
        
        // Show progress notification
        app.services.DesktopNotificationService.getInstance()
            .notifyImportExport("Email Test", "info", 
                "Testing SMTP configuration, please wait...");
        
        // Send test email in background thread
        new Thread(() -> {
            try {
                EmailService emailService = new EmailService();
                EmailService.EmailTestResult result = emailService.sendTestEmail();
                
                // Update UI on JavaFX thread
                javafx.application.Platform.runLater(() -> {
                    if (result.isSuccess()) {
                        app.services.DesktopNotificationService.getInstance()
                            .notifyEmailActivity(1, 0, "Email Test");
                    } else {
                        app.services.DesktopNotificationService.getInstance()
                            .notifyEmailActivity(0, 1, "Email Test - " + result.getMessage());
                    }
                });
            } catch (Exception e) {
                javafx.application.Platform.runLater(() -> {
                    app.services.DesktopNotificationService.getInstance()
                        .notifyImportExport("Email Test", "failed", 
                            "An error occurred while testing email: " + e.getMessage());
                });
            }
        }).start();
    }
    
    @FXML
    private void handleTestEmailWithTemplate() {
        // Validate email configuration
        if (!email_notifications.isSelected()) {
            app.services.DesktopNotificationService.getInstance()
                .notifyImportExport("Email Test", "warning", 
                    "Please enable email notifications before testing.");
            return;
        }
        
        String emailAddress = email_address.getText();
        String emailPassword = email_password.getText();
        String smtpServer = smtp_server.getText();
        String smtpPort = smtp_port.getText();
        String templatePath = thesis_template.getText();
        
        if (emailAddress == null || emailAddress.trim().isEmpty()) {
            app.services.DesktopNotificationService.getInstance()
                .notifyImportExport("Email Test", "warning", 
                    "You must configure your email address before testing.");
            return;
        }
        
        if (emailPassword == null || emailPassword.trim().isEmpty()) {
            app.services.DesktopNotificationService.getInstance()
                .notifyImportExport("Email Test", "warning", 
                    "You must configure your email password before testing.");
            return;
        }
        
        if (templatePath == null || templatePath.trim().isEmpty()) {
            app.services.DesktopNotificationService.getInstance()
                .notifyImportExport("Email Test", "warning", 
                    "You must set the thesis registration confirmation template path in the Document Templates section.");
            return;
        }
        
        // Save current settings first
        configService.saveSetting("email_notifications", "true");
        configService.saveSetting("smtp_server", smtpServer);
        configService.saveSetting("smtp_port", smtpPort);
        configService.saveSetting("email_address", emailAddress);
        configService.saveSetting("email_password", emailPassword);
        configService.saveSetting("use_ssl", String.valueOf(use_ssl.isSelected()));
        configService.saveSetting("thesis_registration_confirmation_template_path", templatePath);
        
        // Show progress notification
        app.services.DesktopNotificationService.getInstance()
            .notifyImportExport("Email Test", "info", 
                "Testing SMTP configuration with template, please wait...");
        
        // Send test email in background thread
        new Thread(() -> {
            try {
                EmailService emailService = new EmailService();
                EmailService.EmailTestResult result = emailService.sendTestEmailWithTemplate();
                
                // Update UI on JavaFX thread
                javafx.application.Platform.runLater(() -> {
                    if (result.isSuccess()) {
                        app.services.DesktopNotificationService.getInstance()
                            .notifyEmailActivity(1, 0, "Email Test with Template");
                    } else {
                        app.services.DesktopNotificationService.getInstance()
                            .notifyEmailActivity(0, 1, "Email Test with Template - " + result.getMessage());
                    }
                });
            } catch (Exception e) {
                javafx.application.Platform.runLater(() -> {
                    app.services.DesktopNotificationService.getInstance()
                        .notifyImportExport("Email Test", "failed", 
                            "An error occurred while testing email: " + e.getMessage());
                });
            }
        }).start();
    }
    
    // Handle account information update
    @FXML
    private void handleUpdateAccount() {
        currentUser = app.config.SessionManager.getInstance().getCurrentUser();
        if (currentUser == null) {
            showAlert(Alert.AlertType.ERROR, "Session Error", "No active session", 
                     "Please login again.");
            return;
        }
        
        String newUsername = ValidationUtils.sanitize(username.getText());
        String newEmail = ValidationUtils.sanitizeEmail(email.getText());
        String confirmPassword = account_update_password.getText(); // Don't sanitize passwords
        
        // Validation
        if (newUsername.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Validation Error", "Username is required", 
                     "Please enter a username.");
            return;
        }
        
        if (newEmail.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Validation Error", "Email is required", 
                     "Please enter an email address.");
            return;
        }
        
        // Email validation
        if (!ValidationUtils.isValidEmail(newEmail)) {
            showAlert(Alert.AlertType.WARNING, "Validation Error", "Invalid email format", 
                     "Please enter a valid email address.");
            return;
        }
        
        // Check if anything changed
        boolean usernameChanged = !newUsername.equals(currentUser.getUsername());
        boolean emailChanged = !newEmail.equals(currentUser.getEmail());
        
        if (!usernameChanged && !emailChanged) {
            showAlert(Alert.AlertType.INFORMATION, "No Changes", "No updates needed", 
                     "The username and email are the same as before.");
            return;
        }
        
        if (confirmPassword == null || confirmPassword.trim().isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Validation Error", "Password required", 
                     "Please enter your current password to confirm changes.");
            return;
        }
        
        // Verify current password
        AppUser verifiedUser = userService.authenticate(currentUser.getUsername(), confirmPassword);
        if (verifiedUser == null) {
            showAlert(Alert.AlertType.ERROR, "Authentication Failed", "Incorrect password", 
                     "The password you entered is incorrect.");
            return;
        }
        
        // Use verifiedUser which has the ID from database
        Long userId = verifiedUser.getId();
        
        boolean success = true;
        StringBuilder message = new StringBuilder("Successfully updated:\n");
        
        // Update username if changed
        if (usernameChanged) {
            success = userService.updateUsername(userId, newUsername);
            if (success) {
                currentUser.setUsername(newUsername);
                message.append("- Username\n");
            } else {
                showAlert(Alert.AlertType.ERROR, "Update Failed", "Could not update username", 
                         "The username may already be taken.");
                return;
            }
        }
        
        // Update email if changed
        if (emailChanged) {
            success = userService.updateEmail(userId, newEmail);
            if (success) {
                currentUser.setEmail(newEmail);
                message.append("- Email address\n");
            } else {
                showAlert(Alert.AlertType.ERROR, "Update Failed", "Could not update email", 
                         "The email may already be in use.");
                return;
            }
        }
        
        // Update session
        app.config.SessionManager.getInstance().setCurrentUser(currentUser);
        
        // Clear password field
        account_update_password.clear();
        
        showAlert(Alert.AlertType.INFORMATION, "Success", "Account updated", message.toString());
    }
    
    // Handle password change
    @FXML
    private void handleChangePassword() {
        currentUser = app.config.SessionManager.getInstance().getCurrentUser();
        if (currentUser == null) {
            showAlert(Alert.AlertType.ERROR, "Session Error", "No active session", 
                     "Please login again.");
            return;
        }
        
        String currentPassword = current_password.getText();
        String newPassword = new_password.getText();
        String confirmPassword = confirm_new_password.getText();
        
        // Validation (don't sanitize passwords, just check)
        if (currentPassword == null || currentPassword.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Validation Error", "Current password required", 
                     "Please enter your current password.");
            return;
        }
        
        if (newPassword == null || newPassword.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Validation Error", "New password required", 
                     "Please enter a new password.");
            return;
        }
        
        if (newPassword.length() < 6) {
            showAlert(Alert.AlertType.WARNING, "Validation Error", "Password too short", 
                     "Password must be at least 6 characters long.");
            return;
        }
        
        if (!newPassword.equals(confirmPassword)) {
            showAlert(Alert.AlertType.WARNING, "Validation Error", "Passwords don't match", 
                     "The new password and confirmation password do not match.");
            return;
        }
        
        if (currentPassword.equals(newPassword)) {
            showAlert(Alert.AlertType.WARNING, "Validation Error", "Same password", 
                     "The new password must be different from the current password.");
            return;
        }
        
        // Verify current password
        AppUser verifiedUser = userService.authenticate(currentUser.getUsername(), currentPassword);
        if (verifiedUser == null) {
            showAlert(Alert.AlertType.ERROR, "Authentication Failed", "Incorrect password", 
                     "The current password you entered is incorrect.");
            return;
        }
        
        // Update password
        boolean success = userService.updatePassword(currentUser.getId(), newPassword);
        if (success) {
            // Clear fields
            current_password.clear();
            new_password.clear();
            confirm_new_password.clear();
            
            showAlert(Alert.AlertType.INFORMATION, "Success", "Password updated", 
                     "Your password has been successfully changed.");
        } else {
            showAlert(Alert.AlertType.ERROR, "Update Failed", "Could not update password", 
                     "An error occurred while updating your password.");
        }
    }
    
    // Helper method to show alerts
    private void showAlert(Alert.AlertType type, String title, String header, String content) {
        String status = type == Alert.AlertType.INFORMATION ? "success" : 
                       type == Alert.AlertType.WARNING ? "warning" : "failed";
        String message = (header != null ? header + "\n" : "") + content;
        app.services.DesktopNotificationService.getInstance()
            .notifyImportExport(title, status, message);
    }
}
