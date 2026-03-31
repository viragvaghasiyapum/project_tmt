package app.ui.dialogs;

import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.scene.layout.HBox;
import app.ui.FontSizeManager;

import java.util.Map;
import java.util.LinkedHashMap;

public class ScannedDataDialog extends Dialog<Boolean> {
    
    private String rawData;
    private Map<String, String> parsedData;
    
    public ScannedDataDialog(String scannedData) {
        this.rawData = scannedData;
        this.parsedData = parseCSVData(scannedData);
        
        setTitle("QR Code Scanned");
        setHeaderText("Scanned Data");
        
        DialogPane dialogPane = getDialogPane();
        dialogPane.getButtonTypes().addAll(
            new ButtonType("Save to Database", ButtonBar.ButtonData.OK_DONE),
            new ButtonType("Copy Data", ButtonBar.ButtonData.APPLY),
            ButtonType.CLOSE
        );
        dialogPane.setPrefWidth(600);
        
        ScrollPane scrollPane = new ScrollPane();
        scrollPane.setFitToWidth(true);
        scrollPane.setPrefHeight(500);
        
        VBox content = createContent();
        scrollPane.setContent(content);
        dialogPane.setContent(scrollPane);
        
        // Apply font sizes
        FontSizeManager.getInstance().applyFontSizes(content);
        
        // Handle button actions
        Button copyButton = (Button) dialogPane.lookupButton(dialogPane.getButtonTypes().get(1));
        copyButton.setOnAction(e -> copyToClipboard());
        
        setResultConverter(dialogButton -> {
            if (dialogButton.getButtonData() == ButtonBar.ButtonData.OK_DONE) {
                return true; // Save to database
            }
            return false;
        });
    }
    
    private VBox createContent() {
        VBox vbox = new VBox(15);
        vbox.setPadding(new Insets(20));
        
        // Raw data section
        Label rawLabel = new Label("Raw Data:");
        rawLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 13px;");
        
        TextArea rawDataArea = new TextArea(rawData);
        rawDataArea.setEditable(false);
        rawDataArea.setWrapText(true);
        rawDataArea.setPrefRowCount(3);
        rawDataArea.setStyle("-fx-font-family: monospace; -fx-font-size: 11px;");
        
        // Parsed data section
        Label parsedLabel = new Label("Parsed Fields:");
        parsedLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 13px; -fx-padding: 10 0 0 0;");
        
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(8);
        grid.setPadding(new Insets(10, 0, 0, 0));
        
        int row = 0;
        for (Map.Entry<String, String> entry : parsedData.entrySet()) {
            Label keyLabel = new Label(entry.getKey() + ":");
            keyLabel.setStyle("-fx-font-weight: bold; -fx-min-width: 150px;");
            
            TextField valueField = new TextField(entry.getValue());
            valueField.setEditable(true);
            valueField.setPrefWidth(350);
            
            grid.add(keyLabel, 0, row);
            grid.add(valueField, 1, row);
            row++;
        }
        
        // If no parsed data, show message
        if (parsedData.isEmpty()) {
            Label noDataLabel = new Label("Unable to parse data into fields. Using raw format.");
            noDataLabel.setStyle("-fx-text-fill: #e67e22;");
            grid.add(noDataLabel, 0, 0, 2, 1);
        }
        
        // Data info
        HBox infoBox = new HBox(10);
        infoBox.setStyle("-fx-padding: 10 0 0 0;");
        Label infoLabel = new Label("📊 " + parsedData.size() + " fields detected");
        infoLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #7f8c8d;");
        infoBox.getChildren().add(infoLabel);
        
        vbox.getChildren().addAll(
            rawLabel,
            rawDataArea,
            new Separator(),
            parsedLabel,
            grid,
            infoBox
        );
        
        return vbox;
    }
    
    /**
     * Parse QR code data with tab-delimited, quote-enclosed format
     * Expected format: 'value1'\t'value2'\t'value3'...
     * Maps to database fields matching Student and Thesis entities
     */
    private Map<String, String> parseCSVData(String data) {
        Map<String, String> result = new LinkedHashMap<>();
        
        if (data == null || data.trim().isEmpty()) {
            return result;
        }
        
        // Remove any BOM or special characters
        data = data.trim().replaceAll("^\\uFEFF", "");
        
        // Split by tab character
        String[] parts = data.split("\t");
        
        // Remove surrounding quotes from each value
        for (int i = 0; i < parts.length; i++) {
            parts[i] = parts[i].trim();
            if (parts[i].startsWith("'") && parts[i].endsWith("'") && parts[i].length() >= 2) {
                parts[i] = parts[i].substring(1, parts[i].length() - 1);
            }
        }
        
        // Define field mapping based on database schema
        // Student fields: name, surname, uni_email, private_email, postal_address, phone, dob, birth_place, degree, field_of_study, examination_regulations
        // Thesis fields: title, examiner, reviewer, start_date, end_date, submitted_date, preferred_lang, alumni_participation, requirement_met, comment
        String[] fieldNames = {
            "Student Name",                    // 0
            "Student Surname",                 // 1
            "University Email",                // 2
            "Private Email",                   // 3
            "Postal Address",                  // 4
            "Phone",                           // 5
            "Date of Birth",                   // 6
            "Birth Place",                     // 7
            "Degree",                          // 8
            "Field of Study",                  // 9
            "Examination Regulations",         // 10
            "Thesis Title",                    // 11
            "Examiner",                        // 12
            "Reviewer",                        // 13
            "Start Date",                      // 14
            "End Date",                        // 15
            "Submitted Date",                  // 16
            "Preferred Language",              // 17
            "Alumni Participation",            // 18
            "Admission Req: Credit Points",    // 19
            "Admission Req: Ind Sci Work",     // 20
            "Comment"                          // 21
        };
        
        // Map values to field names
        for (int i = 0; i < parts.length && i < fieldNames.length; i++) {
            if (!parts[i].isEmpty()) {
                result.put(fieldNames[i], parts[i]);
            }
        }
        
        // Handle any extra fields beyond predefined names
        for (int i = fieldNames.length; i < parts.length; i++) {
            if (!parts[i].isEmpty()) {
                result.put("Field " + (i + 1), parts[i]);
            }
        }
        
        return result;
    }
    
    /**
     * Copy data to clipboard
     */
    private void copyToClipboard() {
        javafx.scene.input.Clipboard clipboard = javafx.scene.input.Clipboard.getSystemClipboard();
        javafx.scene.input.ClipboardContent content = new javafx.scene.input.ClipboardContent();
        
        StringBuilder sb = new StringBuilder();
        sb.append("Raw Data:\n").append(rawData).append("\n\n");
        sb.append("Parsed Data:\n");
        for (Map.Entry<String, String> entry : parsedData.entrySet()) {
            sb.append(entry.getKey()).append(": ").append(entry.getValue()).append("\n");
        }
        
        content.putString(sb.toString());
        clipboard.setContent(content);
        
        app.services.DesktopNotificationService.getInstance()
            .notifyImportExport("Copy Data", "success", "Data copied to clipboard!");
    }
    
    /**
     * Get parsed data
     */
    public Map<String, String> getParsedData() {
        return parsedData;
    }
    
    /**
     * Get raw data
     */
    public String getRawData() {
        return rawData;
    }
}
