package app.ui.controllers;

import javafx.fxml.FXML;
import app.config.LogManager;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.DirectoryChooser;
import app.services.ConfigService;
import app.services.BackupSchedulerService;
import app.services.UserService;
import app.entities.AppUser;
import app.utils.ValidationUtils;
import app.utils.I18nManager;
import app.ui.FontSizeManager;
import app.ui.InAppAlerts;
import java.io.File;
import java.util.Arrays;
import java.util.List;
import javafx.beans.InvalidationListener;
import javafx.beans.Observable;

public class SettingsController {
    
    private static SettingsController instance;
    
    private ConfigService configService;
    private UserService userService;
    private AppUser currentUser;
    private I18nManager i18n;
    
    // General Settings
    @FXML private ComboBox<String> language;
    @FXML private ComboBox<String> ui_font_size;
    @FXML private CheckBox notify_backup;
    @FXML private CheckBox notify_export_import;
    @FXML private CheckBox review_qr_before_import;
    @FXML private CheckBox minimize_to_tray_on_close;
    @FXML private Spinner<Integer> deadline_reminder_days;
    
    // Backup Settings
    @FXML private CheckBox auto_backup;
    @FXML private ComboBox<String> backup_frequency;
    @FXML private TextField backup_time;
    @FXML private TextField backup_location;
    @FXML private Spinner<Integer> backup_retention;
    
    // Email Message Templates (used for mailto links)
    @FXML private TextArea thesis_reminder_template;
    @FXML private TextArea registration_confirmation_template;
    @FXML private TextArea submission_received_template;
    
    // User Account
    @FXML private TextField username;
    @FXML private PasswordField current_password;
    @FXML private PasswordField new_password;
    @FXML private PasswordField confirm_new_password;
    
    // Buttons
    @FXML private Button save;
    @FXML private TabPane settings_tabs;

    private List<Object> savedGeneralValues;
    private List<Object> savedOtherValues;
    
    @FXML
    public void initialize() {
        instance = this;
        configService = new ConfigService();
        userService = new UserService();
        i18n = I18nManager.getInstance();
        setupSpinners();
        loadSettings();
        loadCurrentUserData();
        setupListeners();
        setupChangeTracking();
        
        // Start backup scheduler
        BackupSchedulerService.getInstance().startScheduler();
    }
    
    public static SettingsController getInstance() {
        return instance;
    }
    
    private void setupSpinners() {
        // Setup spinner value factories
        backup_retention.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 365, 30, 1));
        deadline_reminder_days.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 30, 7, 1));
        
        // Populate with canonical values directly; dropdown values are intentionally not translated.
        language.getItems().setAll(
            "DE",
            "EN"
        );
        ui_font_size.getItems().setAll(
            "OFF",
            "MEDIUM",
            "LARGE"
        );
        backup_frequency.getItems().setAll(
            "DAILY",
            "WEEKLY",
            "MONTHLY"
        );
    }
    
    private void loadSettings() {
        // General Settings - using FXML IDs as config_key
        String storedLanguage = configService.getValue("general", "language", "DE");
        language.setValue((storedLanguage == null || storedLanguage.isBlank()) ? "DE" : storedLanguage.trim());

        String storedFontSize = configService.getValue("general", "ui_font_size", "OFF");
        ui_font_size.setValue(normalizeFontSizeOption(storedFontSize));

        notify_backup.setSelected(Boolean.parseBoolean(configService.getValue("general", "notify_backup", "true")));
        notify_export_import.setSelected(Boolean.parseBoolean(configService.getValue("general", "notify_export_import", "true")));
        review_qr_before_import.setSelected(Boolean.parseBoolean(
            configService.getValue("general", "review_qr_before_import", "true")
        ));
        minimize_to_tray_on_close.setSelected(Boolean.parseBoolean(
            configService.getValue("general", "minimize_to_tray_on_close", "false")
        ));
        deadline_reminder_days.getValueFactory().setValue(Integer.parseInt(configService.getValue("general", "deadline_reminder_days", "7")));
        
        // Backup Settings
        auto_backup.setSelected(Boolean.parseBoolean(configService.getValue("backup", "auto_backup", "false")));
        String storedFrequency = configService.getValue("backup", "backup_frequency", "DAILY");
        backup_frequency.setValue((storedFrequency == null || storedFrequency.isBlank()) ? "DAILY" : storedFrequency.trim());

        backup_time.setText(configService.getValue("backup", "backup_time", "02:00"));
        backup_location.setText(configService.getValue("backup", "backup_location", ""));
        backup_retention.getValueFactory().setValue(Integer.parseInt(configService.getValue("backup", "backup_retention", "30")));
        
        // Email Message Templates (used for mailto link body content)
        thesis_reminder_template.setText(configService.getValue("email_and_templates", "thesis_reminder_template", 
            "Dear {student_name},\\n\\nThis is a reminder that your thesis \"{thesis_title}\" is due on {deadline}.\\n\\nPlease ensure timely submission."));
        registration_confirmation_template.setText(configService.getValue("email_and_templates", "registration_confirmation_template",
            "Dear {student_name},\\n\\nYour thesis registration has been confirmed.\\n\\nThesis Title: {thesis_title}\\nSupervisor: {supervisor_name}\\nStart Date: {start_date}\\nEnd Date: {end_date}\\n\\nBest regards"));
        submission_received_template.setText(configService.getValue("email_and_templates", "submission_received_template",
            "Dear {student_name},\\n\\nWe have received your thesis submission.\\n\\nThesis Title: {thesis_title}\\nSubmission Date: {submission_date}\\n\\nYour submission will be reviewed soon.\\n\\nBest regards"));
        rememberSavedValues();
    }
    
    /**
     * Public method to reload settings from cache
     * Called when settings page is selected to ensure fresh data
     */
    public void reloadSettings() {
        // Selecting Settings again must not silently replace an existing draft.
        if (hasUnsavedSettings()) return;
        loadSettings();
        loadCurrentUserData();
    }
    
    private void loadCurrentUserData() {
        currentUser = app.config.SessionManager.getInstance().getCurrentUser();
        if (currentUser != null) {
            username.setText(currentUser.getUsername());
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
        
    }

    private List<Object> generalValues() {
        return Arrays.asList(language.getValue(), ui_font_size.getValue(),
            notify_backup.isSelected(), notify_export_import.isSelected(),
            review_qr_before_import.isSelected(), minimize_to_tray_on_close.isSelected(),
            deadline_reminder_days.getEditor().getText());
    }

    private List<Object> otherValues() {
        return Arrays.asList(auto_backup.isSelected(), backup_frequency.getValue(),
            backup_time.getText(), backup_location.getText(), backup_retention.getEditor().getText(),
            thesis_reminder_template.getText(), registration_confirmation_template.getText(),
            submission_received_template.getText());
    }

    public boolean hasUnsavedGeneralSettings() {
        return savedGeneralValues != null && !savedGeneralValues.equals(generalValues());
    }

    boolean hasUnsavedSettings() {
        return hasUnsavedGeneralSettings()
            || (savedOtherValues != null && !savedOtherValues.equals(otherValues()));
    }

    private void rememberSavedValues() {
        savedGeneralValues = generalValues();
        savedOtherValues = otherValues();
        updateSaveButton();
    }

    private void updateSaveButton() {
        save.setDisable(!hasUnsavedSettings());
    }

    private void setupChangeTracking() {
        InvalidationListener changed = ignored -> updateSaveButton();
        Observable[] inputs = {
            language.valueProperty(), ui_font_size.valueProperty(), notify_backup.selectedProperty(),
            notify_export_import.selectedProperty(), review_qr_before_import.selectedProperty(),
            minimize_to_tray_on_close.selectedProperty(),
            deadline_reminder_days.getEditor().textProperty(), auto_backup.selectedProperty(),
            backup_frequency.valueProperty(), backup_time.textProperty(), backup_location.textProperty(),
            backup_retention.getEditor().textProperty(), thesis_reminder_template.textProperty(),
            registration_confirmation_template.textProperty(), submission_received_template.textProperty()
        };
        for (Observable input : inputs) input.addListener(changed);
        updateSaveButton();
    }

    /** Only the General tab participates in leave-page confirmation. */
    public boolean confirmNavigationAway() {
        if (!hasUnsavedGeneralSettings()) return true;
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle(i18n.getString("settings.unsaved.title"));
        alert.setHeaderText(i18n.getString("settings.unsaved.header"));
        alert.setContentText(i18n.getString("settings.unsaved.message"));
        ButtonType saveChanges = new ButtonType(i18n.getString("settings.unsaved.save"), ButtonBar.ButtonData.YES);
        ButtonType discard = new ButtonType(i18n.getString("settings.unsaved.discard"), ButtonBar.ButtonData.NO);
        alert.getButtonTypes().setAll(saveChanges, discard, ButtonType.CANCEL);
        if (save.getScene() != null && save.getScene().getWindow() != null) {
            alert.initOwner(save.getScene().getWindow());
        }
        FontSizeManager.getInstance().applyToAlert(alert);
        return resolveUnsavedChanges(alert.showAndWait().orElse(ButtonType.CANCEL).getButtonData());
    }

    boolean resolveUnsavedChanges(ButtonBar.ButtonData choice) {
        if (choice == ButtonBar.ButtonData.YES) {
            return saveSettings(true, false);
        }
        if (choice == ButtonBar.ButtonData.NO) {
            language.setValue((String) savedGeneralValues.get(0));
            ui_font_size.setValue((String) savedGeneralValues.get(1));
            notify_backup.setSelected((Boolean) savedGeneralValues.get(2));
            notify_export_import.setSelected((Boolean) savedGeneralValues.get(3));
            review_qr_before_import.setSelected((Boolean) savedGeneralValues.get(4));
            minimize_to_tray_on_close.setSelected((Boolean) savedGeneralValues.get(5));
            deadline_reminder_days.getValueFactory().setValue(Integer.parseInt((String) savedGeneralValues.get(6)));
            deadline_reminder_days.getEditor().setText((String) savedGeneralValues.get(6));
            updateSaveButton();
            return true;
        }
        return false;
    }

    private boolean commitSpinner(Spinner<Integer> spinner, int min, int max) {
        try {
            int value = Integer.parseInt(spinner.getEditor().getText().trim());
            if (value < min || value > max) throw new NumberFormatException();
            spinner.getValueFactory().setValue(value);
            spinner.getEditor().setText(Integer.toString(value));
            return true;
        } catch (NumberFormatException exception) {
            InAppAlerts.error(save, i18n.getString("settings.validation.error.title"),
                i18n.getString("settings.validation.number.range", min, max));
            spinner.requestFocus();
            return false;
        }
    }
    
    private boolean validateSettings() {
        StringBuilder errors = new StringBuilder();
        
        // Validate backup time format (HH:MM)
        String backupTime = ValidationUtils.sanitize(backup_time.getText());
        if (!backupTime.isEmpty() && !backupTime.matches("^([01]?[0-9]|2[0-3]):[0-5][0-9]$")) {
            errors.append("• ").append(i18n.getString("settings.validation.time.format")).append("\n");
        }
        
        // Validate backup location only when automatic backups are enabled.
        if (auto_backup.isSelected()) {
            String backupLocation = ValidationUtils.sanitize(backup_location.getText());
            if (backupLocation.isEmpty()) {
                errors.append("• ").append(i18n.getString("notification.backup.required")).append("\n");
            } else {
                File backupDir = new File(backupLocation);
                if (!backupDir.exists() || !backupDir.isDirectory()) {
                    errors.append("• ").append(i18n.getString("settings.validation.location.invalid")).append("\n");
                }
            }
        }
        

        
        if (errors.length() > 0) {
            InAppAlerts.error(
                save,
                i18n.getString("settings.validation.error.title"),
                i18n.getString("settings.validation.error.message", errors.toString())
            );
            return false;
        }
        
        return true;
    }
    
    @FXML
    private void handleSave() {
        saveSettings(false, true);
    }

    private boolean saveSettings(boolean generalOnly, boolean showFeedback) {
        if (!commitSpinner(deadline_reminder_days, 1, 30)) return false;
        if (!generalOnly && !commitSpinner(backup_retention, 1, 365)) return false;
        // Validate settings before saving
        if (!generalOnly && !validateSettings()) {
            return false;
        }
        
        try {
            String previousLanguageCode = configService.getValue("general", "language", "DE");
            String selectedLanguage = language.getValue();
            String languageCode = I18nManager.normalizeSupportedAppLanguageCode(selectedLanguage);
            String selectedFontSize = ui_font_size.getValue();
            String fontSizeCode = normalizeFontSizeOption(selectedFontSize);
            String selectedBackupFrequency = backup_frequency.getValue();
            String backupFrequencyCode = (selectedBackupFrequency == null || selectedBackupFrequency.trim().isEmpty())
                ? "DAILY"
                : selectedBackupFrequency.trim();

            // Save General Settings - using FXML IDs as config_key
            configService.saveSettingWithCategory("general", "language", languageCode);
            configService.saveSettingWithCategory("general", "ui_font_size", fontSizeCode);
            configService.saveSettingWithCategory("general", "notify_backup", String.valueOf(notify_backup.isSelected()));
            configService.saveSettingWithCategory("general", "notify_export_import", String.valueOf(notify_export_import.isSelected()));
            configService.saveSettingWithCategory(
                "general",
                "review_qr_before_import",
                String.valueOf(review_qr_before_import.isSelected())
            );
            configService.saveSettingWithCategory("general", "minimize_to_tray_on_close",
                String.valueOf(minimize_to_tray_on_close.isSelected()));
            configService.saveSettingWithCategory("general", "deadline_reminder_days", String.valueOf(deadline_reminder_days.getValue()));
            
            // Save Backup Settings (sanitized)
            if (!generalOnly) {
                configService.saveSettingWithCategory("backup", "auto_backup", String.valueOf(auto_backup.isSelected()));
                configService.saveSettingWithCategory("backup", "backup_frequency", backupFrequencyCode);
                configService.saveSettingWithCategory("backup", "backup_time", ValidationUtils.sanitize(backup_time.getText()));
                configService.saveSettingWithCategory("backup", "backup_location", ValidationUtils.sanitize(backup_location.getText()));
                configService.saveSettingWithCategory("backup", "backup_retention", String.valueOf(backup_retention.getValue()));
            }

            boolean languageChanged = !languageCode.equalsIgnoreCase(previousLanguageCode);
            
            // Save Email Message Templates (used for mailto link body content)
            if (!generalOnly) {
                configService.saveSettingWithCategory("email_and_templates", "thesis_reminder_template", ValidationUtils.sanitize(thesis_reminder_template.getText()));
                configService.saveSettingWithCategory("email_and_templates", "registration_confirmation_template", ValidationUtils.sanitize(registration_confirmation_template.getText()));
                configService.saveSettingWithCategory("email_and_templates", "submission_received_template", ValidationUtils.sanitize(submission_received_template.getText()));
            
            // Restart backup scheduler if settings changed
                BackupSchedulerService.getInstance().restartScheduler();
            }

            i18n.setLocale(I18nManager.localeFromLanguageCode(languageCode));

            if (generalOnly) {
                savedGeneralValues = generalValues();
                updateSaveButton();
            } else {
                rememberSavedValues();
            }
            
            // Refresh font sizes across the application
            FontSizeManager.getInstance().refresh();
            javafx.application.Platform.runLater(() -> {
                try {
                    if (save.getScene() == null) return;
                    javafx.scene.Parent root = save.getScene().getRoot();
                    FontSizeManager.getInstance().applyFontSizes(root);
                } catch (Exception ex) {
                    LogManager.logSystemWarning("Failed to apply font sizes: " + ex.getMessage());
                }
            });
            
            if (showFeedback) InAppAlerts.information(
                save,
                i18n.getString("settings.title"),
                i18n.getString("notification.settings.success")
            );

            if (showFeedback && languageChanged && MainController.getInstance() != null) {
                MainController.getInstance().reloadForLanguageChange();
            }
            return true;
            
        } catch (Exception e) {
            LogManager.logSystemError("Unexpected error", e);
            InAppAlerts.error(
                save,
                i18n.getString("settings.title"),
                i18n.getString("notification.settings.failed", e.getMessage())
            );
            return false;
        }
    }

    private String normalizeFontSizeOption(String value) {
        if (value == null || value.isBlank()) {
            return "OFF";
        }

        String upper = value.trim().toUpperCase();
        switch (upper) {
            case "OFF":
            case "AUS":
                return "OFF";
            case "MEDIUM":
                return "MEDIUM";
            case "LARGE":
                return "LARGE";
            // Legacy values are mapped to the nearest currently supported option.
            case "SMALL":
                return "MEDIUM";
            case "XLARGE":
                return "LARGE";
            default:
                return "OFF";
        }
    }

    @FXML
    private void handleBrowseBackupLocation() {
        DirectoryChooser chooser = new DirectoryChooser();
        chooser.setTitle(i18n.getString("settings.backup.chooser.title"));
        File selectedDir = chooser.showDialog(backup_location.getScene().getWindow());
        if (selectedDir != null) {
            backup_location.setText(selectedDir.getAbsolutePath());
        }
    }
    
    
    // Dropdown Management Methods
    
    @FXML
    private void manageExaminers() {
        app.ui.dialogs.ManageDropdownDialog.show("examiner", i18n.getString("settings.dropdown.examiners"));
    }
    
    @FXML
    private void manageReviewers() {
        app.ui.dialogs.ManageDropdownDialog.show("reviewer", i18n.getString("settings.dropdown.reviewers"));
    }
    
    @FXML
    private void manageLanguages() {
        app.ui.dialogs.ManageDropdownDialog.show("language", i18n.getString("settings.dropdown.languages"));
    }
    
    @FXML
    private void manageDegrees() {
        app.ui.dialogs.ManageDropdownDialog.show("degree", i18n.getString("settings.dropdown.degrees"));
    }
    
    @FXML
    private void manageFieldsOfStudy() {
        app.ui.dialogs.ManageDropdownDialog.show("field_of_study", i18n.getString("settings.dropdown.fieldsOfStudy"));
    }

    @FXML
    private void manageExaminationRegulations() {
        app.ui.dialogs.ManageDropdownDialog.show(
            "examination_regulations",
            i18n.getString("settings.dropdown.examinationRegulations")
        );
    }
    
    @FXML
    private void handleManualBackup() {
        // Validate backup location
        String backupLocation = backup_location.getText();
        if (backupLocation == null || backupLocation.trim().isEmpty()) {
            app.services.DesktopNotificationService.getInstance()
                .notifyImportExport(i18n.getString("notification.backup.title"), "warning", 
                    i18n.getString("notification.backup.required"));
            return;
        }
        
        // Save current backup location if changed
        configService.saveSetting("backup_location", backupLocation);
        
        // Show progress notification
        app.services.DesktopNotificationService.getInstance()
            .notifyImportExport(i18n.getString("notification.backup.title"), "info", 
                i18n.getString("notification.backup.creating"));
        
        // Perform backup in background thread
        new Thread(() -> {
            try {
                BackupSchedulerService.BackupResult result = 
                    BackupSchedulerService.getInstance().performManualBackup();
                
                // Update UI on JavaFX thread
                javafx.application.Platform.runLater(() -> {
                    if (result.isSuccess()) {
                        app.services.DesktopNotificationService.getInstance()
                            .notifyBackup("success", i18n.getString("notification.backup.success", result.getBackupPath()));
                    } else {
                        app.services.DesktopNotificationService.getInstance()
                            .notifyBackup("failed", i18n.getString("notification.backup.failed", result.getErrorMessage()));
                    }
                });
            } catch (Exception e) {
                javafx.application.Platform.runLater(() -> {
                    app.services.DesktopNotificationService.getInstance()
                        .notifyBackup("exception", i18n.getString("notification.backup.exception", e.getMessage()));
                });
            }
        }).start();
    }
    
    // Handle password change
    @FXML
    private void handleChangePassword() {
        currentUser = app.config.SessionManager.getInstance().getCurrentUser();
        if (currentUser == null) {
            showAlert(Alert.AlertType.ERROR, i18n.getString("alert.error.session.title"), 
                     i18n.getString("alert.error.session.header"), 
                     i18n.getString("alert.error.session.message"));
            return;
        }
        
        String currentPassword = current_password.getText();
        String newPassword = new_password.getText();
        String confirmPassword = confirm_new_password.getText();
        
        // Validation (don't sanitize passwords, just check)
        if (currentPassword == null || currentPassword.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, i18n.getString("alert.warning.validation.title"), 
                     i18n.getString("settings.account.password.current.required"), 
                     i18n.getString("settings.account.password.current.required.detail"));
            return;
        }
        
        if (newPassword == null || newPassword.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, i18n.getString("alert.warning.validation.title"), 
                     i18n.getString("settings.account.password.new.required"), 
                     i18n.getString("settings.account.password.new.required.detail"));
            return;
        }
        
        if (newPassword.length() < 6) {
            showAlert(Alert.AlertType.WARNING, i18n.getString("alert.warning.validation.title"), 
                     i18n.getString("settings.account.password.tooshort"), 
                     i18n.getString("settings.account.password.tooshort.detail"));
            return;
        }
        
        if (!newPassword.equals(confirmPassword)) {
            showAlert(Alert.AlertType.WARNING, i18n.getString("alert.warning.validation.title"), 
                     i18n.getString("settings.account.password.nomatch"), 
                     i18n.getString("settings.account.password.nomatch.detail"));
            return;
        }
        
        if (currentPassword.equals(newPassword)) {
            showAlert(Alert.AlertType.WARNING, i18n.getString("alert.warning.validation.title"), 
                     i18n.getString("settings.account.password.same"), 
                     i18n.getString("settings.account.password.same.detail"));
            return;
        }
        
        // Verify current password
        AppUser verifiedUser = userService.authenticate(currentUser.getUsername(), currentPassword);
        if (verifiedUser == null) {
            showAlert(Alert.AlertType.ERROR, i18n.getString("alert.error.auth.title"), 
                     i18n.getString("alert.error.auth.header"), 
                     i18n.getString("settings.account.password.incorrect.current"));
            return;
        }
        
        // Update password and rotate recovery key atomically
        String newRecoveryKey = userService.updatePasswordAndRotateRecoveryKey(currentUser.getId(), newPassword);
        if (newRecoveryKey != null) {
            // Clear fields
            current_password.clear();
            new_password.clear();
            confirm_new_password.clear();

            showOneTimeRecoveryKeyDialog(newRecoveryKey);
        } else {
            showAlert(Alert.AlertType.ERROR, i18n.getString("alert.error.update.title"), 
                     i18n.getString("settings.account.password.update.failed"), 
                     i18n.getString("settings.account.password.update.failed.detail"));
        }
    }

    private void showOneTimeRecoveryKeyDialog(String recoveryKey) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle(i18n.getString("settings.account.password.update.success.title"));
        alert.setHeaderText(i18n.getString("settings.account.recovery.header"));

        Label infoLabel = new Label(i18n.getString("settings.account.recovery.success.message"));
        Label warningLabel = new Label(i18n.getString("settings.account.recovery.warning"));
        warningLabel.setWrapText(true);

        TextField recoveryKeyField = new TextField(recoveryKey);
        recoveryKeyField.setEditable(false);
        recoveryKeyField.setFocusTraversable(false);
        recoveryKeyField.setStyle("-fx-font-family: 'monospace'; -fx-font-size: 14px; -fx-font-weight: bold;");

        VBox content = new VBox(10, infoLabel, recoveryKeyField, warningLabel);
        content.setPrefWidth(520);
        alert.getDialogPane().setContent(content);
        alert.showAndWait();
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
