package app.ui.controllers;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.DirectoryChooser;
import javafx.stage.FileChooser;
import app.services.ConfigService;
import app.services.BackupSchedulerService;
import app.services.EmailService;
import app.services.UserService;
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
    @FXML private ComboBox<String> languageCombo;
    @FXML private CheckBox notifyEmailActivityCheck;
    @FXML private CheckBox notifyBackupCheck;
    @FXML private CheckBox notifyExportImportCheck;
    @FXML private Spinner<Integer> deadlineReminderDaysSpinner;
    
    // Backup Settings
    @FXML private CheckBox autoBackupCheck;
    @FXML private ComboBox<String> backupFrequencyCombo;
    @FXML private TextField backupTimeField;
    @FXML private TextField backupLocationField;
    @FXML private Spinner<Integer> backupRetentionSpinner;
    
    // Scheduler Settings
    @FXML private TextField schedulerStartTimeField;
    @FXML private ComboBox<String> schedulerFrequencyCombo;
    @FXML private Spinner<Integer> schedulerIntervalSpinner;
    
    // Templates
    @FXML private TextArea thesisReminderTemplate;
    @FXML private TextField thesisTemplateField;
    @FXML private TextField certificateTemplateField;
    @FXML private TextArea registrationConfirmationTemplateArea;
    @FXML private TextArea submissionReceivedTemplateArea;
    
    // Notifications
    @FXML private CheckBox emailNotificationsCheck;
    @FXML private TextField smtpServerField;
    @FXML private TextField smtpPortField;
    @FXML private TextField emailAddressField;
    @FXML private PasswordField emailPasswordField;
    @FXML private CheckBox useSSLCheck;
    @FXML private CheckBox notifyThesisDeadlineCheck;
    @FXML private CheckBox notifyThesisRegistrationCheck;
    @FXML private CheckBox notifyThesisSubmissionReceivedCheck;
    
    // User Account
    @FXML private TextField usernameField;
    @FXML private TextField emailField;
    @FXML private PasswordField accountUpdatePasswordField;
    @FXML private PasswordField currentPasswordField;
    @FXML private PasswordField newPasswordField;
    @FXML private PasswordField confirmNewPasswordField;
    
    // Buttons
    @FXML private Button saveBtn;
    @FXML private Button resetBtn;
    @FXML private TabPane settingsTabPane;
    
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
        backupRetentionSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 365, 30, 1));
        deadlineReminderDaysSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 30, 7, 1));
        schedulerIntervalSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 12, 6, 1));
        
        // Populate ComboBoxes
        languageCombo.getItems().addAll("English", "German", "French", "Spanish");
        backupFrequencyCombo.getItems().addAll("Daily", "Weekly", "Monthly");
        schedulerFrequencyCombo.getItems().addAll("Once", "Twice", "Thrice");
    }
    
    private void loadSettings() {
        // Load settings from database
        languageCombo.setValue(configService.getSetting("language", "English"));
        notifyEmailActivityCheck.setSelected(configService.getBooleanSetting("notify_email_activity_type", true));
        notifyBackupCheck.setSelected(configService.getBooleanSetting("notify_backup_type", true));
        notifyExportImportCheck.setSelected(configService.getBooleanSetting("notify_export_import_type", true));
        deadlineReminderDaysSpinner.getValueFactory().setValue(configService.getIntSetting("deadline_reminder_days", 7));
        
        // Automation Settings
        autoBackupCheck.setSelected(configService.getBooleanSetting("auto_backup", false));
        backupFrequencyCombo.setValue(configService.getSetting("backup_frequency", "Daily"));
        backupTimeField.setText(configService.getSetting("backup_time", "02:00"));
        backupLocationField.setText(configService.getSetting("backup_location", ""));
        backupRetentionSpinner.getValueFactory().setValue(configService.getIntSetting("backup_retention", 30));
        
        // Templates
        thesisReminderTemplate.setText(configService.getSetting("thesis_reminder_template", 
            "Dear {student_name},\\n\\nThis is a reminder that your thesis \"{thesis_title}\" is due on {deadline}.\\n\\nPlease ensure timely submission."));
        thesisTemplateField.setText(configService.getSetting("thesis_registration_confirmation_template_path", ""));
        certificateTemplateField.setText(configService.getSetting("thesis_submission_received_template_path", ""));
        registrationConfirmationTemplateArea.setText(configService.getSetting("registration_confirmation_template",
            "Dear {student_name},\\n\\nYour thesis registration has been confirmed.\\n\\nThesis Title: {thesis_title}\\nSupervisor: {supervisor_name}\\nStart Date: {start_date}\\nEnd Date: {end_date}\\n\\nBest regards"));
        submissionReceivedTemplateArea.setText(configService.getSetting("submission_received_template",
            "Dear {student_name},\\n\\nWe have received your thesis submission.\\n\\nThesis Title: {thesis_title}\\nSubmission Date: {submission_date}\\n\\nYour submission will be reviewed soon.\\n\\nBest regards"));
        
        // Email Notifications
        emailNotificationsCheck.setSelected(configService.getBooleanSetting("email_notifications", false));
        smtpServerField.setText(configService.getSetting("smtp_server", "smtp.gmail.com"));
        smtpPortField.setText(configService.getSetting("smtp_port", "587"));
        emailAddressField.setText(configService.getSetting("email_address", ""));
        emailPasswordField.setText(configService.getSetting("email_password", ""));
        useSSLCheck.setSelected(configService.getBooleanSetting("use_ssl", true));
        notifyThesisDeadlineCheck.setSelected(configService.getBooleanSetting("notify_thesis_deadline", true));
        notifyThesisRegistrationCheck.setSelected(configService.getBooleanSetting("notify_thesis_registration", true));
        notifyThesisSubmissionReceivedCheck.setSelected(configService.getBooleanSetting("notify_thesis_submission_received", true));
        
        // Scheduler Settings
        schedulerStartTimeField.setText(configService.getSetting("scheduler_start_time", "09:00"));
        schedulerFrequencyCombo.setValue(configService.getSetting("scheduler_frequency", "Once"));
        schedulerIntervalSpinner.getValueFactory().setValue(configService.getIntSetting("scheduler_interval_hours", 6));
    }
    
    private void loadCurrentUserData() {
        currentUser = app.config.SessionManager.getInstance().getCurrentUser();
        if (currentUser != null) {
            usernameField.setText(currentUser.getUsername());
            emailField.setText(currentUser.getEmail() != null ? currentUser.getEmail() : "");
        }
    }
    
    private void setupListeners() {
        // Enable/disable related fields based on checkboxes
        backupFrequencyCombo.setDisable(!autoBackupCheck.isSelected());
        backupTimeField.setDisable(!autoBackupCheck.isSelected());
        backupLocationField.setDisable(!autoBackupCheck.isSelected());
        backupRetentionSpinner.setDisable(!autoBackupCheck.isSelected());
        autoBackupCheck.selectedProperty().addListener((obs, old, newVal) -> {
            backupFrequencyCombo.setDisable(!newVal);
            backupTimeField.setDisable(!newVal);
            backupLocationField.setDisable(!newVal);
            backupRetentionSpinner.setDisable(!newVal);
        });
        
        // Email notification fields
        smtpServerField.setDisable(!emailNotificationsCheck.isSelected());
        smtpPortField.setDisable(!emailNotificationsCheck.isSelected());
        emailAddressField.setDisable(!emailNotificationsCheck.isSelected());
        emailPasswordField.setDisable(!emailNotificationsCheck.isSelected());
        useSSLCheck.setDisable(!emailNotificationsCheck.isSelected());
        emailNotificationsCheck.selectedProperty().addListener((obs, old, newVal) -> {
            smtpServerField.setDisable(!newVal);
            smtpPortField.setDisable(!newVal);
            emailAddressField.setDisable(!newVal);
            emailPasswordField.setDisable(!newVal);
            useSSLCheck.setDisable(!newVal);
        });
    }
    
    @FXML
    private void handleSave() {
        try {
            // Save General Settings
            configService.saveSetting("language", languageCombo.getValue());
            configService.saveSetting("notify_email_activity_type", String.valueOf(notifyEmailActivityCheck.isSelected()));
            configService.saveSetting("notify_backup_type", String.valueOf(notifyBackupCheck.isSelected()));
            configService.saveSetting("notify_export_import_type", String.valueOf(notifyExportImportCheck.isSelected()));
            configService.saveSetting("deadline_reminder_days", String.valueOf(deadlineReminderDaysSpinner.getValue()));
            
            // Save Automation Settings
            configService.saveSetting("auto_backup", String.valueOf(autoBackupCheck.isSelected()));
            configService.saveSetting("backup_frequency", backupFrequencyCombo.getValue());
            configService.saveSetting("backup_time", backupTimeField.getText());
            configService.saveSetting("backup_location", backupLocationField.getText());
            configService.saveSetting("backup_retention", String.valueOf(backupRetentionSpinner.getValue()));
            
            // Save Templates
            configService.saveSetting("thesis_reminder_template", thesisReminderTemplate.getText());
            configService.saveSetting("thesis_registration_confirmation_template_path", thesisTemplateField.getText());
            configService.saveSetting("thesis_submission_received_template_path", certificateTemplateField.getText());
            configService.saveSetting("registration_confirmation_template", registrationConfirmationTemplateArea.getText());
            configService.saveSetting("submission_received_template", submissionReceivedTemplateArea.getText());
            
            // Save Email Settings
            configService.saveSetting("email_notifications", String.valueOf(emailNotificationsCheck.isSelected()));
            configService.saveSetting("smtp_server", smtpServerField.getText());
            configService.saveSetting("smtp_port", smtpPortField.getText());
            configService.saveSetting("email_address", emailAddressField.getText());
            configService.saveSetting("email_password", emailPasswordField.getText());
            configService.saveSetting("use_ssl", String.valueOf(useSSLCheck.isSelected()));
            configService.saveSetting("notify_thesis_deadline", String.valueOf(notifyThesisDeadlineCheck.isSelected()));
            configService.saveSetting("notify_thesis_registration", String.valueOf(notifyThesisRegistrationCheck.isSelected()));
            configService.saveSetting("notify_thesis_submission_received", String.valueOf(notifyThesisSubmissionReceivedCheck.isSelected()));
            
            // Save Scheduler Settings
            configService.saveSetting("scheduler_start_time", schedulerStartTimeField.getText());
            configService.saveSetting("scheduler_frequency", schedulerFrequencyCombo.getValue());
            configService.saveSetting("scheduler_interval_hours", String.valueOf(schedulerIntervalSpinner.getValue()));
            
            // Restart schedulers if settings changed
            BackupSchedulerService.getInstance().restartScheduler();
            app.services.EmailSchedulerService.getInstance().restartScheduler();
            
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("Settings Saved");
            alert.setHeaderText(null);
            alert.setContentText("All settings have been saved successfully!");
            alert.showAndWait();
            
        } catch (Exception e) {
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
                loadSettings(); // Reload defaults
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
        File selectedDir = chooser.showDialog(backupLocationField.getScene().getWindow());
        if (selectedDir != null) {
            backupLocationField.setText(selectedDir.getAbsolutePath());
        }
    }
    
    @FXML
    private void handleBrowseThesisTemplate() {
        browseForFile(thesisTemplateField, "Select Thesis Registration Confirmation Template");
    }
    
    @FXML
    private void handleBrowseCertificateTemplate() {
        browseForFile(certificateTemplateField, "Select Certificate Template");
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
        String backupLocation = backupLocationField.getText();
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
        if (!emailNotificationsCheck.isSelected()) {
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Email Notifications Disabled");
            alert.setHeaderText("Please enable email notifications");
            alert.setContentText("Check 'Enable email notifications' before testing.");
            alert.showAndWait();
            return;
        }
        
        String emailAddress = emailAddressField.getText();
        String emailPassword = emailPasswordField.getText();
        String smtpServer = smtpServerField.getText();
        String smtpPort = smtpPortField.getText();
        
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
        configService.saveSetting("use_ssl", String.valueOf(useSSLCheck.isSelected()));
        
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
        if (!emailNotificationsCheck.isSelected()) {
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Email Notifications Disabled");
            alert.setHeaderText("Please enable email notifications");
            alert.setContentText("Check 'Enable email notifications' before testing.");
            alert.showAndWait();
            return;
        }
        
        String emailAddress = emailAddressField.getText();
        String emailPassword = emailPasswordField.getText();
        String smtpServer = smtpServerField.getText();
        String smtpPort = smtpPortField.getText();
        String templatePath = thesisTemplateField.getText();
        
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
        configService.saveSetting("use_ssl", String.valueOf(useSSLCheck.isSelected()));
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
        
        String newUsername = usernameField.getText();
        String newEmail = emailField.getText();
        String confirmPassword = accountUpdatePasswordField.getText();
        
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
        accountUpdatePasswordField.clear();
        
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
        
        String currentPassword = currentPasswordField.getText();
        String newPassword = newPasswordField.getText();
        String confirmPassword = confirmNewPasswordField.getText();
        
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
            currentPasswordField.clear();
            newPasswordField.clear();
            confirmNewPasswordField.clear();
            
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
