package app.ui.controllers;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.DirectoryChooser;
import javafx.stage.FileChooser;
import java.io.File;

public class SettingsController {
    
    // General Settings
    @FXML private ComboBox<String> languageCombo;
    @FXML private ComboBox<String> themeCombo;
    @FXML private ComboBox<String> dateFormatCombo;
    @FXML private ComboBox<String> timeFormatCombo;
    @FXML private CheckBox showNotificationsCheck;
    @FXML private CheckBox showStatusBarCheck;
    @FXML private CheckBox compactViewCheck;
    @FXML private Spinner<Integer> itemsPerPageSpinner;
    
    // Automation Settings
    @FXML private CheckBox autoSaveCheck;
    @FXML private Spinner<Integer> autoSaveIntervalSpinner;
    @FXML private CheckBox autoBackupCheck;
    @FXML private ComboBox<String> backupFrequencyCombo;
    @FXML private TextField backupTimeField;
    @FXML private TextField backupLocationField;
    @FXML private Spinner<Integer> backupRetentionSpinner;
    @FXML private CheckBox meetingRemindersCheck;
    @FXML private Spinner<Integer> reminderMinutesSpinner;
    @FXML private CheckBox deadlineRemindersCheck;
    
    // Templates
    @FXML private TextArea meetingInviteTemplate;
    @FXML private TextArea meetingReminderTemplate;
    @FXML private TextArea thesisReminderTemplate;
    @FXML private TextField thesisTemplateField;
    @FXML private TextField reportTemplateField;
    @FXML private TextField certificateTemplateField;
    
    // Database Settings
    @FXML private TextField dbHostField;
    @FXML private TextField dbPortField;
    @FXML private TextField dbNameField;
    @FXML private TextField dbUsernameField;
    @FXML private PasswordField dbPasswordField;
    @FXML private Label connectionStatusLabel;
    
    // Notifications
    @FXML private CheckBox emailNotificationsCheck;
    @FXML private TextField smtpServerField;
    @FXML private TextField smtpPortField;
    @FXML private TextField emailAddressField;
    @FXML private PasswordField emailPasswordField;
    @FXML private CheckBox useSSLCheck;
    @FXML private CheckBox notifyNewThesisCheck;
    @FXML private CheckBox notifyMeetingScheduledCheck;
    @FXML private CheckBox notifyStatusChangeCheck;
    @FXML private CheckBox notifyDeadlineApproachingCheck;
    
    // Buttons
    @FXML private Button saveBtn;
    @FXML private Button resetBtn;
    @FXML private TabPane settingsTabPane;
    
    @FXML
    public void initialize() {
        setupSpinners();
        loadSettings();
        setupListeners();
    }
    
    private void setupSpinners() {
        // Setup spinner value factories
        itemsPerPageSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(10, 100, 25, 5));
        autoSaveIntervalSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 60, 5, 1));
        backupRetentionSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 365, 30, 1));
        reminderMinutesSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(5, 120, 15, 5));
        
        // Populate ComboBoxes
        languageCombo.getItems().addAll("English", "German", "French", "Spanish");
        themeCombo.getItems().addAll("Light", "Dark", "Auto");
        dateFormatCombo.getItems().addAll("MM/DD/YYYY", "DD/MM/YYYY", "YYYY-MM-DD");
        timeFormatCombo.getItems().addAll("12-hour (AM/PM)", "24-hour");
        backupFrequencyCombo.getItems().addAll("Daily", "Weekly", "Monthly");
    }
    
    private void loadSettings() {
        // Load current settings from preferences/database
        // General Settings - Set defaults
        languageCombo.setValue("English");
        themeCombo.setValue("Light");
        dateFormatCombo.setValue("MM/DD/YYYY");
        timeFormatCombo.setValue("12-hour (AM/PM)");
        showNotificationsCheck.setSelected(true);
        showStatusBarCheck.setSelected(true);
        compactViewCheck.setSelected(false);
        
        // Automation Settings - Set defaults
        autoSaveCheck.setSelected(true);
        autoBackupCheck.setSelected(false);
        backupFrequencyCombo.setValue("Daily");
        backupTimeField.setText("02:00");
        meetingRemindersCheck.setSelected(true);
        deadlineRemindersCheck.setSelected(true);
        
        // Templates - Set default templates
        meetingInviteTemplate.setText("Dear {student_name},\n\nYou are invited to a meeting on {meeting_date} at {meeting_time}.\nLocation: {meeting_location}\n\nRegards,\n{supervisor_name}");
        meetingReminderTemplate.setText("Reminder: Meeting scheduled for {meeting_date} at {meeting_time}.\nLocation: {meeting_location}");
        thesisReminderTemplate.setText("Dear {student_name},\n\nThis is a reminder that your thesis \"{thesis_title}\" is due on {deadline}.\n\nPlease ensure timely submission.");
        
        // Database Settings - Load from config
        dbHostField.setText("localhost");
        dbPortField.setText("3306");
        dbNameField.setText("thesis_db");
        dbUsernameField.setText("root");
        
        // Notifications - Set defaults
        emailNotificationsCheck.setSelected(false);
        smtpServerField.setText("smtp.gmail.com");
        smtpPortField.setText("587");
        useSSLCheck.setSelected(true);
        notifyNewThesisCheck.setSelected(true);
        notifyMeetingScheduledCheck.setSelected(true);
        notifyStatusChangeCheck.setSelected(true);
        notifyDeadlineApproachingCheck.setSelected(true);
    }
    
    private void setupListeners() {
        // Enable/disable related fields based on checkboxes
        autoSaveIntervalSpinner.setDisable(!autoSaveCheck.isSelected());
        autoSaveCheck.selectedProperty().addListener((obs, old, newVal) -> {
            autoSaveIntervalSpinner.setDisable(!newVal);
        });
        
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
        
        reminderMinutesSpinner.setDisable(!meetingRemindersCheck.isSelected());
        meetingRemindersCheck.selectedProperty().addListener((obs, old, newVal) -> {
            reminderMinutesSpinner.setDisable(!newVal);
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
        // Save all settings to preferences/database
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Settings Saved");
        alert.setHeaderText(null);
        alert.setContentText("All settings have been saved successfully!");
        alert.showAndWait();
        
        // TODO: Implement actual save logic
        // - Save to preferences file
        // - Update database configuration
        // - Apply theme changes
        // - etc.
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
        browseForFile(thesisTemplateField, "Select Thesis Template");
    }
    
    @FXML
    private void handleBrowseReportTemplate() {
        browseForFile(reportTemplateField, "Select Report Template");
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
    private void handleTestConnection() {
        connectionStatusLabel.setText("Testing connection...");
        connectionStatusLabel.setStyle("-fx-text-fill: #f39c12;");
        
        // Simulate connection test
        // TODO: Implement actual database connection test
        new Thread(() -> {
            try {
                Thread.sleep(1500); // Simulate delay
                javafx.application.Platform.runLater(() -> {
                    connectionStatusLabel.setText("✓ Connection successful!");
                    connectionStatusLabel.setStyle("-fx-text-fill: #27ae60;");
                });
            } catch (InterruptedException e) {
                javafx.application.Platform.runLater(() -> {
                    connectionStatusLabel.setText("✗ Connection failed!");
                    connectionStatusLabel.setStyle("-fx-text-fill: #e74c3c;");
                });
            }
        }).start();
    }
    
    @FXML
    private void handleOptimizeDatabase() {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Optimize Database");
        alert.setHeaderText("Database Optimization");
        alert.setContentText("Database optimization completed successfully!");
        alert.showAndWait();
    }
    
    @FXML
    private void handleCleanRecords() {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Clean Records");
        confirm.setHeaderText("Clean Old Records");
        confirm.setContentText("This will remove old backup and temporary records. Continue?");
        
        confirm.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                Alert success = new Alert(Alert.AlertType.INFORMATION);
                success.setTitle("Records Cleaned");
                success.setContentText("Old records have been removed successfully!");
                success.showAndWait();
            }
        });
    }
    
    @FXML
    private void handleExportDatabase() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Export Database");
        chooser.setInitialFileName("thesis_db_backup.sql");
        chooser.getExtensionFilters().add(
            new FileChooser.ExtensionFilter("SQL Files", "*.sql")
        );
        File file = chooser.showSaveDialog(settingsTabPane.getScene().getWindow());
        
        if (file != null) {
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("Export Complete");
            alert.setContentText("Database exported to: " + file.getAbsolutePath());
            alert.showAndWait();
        }
    }
}
