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
import java.io.File;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

public class SettingsController {
    
    private ConfigService configService;
    private UserService userService;
    private AppUser currentUser;
    
    // General Settings
    @FXML private ComboBox<String> language;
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
    
    private void setupSpinners() {
        // Setup spinner value factories
        backup_retention.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 365, 30, 1));
        deadline_reminder_days.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 30, 7, 1));
        scheduler_interval.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 12, 6, 1));
        
        // Populate ComboBoxes
        language.getItems().addAll("English", "German", "French", "Spanish");
        backup_frequency.getItems().addAll("Daily", "Weekly", "Monthly");
        scheduler_frequency.getItems().addAll("Once", "Twice", "Thrice");
    }
    
    private void loadSettings() {
        // General Settings - using FXML IDs as config_key
        language.setValue(configService.getValue("general", "language", "English"));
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
    
    @FXML
    private void handleSave() {
        try {
            // Save General Settings - using FXML IDs as config_key
            configService.saveSettingWithCategory("general", "language", language.getValue());
            configService.saveSettingWithCategory("general", "notify_email_activity", String.valueOf(notify_email_activity.isSelected()));
            configService.saveSettingWithCategory("general", "notify_backup", String.valueOf(notify_backup.isSelected()));
            configService.saveSettingWithCategory("general", "notify_export_import", String.valueOf(notify_export_import.isSelected()));
            configService.saveSettingWithCategory("general", "deadline_reminder_days", String.valueOf(deadline_reminder_days.getValue()));
            
            // Save Backup Settings
            configService.saveSettingWithCategory("backup", "auto_backup", String.valueOf(auto_backup.isSelected()));
            configService.saveSettingWithCategory("backup", "backup_frequency", backup_frequency.getValue());
            configService.saveSettingWithCategory("backup", "backup_time", backup_time.getText());
            configService.saveSettingWithCategory("backup", "backup_location", backup_location.getText());
            configService.saveSettingWithCategory("backup", "backup_retention", String.valueOf(backup_retention.getValue()));
            
            // Save Scheduler Settings
            configService.saveSettingWithCategory("scheduler", "scheduler_start_time", scheduler_start_time.getText());
            configService.saveSettingWithCategory("scheduler", "scheduler_frequency", scheduler_frequency.getValue());
            configService.saveSettingWithCategory("scheduler", "scheduler_interval", String.valueOf(scheduler_interval.getValue()));
            
            // Save Email & Templates
            configService.saveSettingWithCategory("email_and_templates", "thesis_reminder_template", thesis_reminder_template.getText());
            configService.saveSettingWithCategory("email_and_templates", "registration_confirmation_template", registration_confirmation_template.getText());
            configService.saveSettingWithCategory("email_and_templates", "submission_received_template", submission_received_template.getText());
            configService.saveSettingWithCategory("email_and_templates", "thesis_template", thesis_template.getText());
            configService.saveSettingWithCategory("email_and_templates", "certificate_template", certificate_template.getText());
            
            // Save Email SMTP Configuration
            configService.saveSettingWithCategory("email_and_templates", "email_notifications", String.valueOf(email_notifications.isSelected()));
            configService.saveSettingWithCategory("email_and_templates", "smtp_server", smtp_server.getText());
            configService.saveSettingWithCategory("email_and_templates", "smtp_port", smtp_port.getText());
            configService.saveSettingWithCategory("email_and_templates", "email_address", email_address.getText());
            configService.saveSettingWithCategory("email_and_templates", "email_password", email_password.getText());
            configService.saveSettingWithCategory("email_and_templates", "use_ssl", String.valueOf(use_ssl.isSelected()));
            
            // Save Email Notification Preferences
            configService.saveSettingWithCategory("email_and_templates", "notify_thesis_deadline", String.valueOf(notify_thesis_deadline.isSelected()));
            configService.saveSettingWithCategory("email_and_templates", "notify_thesis_registration", String.valueOf(notify_thesis_registration.isSelected()));
            configService.saveSettingWithCategory("email_and_templates", "notify_thesis_submission_received", String.valueOf(notify_thesis_submission_received.isSelected()));
            
            // Restart schedulers if settings changed
            BackupSchedulerService.getInstance().restartScheduler();
            app.services.EmailSchedulerService.getInstance().restartScheduler();
            
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("Settings Saved");
            alert.setHeaderText(null);
            alert.setContentText("All settings have been saved successfully!");
            alert.showAndWait();
            
        } catch (Exception e) {
            e.printStackTrace();
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Save Error");
            alert.setHeaderText("Failed to save settings");
            alert.setContentText("Error: " + e.getMessage());
            alert.showAndWait();
        }
    }
    
    @FXML
    private void handleReset() {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Reset Settings");
        confirm.setHeaderText("Reset to Default Settings");
        confirm.setContentText("Are you sure you want to reset all settings to their default values?");
        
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
                
                Alert success = new Alert(Alert.AlertType.INFORMATION);
                success.setTitle("Settings Reset");
                success.setContentText("All settings have been reset to defaults.");
                success.showAndWait();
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
        
        confirm.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                try {
                    // Run database optimization
                    DatabaseIndexManager.createSearchIndexes();
                    DatabaseIndexManager.analyzeStatistics();
                    
                    Alert success = new Alert(Alert.AlertType.INFORMATION);
                    success.setTitle("Optimization Complete");
                    success.setHeaderText(null);
                    success.setContentText("Database optimization completed successfully!");
                    success.showAndWait();
                } catch (Exception e) {
                    Alert error = new Alert(Alert.AlertType.ERROR);
                    error.setTitle("Optimization Failed");
                    error.setHeaderText("Database optimization failed");
                    error.setContentText("Error: " + e.getMessage());
                    error.showAndWait();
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
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Backup Location Required");
            alert.setHeaderText("Please configure backup location");
            alert.setContentText("You must set a backup location before performing a backup.");
            alert.showAndWait();
            return;
        }
        
        // Save current backup location if changed
        configService.saveSetting("backup_location", backupLocation);
        
        // Show progress
        Alert progressAlert = new Alert(Alert.AlertType.INFORMATION);
        progressAlert.setTitle("Backup in Progress");
        progressAlert.setHeaderText("Creating backup...");
        progressAlert.setContentText("Please wait while the backup is being created.");
        progressAlert.show();
        
        // Perform backup in background thread
        new Thread(() -> {
            try {
                BackupSchedulerService.BackupResult result = 
                    BackupSchedulerService.getInstance().performManualBackup();
                
                // Update UI on JavaFX thread
                javafx.application.Platform.runLater(() -> {
                    progressAlert.close();
                    
                    if (result.isSuccess()) {
                        Alert success = new Alert(Alert.AlertType.INFORMATION);
                        success.setTitle("Backup Successful");
                        success.setHeaderText("Backup completed successfully");
                        success.setContentText("Backup saved to:\n" + result.getBackupPath());
                        success.showAndWait();
                    } else {
                        Alert error = new Alert(Alert.AlertType.ERROR);
                        error.setTitle("Backup Failed");
                        error.setHeaderText("Failed to create backup");
                        error.setContentText("Error: " + result.getErrorMessage());
                        error.showAndWait();
                    }
                });
            } catch (Exception e) {
                javafx.application.Platform.runLater(() -> {
                    progressAlert.close();
                    Alert error = new Alert(Alert.AlertType.ERROR);
                    error.setTitle("Backup Error");
                    error.setHeaderText("An error occurred during backup");
                    error.setContentText("Error: " + e.getMessage());
                    error.showAndWait();
                });
            }
        }).start();
    }
    
    @FXML
    private void handleTestEmail() {
        // Validate email configuration
        if (!email_notifications.isSelected()) {
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Email Notifications Disabled");
            alert.setHeaderText("Please enable email notifications");
            alert.setContentText("Check 'Enable email notifications' before testing.");
            alert.showAndWait();
            return;
        }
        
        String emailAddress = email_address.getText();
        String emailPassword = email_password.getText();
        String smtpServer = smtp_server.getText();
        String smtpPort = smtp_port.getText();
        
        if (emailAddress == null || emailAddress.trim().isEmpty()) {
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Email Address Required");
            alert.setHeaderText("Please enter email address");
            alert.setContentText("You must configure your email address before testing.");
            alert.showAndWait();
            return;
        }
        
        if (emailPassword == null || emailPassword.trim().isEmpty()) {
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Email Password Required");
            alert.setHeaderText("Please enter email password");
            alert.setContentText("You must configure your email password before testing.");
            alert.showAndWait();
            return;
        }
        
        // Save current settings first
        configService.saveSetting("email_notifications", "true");
        configService.saveSetting("smtp_server", smtpServer);
        configService.saveSetting("smtp_port", smtpPort);
        configService.saveSetting("email_address", emailAddress);
        configService.saveSetting("email_password", emailPassword);
        configService.saveSetting("use_ssl", String.valueOf(use_ssl.isSelected()));
        
        // Show progress
        Alert progressAlert = new Alert(Alert.AlertType.INFORMATION);
        progressAlert.setTitle("Sending Test Email");
        progressAlert.setHeaderText("Testing SMTP configuration...");
        progressAlert.setContentText("Please wait while we send a test email to " + emailAddress);
        progressAlert.show();
        
        // Send test email in background thread
        new Thread(() -> {
            try {
                EmailService emailService = new EmailService();
                EmailService.EmailTestResult result = emailService.sendTestEmail();
                
                // Update UI on JavaFX thread
                javafx.application.Platform.runLater(() -> {
                    progressAlert.close();
                    
                    if (result.isSuccess()) {
                        Alert success = new Alert(Alert.AlertType.INFORMATION);
                        success.setTitle("Test Email Sent");
                        success.setHeaderText("SMTP configuration is working!");
                        success.setContentText(result.getMessage() + "\n\nPlease check your inbox.");
                        success.showAndWait();
                    } else {
                        Alert error = new Alert(Alert.AlertType.ERROR);
                        error.setTitle("Test Email Failed");
                        error.setHeaderText("Failed to send test email");
                        error.setContentText(result.getMessage() + "\n\nPlease verify your SMTP settings and credentials.");
                        error.showAndWait();
                    }
                });
            } catch (Exception e) {
                javafx.application.Platform.runLater(() -> {
                    progressAlert.close();
                    Alert error = new Alert(Alert.AlertType.ERROR);
                    error.setTitle("Email Error");
                    error.setHeaderText("An error occurred while testing email");
                    error.setContentText("Error: " + e.getMessage());
                    error.showAndWait();
                });
            }
        }).start();
    }
    
    @FXML
    private void handleTestEmailWithTemplate() {
        // Validate email configuration
        if (!email_notifications.isSelected()) {
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Email Notifications Disabled");
            alert.setHeaderText("Please enable email notifications");
            alert.setContentText("Check 'Enable email notifications' before testing.");
            alert.showAndWait();
            return;
        }
        
        String emailAddress = email_address.getText();
        String emailPassword = email_password.getText();
        String smtpServer = smtp_server.getText();
        String smtpPort = smtp_port.getText();
        String templatePath = thesis_template.getText();
        
        if (emailAddress == null || emailAddress.trim().isEmpty()) {
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Email Address Required");
            alert.setHeaderText("Please enter email address");
            alert.setContentText("You must configure your email address before testing.");
            alert.showAndWait();
            return;
        }
        
        if (emailPassword == null || emailPassword.trim().isEmpty()) {
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Email Password Required");
            alert.setHeaderText("Please enter email password");
            alert.setContentText("You must configure your email password before testing.");
            alert.showAndWait();
            return;
        }
        
        if (templatePath == null || templatePath.trim().isEmpty()) {
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Template Not Configured");
            alert.setHeaderText("Please configure thesis registration confirmation template");
            alert.setContentText("You must set the thesis registration confirmation template path in the Document Templates section above.");
            alert.showAndWait();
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
        
        // Show progress
        Alert progressAlert = new Alert(Alert.AlertType.INFORMATION);
        progressAlert.setTitle("Sending Test Email with Template");
        progressAlert.setHeaderText("Testing SMTP configuration...");
        progressAlert.setContentText("Please wait while we send a test email with template attachment to " + emailAddress);
        progressAlert.show();
        
        // Send test email in background thread
        new Thread(() -> {
            try {
                EmailService emailService = new EmailService();
                EmailService.EmailTestResult result = emailService.sendTestEmailWithTemplate();
                
                // Update UI on JavaFX thread
                javafx.application.Platform.runLater(() -> {
                    progressAlert.close();
                    
                    if (result.isSuccess()) {
                        Alert success = new Alert(Alert.AlertType.INFORMATION);
                        success.setTitle("Test Email with Template Sent");
                        success.setHeaderText("SMTP configuration is working!");
                        success.setContentText(result.getMessage() + "\n\nPlease check your inbox for the email with attached template.");
                        success.showAndWait();
                    } else {
                        Alert error = new Alert(Alert.AlertType.ERROR);
                        error.setTitle("Test Email Failed");
                        error.setHeaderText("Failed to send test email with template");
                        error.setContentText(result.getMessage());
                        error.showAndWait();
                    }
                });
            } catch (Exception e) {
                javafx.application.Platform.runLater(() -> {
                    progressAlert.close();
                    Alert error = new Alert(Alert.AlertType.ERROR);
                    error.setTitle("Email Error");
                    error.setHeaderText("An error occurred while testing email");
                    error.setContentText("Error: " + e.getMessage());
                    error.showAndWait();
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
        
        String newUsername = username.getText();
        String newEmail = email.getText();
        String confirmPassword = account_update_password.getText();
        
        // Validation
        if (newUsername == null || newUsername.trim().isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Validation Error", "Username is required", 
                     "Please enter a username.");
            return;
        }
        
        if (newEmail == null || newEmail.trim().isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Validation Error", "Email is required", 
                     "Please enter an email address.");
            return;
        }
        
        // Basic email validation
        if (!newEmail.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")) {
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
        
        boolean success = true;
        StringBuilder message = new StringBuilder("Successfully updated:\n");
        
        // Update username if changed
        if (usernameChanged) {
            success = userService.updateUsername(currentUser.getId(), newUsername);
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
            success = userService.updateEmail(currentUser.getId(), newEmail);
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
        
        // Validation
        if (currentPassword == null || currentPassword.trim().isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Validation Error", "Current password required", 
                     "Please enter your current password.");
            return;
        }
        
        if (newPassword == null || newPassword.trim().isEmpty()) {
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
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(header);
        alert.setContentText(content);
        alert.showAndWait();
    }
}
