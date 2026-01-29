package app.ui.controllers;

import app.services.CsvImportExportService;
import app.ui.FontSizeManager;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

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
    @FXML private ToggleGroup duplicateHandlingGroup;
    @FXML private ProgressBar progressBar;
    @FXML private TextArea logArea;
    @FXML private Label statusLabel;

    private CsvImportExportService csvService;

    @FXML
    public void initialize() {
        csvService = new CsvImportExportService();
        logArea.setText("Import/Export operations will be logged here.\n");
        statusLabel.setText("Ready");
        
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
                    .notifyImportExport("Export", "warning", 
                        "Please select both start and end dates for the date range export.");
                return;
            }
            
            if (fromDate.isAfter(toDate)) {
                app.services.DesktopNotificationService.getInstance()
                    .notifyImportExport("Export", "warning", 
                        "Start date must be before or equal to end date.");
                return;
            }
        }
        
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Export Data to CSV");
        chooser.getExtensionFilters().add(
            new FileChooser.ExtensionFilter("CSV Files", "*.csv")
        );
        chooser.setInitialFileName("thesis_data_export.csv");

        Stage stage = (Stage) logArea.getScene().getWindow();
        File file = chooser.showSaveDialog(stage);

        if (file != null) {
            progressBar.setVisible(true);
            statusLabel.setText("Exporting...");

            boolean useAllData = exportAllRadio.isSelected();
            LocalDate fromDate = fromDatePicker.getValue();
            LocalDate toDate = toDatePicker.getValue();

            // Run in background thread
            new Thread(() -> {
                try {
                    if (useAllData) {
                        csvService.exportCombinedToCSV(file);
                        Platform.runLater(() -> {
                            logArea.appendText("Export completed successfully (All data) to: " + file.getAbsolutePath() + "\n");
                            statusLabel.setText("Export completed");
                            progressBar.setVisible(false);
                            app.services.DesktopNotificationService.getInstance().notifyImportExport(
                                "Export", "successful", "All data exported to: " + file.getName());
                        });
                    } else {
                        // Convert LocalDate to Instant (start of day for fromDate, end of day for toDate)
                        Instant fromInstant = fromDate.atStartOfDay(ZoneId.systemDefault()).toInstant();
                        Instant toInstant = toDate.atTime(23, 59, 59).atZone(ZoneId.systemDefault()).toInstant();
                        
                        csvService.exportCombinedToCSV(file, fromInstant, toInstant);
                        Platform.runLater(() -> {
                            logArea.appendText("Export completed successfully (Date range: " + fromDate + " to " + toDate + 
                                             ") to: " + file.getAbsolutePath() + "\n");
                            statusLabel.setText("Export completed");
                            progressBar.setVisible(false);
                            app.services.DesktopNotificationService.getInstance().notifyImportExport(
                                "Export", "successful", "Data exported (" + fromDate + " to " + toDate + ") to: " + file.getName());
                        });
                    }
                } catch (IOException e) {
                    Platform.runLater(() -> {
                        logArea.appendText("Export failed: " + e.getMessage() + "\n");
                        statusLabel.setText("Export failed");
                        progressBar.setVisible(false);
                        app.services.DesktopNotificationService.getInstance().notifyImportExport(
                            "Export", "failed", "Export failed: " + e.getMessage());
                    });
                }
            }).start();
        }
    }

    @FXML
    private void handleImport() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Import Data from CSV");
        chooser.getExtensionFilters().add(
            new FileChooser.ExtensionFilter("CSV Files", "*.csv")
        );

        Stage stage = (Stage) logArea.getScene().getWindow();
        File file = chooser.showOpenDialog(stage);

        if (file != null) {
            boolean skipDuplicates = skipDuplicatesRadio.isSelected();
            // updateExistingRadio means we DON'T skip duplicates, we update them

            progressBar.setVisible(true);
            statusLabel.setText("Importing...");

            // Run in background thread
            new Thread(() -> {
                try {
                    CsvImportExportService.ImportResult result = csvService.importCombinedFromCSV(file, skipDuplicates);
                    Platform.runLater(() -> {
                        logArea.appendText("Import completed:\n");
                        logArea.appendText("Imported: " + result.getTotalImported() + "\n");
                        logArea.appendText("Updated: " + result.getTotalUpdated() + "\n");
                        logArea.appendText("Skipped: " + result.getTotalSkipped() + "\n");
                        if (result.hasErrors()) {
                            logArea.appendText("Errors: " + result.getTotalErrors() + "\n");
                            for (String error : result.getErrors()) {
                                logArea.appendText("  " + error + "\n");
                            }
                        }
                        statusLabel.setText(result.isSuccess() ? "Import completed" : "Import completed with errors");
                        progressBar.setVisible(false);
                        
                        // Desktop notification
                        String details = String.format("Imported: %d, Updated: %d, Skipped: %d, Errors: %d",
                            result.getTotalImported(), result.getTotalUpdated(), 
                            result.getTotalSkipped(), result.getTotalErrors());
                        String status = result.hasErrors() ? "exception" : "successful";
                        app.services.DesktopNotificationService.getInstance().notifyImportExport(
                            "Import", status, details);
                        
                        // Refresh both grids to show imported data
                        StudentGridController studentController = StudentGridController.getInstance();
                        if (studentController != null) {
                            studentController.refreshData();
                        }
                        ThesisGridController thesisController = ThesisGridController.getInstance();
                        if (thesisController != null) {
                            thesisController.refreshData();
                        }
                    });
                } catch (IOException e) {
                    Platform.runLater(() -> {
                        logArea.appendText("Import failed: " + e.getMessage() + "\n");
                        statusLabel.setText("Import failed");
                        progressBar.setVisible(false);
                        app.services.DesktopNotificationService.getInstance().notifyImportExport(
                            "Import", "failed", "Import failed: " + e.getMessage());
                    });
                }
            }).start();
        }
    }

    @FXML
    private void handleClearLog() {
        logArea.setText("");
        statusLabel.setText("Log cleared");
    }
}
