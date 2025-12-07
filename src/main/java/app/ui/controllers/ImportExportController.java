package app.ui.controllers;

import app.services.CsvImportExportService;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;

public class ImportExportController {
    
    @FXML private CheckBox skipDuplicatesCheck;
    @FXML private CheckBox updateExistingCheck;
    
    @FXML private TextArea logArea;
    @FXML private Label statusLabel;
    
    @FXML private ProgressBar progressBar;
    
    private final CsvImportExportService csvService;
    
    public ImportExportController() {
        this.csvService = new CsvImportExportService();
    }
    
    @FXML
    private void initialize() {
        // Link checkboxes
        skipDuplicatesCheck.selectedProperty().addListener((obs, old, newVal) -> {
            if (newVal) {
                updateExistingCheck.setSelected(false);
            }
        });
        
        updateExistingCheck.selectedProperty().addListener((obs, old, newVal) -> {
            if (newVal) {
                skipDuplicatesCheck.setSelected(false);
            }
        });
        
        progressBar.setVisible(false);
    }
    
    @FXML
    private void handleExport() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Export to CSV");
        fileChooser.getExtensionFilters().add(
            new FileChooser.ExtensionFilter("CSV Files", "*.csv")
        );
        
        fileChooser.setInitialFileName("thesis_data_export.csv");
        
        File file = fileChooser.showSaveDialog(getStage());
        
        if (file != null) {
            progressBar.setVisible(true);
            progressBar.setProgress(-1); // Indeterminate
            logArea.clear();
            
            try {
                csvService.exportCombinedToCSV(file);
                logArea.appendText("✓ Data exported successfully to: " + file.getAbsolutePath() + "\n");
                statusLabel.setText("Export completed successfully");
                statusLabel.setStyle("-fx-text-fill: green;");
                
                Alert alert = new Alert(Alert.AlertType.INFORMATION);
                alert.setTitle("Export Successful");
                alert.setHeaderText(null);
                alert.setContentText("Data exported successfully to:\n" + file.getAbsolutePath());
                alert.showAndWait();
                
            } catch (Exception e) {
                logArea.appendText("✗ Export failed: " + e.getMessage() + "\n");
                statusLabel.setText("Export failed");
                statusLabel.setStyle("-fx-text-fill: red;");
                
                Alert alert = new Alert(Alert.AlertType.ERROR);
                alert.setTitle("Export Error");
                alert.setHeaderText("Failed to export data");
                alert.setContentText(e.getMessage());
                alert.showAndWait();
            } finally {
                progressBar.setVisible(false);
            }
        }
    }
    
    @FXML
    private void handleImport() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Import from CSV");
        fileChooser.getExtensionFilters().add(
            new FileChooser.ExtensionFilter("CSV Files", "*.csv")
        );
        
        File file = fileChooser.showOpenDialog(getStage());
        
        if (file != null) {
            // Confirm import
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
            confirm.setTitle("Confirm Import");
            confirm.setHeaderText("Import data from CSV");
            confirm.setContentText("This will import data from:\n" + file.getName() + "\n\n" +
                (skipDuplicatesCheck.isSelected() ? "Duplicates will be skipped." :
                 updateExistingCheck.isSelected() ? "Existing records will be updated." :
                 "Duplicates will cause errors.") + "\n\nContinue?");
            
            confirm.showAndWait().ifPresent(response -> {
                if (response == ButtonType.OK) {
                    performImport(file);
                }
            });
        }
    }
    
    private void performImport(File file) {
        progressBar.setVisible(true);
        progressBar.setProgress(-1);
        logArea.clear();
        
        boolean skipDuplicates = skipDuplicatesCheck.isSelected() || !updateExistingCheck.isSelected();
        
        try {
            logArea.appendText("Importing data from: " + file.getName() + "\n\n");
            CsvImportExportService.ImportResult result = csvService.importCombinedFromCSV(file, skipDuplicates);
            
            // Display results
            logArea.appendText("=== Import Results ===\n");
            logArea.appendText(String.format("✓ Imported: %d\n", result.getTotalImported()));
            logArea.appendText(String.format("↻ Updated: %d\n", result.getTotalUpdated()));
            logArea.appendText(String.format("⊘ Skipped: %d\n", result.getTotalSkipped()));
            logArea.appendText(String.format("✗ Errors: %d\n\n", result.getTotalErrors()));
            
            if (!result.getImported().isEmpty()) {
                logArea.appendText("=== Imported ===\n");
                result.getImported().forEach(msg -> logArea.appendText(msg + "\n"));
                logArea.appendText("\n");
            }
            
            if (!result.getUpdated().isEmpty()) {
                logArea.appendText("=== Updated ===\n");
                result.getUpdated().forEach(msg -> logArea.appendText(msg + "\n"));
                logArea.appendText("\n");
            }
            
            if (!result.getSkipped().isEmpty()) {
                logArea.appendText("=== Skipped ===\n");
                result.getSkipped().forEach(msg -> logArea.appendText(msg + "\n"));
                logArea.appendText("\n");
            }
            
            if (!result.getErrors().isEmpty()) {
                logArea.appendText("=== Errors ===\n");
                result.getErrors().forEach(msg -> logArea.appendText(msg + "\n"));
                logArea.appendText("\n");
            }
            
            if (result.isSuccess()) {
                statusLabel.setText("Import completed successfully");
                statusLabel.setStyle("-fx-text-fill: green;");
                
                Alert alert = new Alert(Alert.AlertType.INFORMATION);
                alert.setTitle("Import Successful");
                alert.setHeaderText("Import completed");
                alert.setContentText(String.format(
                    "Imported: %d\nUpdated: %d\nSkipped: %d\nErrors: %d",
                    result.getTotalImported(),
                    result.getTotalUpdated(),
                    result.getTotalSkipped(),
                    result.getTotalErrors()
                ));
                alert.showAndWait();
            } else if (result.hasErrors()) {
                statusLabel.setText("Import completed with errors");
                statusLabel.setStyle("-fx-text-fill: orange;");
                
                Alert alert = new Alert(Alert.AlertType.WARNING);
                alert.setTitle("Import Completed with Errors");
                alert.setHeaderText("Import finished with some errors");
                alert.setContentText(String.format(
                    "Imported: %d\nUpdated: %d\nSkipped: %d\nErrors: %d\n\nCheck the log for details.",
                    result.getTotalImported(),
                    result.getTotalUpdated(),
                    result.getTotalSkipped(),
                    result.getTotalErrors()
                ));
                alert.showAndWait();
            }
            
        } catch (Exception e) {
            logArea.appendText("✗ Import failed: " + e.getMessage() + "\n");
            statusLabel.setText("Import failed");
            statusLabel.setStyle("-fx-text-fill: red;");
            
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Import Error");
            alert.setHeaderText("Failed to import data");
            alert.setContentText(e.getMessage());
            alert.showAndWait();
        } finally {
            progressBar.setVisible(false);
        }
    }
    
    @FXML
    private void handleClearLog() {
        logArea.clear();
        statusLabel.setText("");
    }
    
    private Stage getStage() {
        return (Stage) logArea.getScene().getWindow();
    }
}
