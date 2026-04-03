package app.ui.controllers;

import app.services.CsvImportExportService;
import app.ui.FontSizeManager;
import app.ui.StageIconHelper;
import app.utils.I18nManager;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

import java.io.File;
import java.io.IOException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

public class ImportExportController {

    @FXML private RadioButton exportAllRadio;
    @FXML private RadioButton exportDateRangeRadio;
    @FXML private ToggleGroup exportRangeGroup;
    @FXML private VBox dateRangeBox;
    @FXML private DatePicker fromDatePicker;
    @FXML private DatePicker toDatePicker;
    
    @FXML private RadioButton skipDuplicatesRadio;
    @FXML private RadioButton updateExistingRadio;
    @FXML private RadioButton generateReportRadio;
    @FXML private ToggleGroup duplicateHandlingGroup;
    @FXML private ProgressBar progressBar;
    @FXML private TextArea logArea;
    @FXML private Label statusLabel;

    private CsvImportExportService csvService;
    private I18nManager i18n;
    
    // Progress dialog components
    private Stage progressDialog;
    private ProgressBar operationProgressBar;
    private Label progressPercentLabel;
    private Label progressStatusLabel;

    @FXML
    public void initialize() {
        csvService = new CsvImportExportService();
        i18n = I18nManager.getInstance();
        logArea.setText(i18n.getString("importexport.log.initial"));
        statusLabel.setText(i18n.getString("importexport.status.ready"));
        
        // Set up listener for radio button changes
        exportRangeGroup.selectedToggleProperty().addListener((obs, oldToggle, newToggle) -> {
            if (newToggle == exportDateRangeRadio) {
                dateRangeBox.setDisable(false);
            } else {
                dateRangeBox.setDisable(true);
            }
        });
        
        // Apply font sizes
        Platform.runLater(() -> {
            try {
                javafx.scene.Parent root = logArea.getScene().getRoot();
                FontSizeManager.getInstance().applyFontSizes(root);
            } catch (Exception e) {
                // Scene might not be ready yet, ignore
            }
        });
        
        // Set default date range to current month
        LocalDate now = LocalDate.now();
        fromDatePicker.setValue(now.withDayOfMonth(1));
        toDatePicker.setValue(now);
    }

    @FXML
    private void handleExport() {
        // Validate date range if selected
        if (exportDateRangeRadio.isSelected()) {
            LocalDate fromDate = fromDatePicker.getValue();
            LocalDate toDate = toDatePicker.getValue();
            
            if (fromDate == null || toDate == null) {
                app.services.DesktopNotificationService.getInstance()
                    .notifyImportExport(i18n.getString("dashboard.export.notification.title"), "warning", 
                        i18n.getString("importexport.validation.daterange.empty"));
                return;
            }
            
            if (fromDate.isAfter(toDate)) {
                app.services.DesktopNotificationService.getInstance()
                    .notifyImportExport(i18n.getString("dashboard.export.notification.title"), "warning", 
                        i18n.getString("importexport.validation.daterange.invalid"));
                return;
            }
        }
        
        FileChooser chooser = new FileChooser();
        chooser.setTitle(i18n.getString("importexport.chooser.export.title"));
        chooser.getExtensionFilters().add(
            new FileChooser.ExtensionFilter(i18n.getString("importexport.chooser.csv.description"), "*.csv")
        );
        chooser.setInitialFileName(i18n.getString("importexport.chooser.csv.defaultname"));

        Stage stage = (Stage) logArea.getScene().getWindow();
        File file = chooser.showSaveDialog(stage);

        if (file != null) {
            // Show progress overlay and freeze UI
            showProgressDialog(i18n.getString("importexport.progress.export.title"));
            progressBar.setVisible(true);
            statusLabel.setText(i18n.getString("importexport.status.exporting"));

            boolean useAllData = exportAllRadio.isSelected();
            LocalDate fromDate = fromDatePicker.getValue();
            LocalDate toDate = toDatePicker.getValue();

            // Run in background thread
            new Thread(() -> {
                try {
                    if (useAllData) {
                        csvService.exportCombinedToCSV(file, null, null, percentage -> {
                            updateProgress(percentage, i18n.getString("importexport.progress.export.status"));
                        });
                        Platform.runLater(() -> {
                            hideProgressDialog();
                            logArea.appendText(i18n.getString("importexport.log.export.completed", file.getName()) + "\n");
                            statusLabel.setText(i18n.getString("importexport.status.completed"));
                            progressBar.setVisible(false);
                            app.services.DesktopNotificationService.getInstance().notifyImportExport(
                                i18n.getString("dashboard.export.notification.title"), 
                                i18n.getString("dashboard.export.notification.status.success"), 
                                i18n.getString("importexport.log.export.completed", file.getName()));
                        });
                    } else {
                        // Convert LocalDate to Instant (start of day for fromDate, end of day for toDate)
                        Instant fromInstant = fromDate.atStartOfDay(ZoneId.systemDefault()).toInstant();
                        Instant toInstant = toDate.atTime(23, 59, 59).atZone(ZoneId.systemDefault()).toInstant();
                        
                        csvService.exportCombinedToCSV(file, fromInstant, toInstant, percentage -> {
                            updateProgress(percentage, i18n.getString("importexport.progress.export.status"));
                        });
                        Platform.runLater(() -> {
                            hideProgressDialog();
                            logArea.appendText(i18n.getString("importexport.log.export.completed.range", fromDate, toDate, file.getName()) + "\n");
                            statusLabel.setText(i18n.getString("importexport.status.completed"));
                            progressBar.setVisible(false);
                            app.services.DesktopNotificationService.getInstance().notifyImportExport(
                                i18n.getString("dashboard.export.notification.title"), 
                                i18n.getString("dashboard.export.notification.status.success"), 
                                i18n.getString("dashboard.export.notification.success", fromDate, toDate, file.getName()));
                        });
                    }
                } catch (IOException e) {
                    Platform.runLater(() -> {
                        hideProgressDialog();
                        logArea.appendText(i18n.getString("importexport.log.export.failed", e.getMessage()) + "\n");
                        statusLabel.setText(i18n.getString("importexport.status.completed"));
                        progressBar.setVisible(false);
                        app.services.DesktopNotificationService.getInstance().notifyImportExport(
                            i18n.getString("dashboard.export.notification.title"), 
                            i18n.getString("dashboard.export.notification.status.failed"), 
                            i18n.getString("dashboard.export.notification.failed", e.getMessage()));
                    });
                }
            }).start();
        }
    }

    @FXML
    private void handleImport() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle(i18n.getString("importexport.chooser.import.title"));
        chooser.getExtensionFilters().add(
            new FileChooser.ExtensionFilter(i18n.getString("importexport.chooser.csv.description"), "*.csv")
        );

        Stage stage = (Stage) logArea.getScene().getWindow();
        File file = chooser.showOpenDialog(stage);

        if (file != null) {
            boolean skipDuplicates = skipDuplicatesRadio.isSelected();
            boolean generateReport = generateReportRadio.isSelected();
            // updateExistingRadio means we DON'T skip duplicates, we update them

            // Show progress overlay and freeze UI
            showProgressDialog(i18n.getString("importexport.progress.import.title"));
            progressBar.setVisible(true);
            statusLabel.setText(i18n.getString("importexport.status.importing"));

            // Run in background thread
            new Thread(() -> {
                try {
                    CsvImportExportService.ImportResult result = csvService.importCombinedFromCSV(file, skipDuplicates, generateReport, percentage -> {
                        String status;
                        if (percentage <= 10) {
                            status = i18n.getString("importexport.progress.import.parsing");
                        } else if (percentage < 95) {
                            status = i18n.getString("importexport.progress.import.processing");
                        } else {
                            status = i18n.getString("importexport.progress.import.finalizing");
                        }
                        updateProgress(percentage, status);
                    });
                    Platform.runLater(() -> {
                        hideProgressDialog();
                        logArea.appendText(i18n.getString("importexport.log.import.completed") + "\n");
                        logArea.appendText(i18n.getString("importexport.log.import.imported", result.getTotalImported()) + "\n");
                        logArea.appendText(i18n.getString("importexport.log.import.updated", result.getTotalUpdated()) + "\n");
                        logArea.appendText(i18n.getString("importexport.log.import.skipped", result.getTotalSkipped()) + "\n");
                        if (result.getTotalReported() > 0) {
                            logArea.appendText(i18n.getString("importexport.log.import.duplicates", result.getTotalReported()) + "\n");
                            if (result.getReportFilePath() != null) {
                                logArea.appendText(i18n.getString("importexport.log.import.report", result.getReportFilePath()) + "\n");
                            }
                        }
                        if (result.hasErrors()) {
                            logArea.appendText(i18n.getString("importexport.log.import.errors", result.getTotalErrors()) + "\n");
                            for (String error : result.getErrors()) {
                                logArea.appendText("  " + error + "\n");
                            }
                        }
                        statusLabel.setText(result.isSuccess() ? 
                            i18n.getString("importexport.status.completed") : 
                            i18n.getString("importexport.status.completed.errors"));
                        progressBar.setVisible(false);
                        
                        // Desktop notification
                        String details;
                        String status;
                        if (result.getTotalReported() > 0 && result.getReportFilePath() != null) {
                            // Report mode - show report file information
                            details = i18n.getString("importexport.notify.import.report",
                                result.getTotalReported(), result.getTotalImported(),
                                new File(result.getReportFilePath()).getName());
                            status = result.hasErrors() ? "exception" : "successful";
                        } else if (result.getTotalReported() > 0) {
                            // Report mode without file
                            details = i18n.getString("importexport.notify.import.stats.report",
                                result.getTotalImported(), result.getTotalUpdated(),
                                result.getTotalSkipped(), result.getTotalReported(), result.getTotalErrors());
                            status = result.hasErrors() ? "exception" : "successful";
                        } else {
                            // Normal import/update mode
                            details = i18n.getString("importexport.notify.import.stats",
                                result.getTotalImported(), result.getTotalUpdated(),
                                result.getTotalSkipped(), result.getTotalErrors());
                            status = result.hasErrors() ? "exception" : "successful";
                        }
                        app.services.DesktopNotificationService.getInstance().notifyImportExport(
                            i18n.getString("importexport.operation.import"), status, details);
                        
                        // Refresh thesis grid to show imported data (student grid no longer exists)
                        ThesisGridController thesisController = ThesisGridController.getInstance();
                        if (thesisController != null) {
                            thesisController.refreshData();
                        }
                    });
                } catch (IOException e) {
                    Platform.runLater(() -> {
                        hideProgressDialog();
                        logArea.appendText(i18n.getString("importexport.log.import.failed", e.getMessage()) + "\n");
                        statusLabel.setText(i18n.getString("importexport.status.import.failed"));
                        progressBar.setVisible(false);
                        app.services.DesktopNotificationService.getInstance().notifyImportExport(
                            i18n.getString("importexport.operation.import"), "failed",
                            i18n.getString("importexport.log.import.failed", e.getMessage()));
                    });
                }
            }).start();
        }
    }

    @FXML
    private void handleClearLog() {
        logArea.setText("");
        statusLabel.setText(i18n.getString("importexport.status.logcleared"));
    }
    
    /**
     * Show progress dialog and freeze the UI
     */
    private void showProgressDialog(String operationTitle) {
        Platform.runLater(() -> {
            if (progressDialog == null) {
                // Create progress dialog
                progressDialog = new Stage();
                progressDialog.initModality(Modality.APPLICATION_MODAL);
                progressDialog.initStyle(StageStyle.UNDECORATED);
                progressDialog.initOwner(logArea.getScene().getWindow());
                StageIconHelper.applyAppIcon(progressDialog);
                
                // Create content
                VBox dialogContent = new VBox(15);
                dialogContent.setAlignment(Pos.CENTER);
                dialogContent.setStyle("-fx-background-color: white; -fx-padding: 40; -fx-background-radius: 10;");
                
                // Drop shadow effect
                DropShadow shadow = new DropShadow();
                shadow.setColor(Color.rgb(0, 0, 0, 0.3));
                shadow.setRadius(10);
                dialogContent.setEffect(shadow);
                
                // Title
                Label titleLabel = new Label(operationTitle);
                titleLabel.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");
                
                // Progress bar
                operationProgressBar = new ProgressBar(0);
                operationProgressBar.setPrefWidth(400);
                operationProgressBar.setMinHeight(25);
                operationProgressBar.setStyle("-fx-accent: #2196F3;");
                
                // Percentage label
                progressPercentLabel = new Label("0%");
                progressPercentLabel.setStyle("-fx-font-size: 26px; -fx-font-weight: bold; -fx-text-fill: #2196F3;");
                
                // Status label
                progressStatusLabel = new Label(i18n.getString("importexport.progress.initializing"));
                progressStatusLabel.setStyle("-fx-font-size: 15px; -fx-text-fill: #666;");
                progressStatusLabel.setMaxWidth(400);
                progressStatusLabel.setWrapText(true);
                progressStatusLabel.setAlignment(Pos.CENTER);
                
                dialogContent.getChildren().addAll(titleLabel, operationProgressBar, progressPercentLabel, progressStatusLabel);
                
                // Wrap in StackPane for centering
                StackPane root = new StackPane(dialogContent);
                root.setStyle("-fx-background-color: rgba(0, 0, 0, 0.7);");
                root.setPrefSize(600, 300);
                
                javafx.scene.Scene scene = new javafx.scene.Scene(root);
                scene.setFill(Color.TRANSPARENT);
                progressDialog.setScene(scene);
            }
            
            progressDialog.show();
        });
    }
    
    /**
     * Hide progress dialog and unfreeze the UI
     */
    private void hideProgressDialog() {
        Platform.runLater(() -> {
            if (progressDialog != null) {
                progressDialog.close();
            }
        });
    }
    
    /**
     * Update progress dialog with current percentage
     */
    private void updateProgress(double percentage, String statusMessage) {
        Platform.runLater(() -> {
            if (operationProgressBar != null) {
                operationProgressBar.setProgress(percentage / 100.0);
                progressPercentLabel.setText(String.format("%.0f%%", percentage));
            }
            if (statusMessage != null && progressStatusLabel != null) {
                progressStatusLabel.setText(statusMessage);
            }
        });
    }
}
