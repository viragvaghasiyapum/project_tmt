package app.ui.dialogs;

import app.entities.Thesis;
import app.services.QrImportService;
import app.services.QrPayloadParser;
import app.ui.FontSizeManager;
import app.ui.InAppAlerts;
import app.ui.SvgIcon;
import app.utils.ThesisValidation;
import app.utils.I18nManager;
import app.config.LogManager;
import javafx.geometry.Insets;
import javafx.event.ActionEvent;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ScannedDataDialog extends Dialog<Thesis> {
    
    private final String rawData;
    private final I18nManager i18n;
    private final Map<String, String> parsedData;
    private final List<String> initialValidationErrors;
    private final Map<String, TextField> fieldEditors = new LinkedHashMap<>();
    private Thesis pendingResult;
    private boolean isValidPayload = false;
    
    // Field i18n keys mapping to JSON keys
    private static final Map<String, String> FIELD_I18N_KEYS = new LinkedHashMap<>();
    static {
        FIELD_I18N_KEYS.put("student_id", "column.studentid");
        FIELD_I18N_KEYS.put("name", "column.firstname");
        FIELD_I18N_KEYS.put("surname", "column.surname");
        FIELD_I18N_KEYS.put("uni_email", "column.uniemail");
        FIELD_I18N_KEYS.put("private_email", "column.privateemail");
        FIELD_I18N_KEYS.put("phone", "column.phone");
        FIELD_I18N_KEYS.put("postal_address", "column.address");
        FIELD_I18N_KEYS.put("dob", "column.dob");
        FIELD_I18N_KEYS.put("birth_place", "column.birthplace");
        FIELD_I18N_KEYS.put("degree", "column.degree");
        FIELD_I18N_KEYS.put("field_of_study", "column.fieldofstudy");
        FIELD_I18N_KEYS.put("examination_regulations", "column.examregulations");
        FIELD_I18N_KEYS.put("examiner", "column.examiner");
        FIELD_I18N_KEYS.put("reviewer", "column.reviewer");
        FIELD_I18N_KEYS.put("title", "column.thesistitle");
        FIELD_I18N_KEYS.put("start_date", "column.startdate");
        FIELD_I18N_KEYS.put("end_date", "column.enddate");
        FIELD_I18N_KEYS.put("submitted_date", "column.submitted");
        FIELD_I18N_KEYS.put("preferred_lang", "column.lang");
        FIELD_I18N_KEYS.put("alumni_participation", "column.alumni");
        FIELD_I18N_KEYS.put("requirement_met", "column.reqmet");
        FIELD_I18N_KEYS.put("comment", "column.comment");
        FIELD_I18N_KEYS.put("research_group", "column.researchgroup");
        FIELD_I18N_KEYS.put("extension_1", "column.extension1");
        FIELD_I18N_KEYS.put("extension_2", "column.extension2");
        FIELD_I18N_KEYS.put("first_review_deadline", "column.firstreviewdeadline");
        FIELD_I18N_KEYS.put("first_review_received_date", "column.firstreviewreceived");
        FIELD_I18N_KEYS.put("defense_date", "column.defensedate");
        FIELD_I18N_KEYS.put("degree_completion_date", "column.degreecompletiondate");
        FIELD_I18N_KEYS.put("certificate_issued", "column.certificateissued");
        FIELD_I18N_KEYS.put("certificate_issue_date", "column.certificateissuedate");
        FIELD_I18N_KEYS.put("form_version", "column.formversion");
        FIELD_I18N_KEYS.put("is_external_thesis", "column.externalthesis");
        FIELD_I18N_KEYS.put("registration_email_sent", "column.regemail");
        FIELD_I18N_KEYS.put("submission_email_sent", "column.subemail");
        FIELD_I18N_KEYS.put("deadline_email_sent", "column.deadlineemail");
    }
    
    public ScannedDataDialog(String scannedData) {
        this(scannedData, List.of());
    }

    public ScannedDataDialog(String scannedData, List<String> validationErrors) {
        this.rawData = scannedData;
        this.i18n = I18nManager.getInstance();
        this.initialValidationErrors = validationErrors == null
            ? List.of()
            : List.copyOf(validationErrors);

        QrPayloadParser.QrParseResult parseResult = QrPayloadParser.parse(scannedData);
        this.parsedData = new LinkedHashMap<>(parseResult.fields());
        this.isValidPayload = parseResult.valid();
        if (isValidPayload) {
            Thesis parsedThesis = QrImportService.createThesisFromFields(parsedData);
            String endDate = parsedThesis.getEndDate() == null
                ? ""
                : parsedThesis.getEndDate().toString();
            parsedData.put("end_date", endDate);
        }

        setTitle(i18n.getString("dialog.scan.title"));
        String headerText = isValidPayload
            ? i18n.getString("dialog.scan.header.supported")
            : i18n.getString("dialog.scan.header.default");
        setHeaderText(headerText);
        
        DialogPane dialogPane = getDialogPane();
        dialogPane.getButtonTypes().addAll(
            new ButtonType(i18n.getString("dialog.scan.button.save"), ButtonBar.ButtonData.OK_DONE),
            new ButtonType(i18n.getString("dialog.scan.button.copy"), ButtonBar.ButtonData.APPLY),
            ButtonType.CLOSE
        );
        dialogPane.setPrefWidth(650);
        
        ScrollPane scrollPane = new ScrollPane();
        scrollPane.setFitToWidth(true);
        scrollPane.setPrefHeight(550);
        
        VBox content = createContent();
        scrollPane.setContent(content);
        dialogPane.setContent(scrollPane);
        
        // Apply font sizes
        FontSizeManager.getInstance().applyFontSizes(content);
        
        // Handle button actions
        Button copyButton = (Button) dialogPane.lookupButton(dialogPane.getButtonTypes().get(1));
        copyButton.setOnAction(e -> copyToClipboard());
        
        // Disable save button if data is invalid
        Button saveButton = (Button) dialogPane.lookupButton(dialogPane.getButtonTypes().get(0));
        saveButton.setDisable(!isValidPayload || parsedData.isEmpty());
        saveButton.addEventFilter(ActionEvent.ACTION, event -> {
            pendingResult = buildThesisFromFields();
            if (pendingResult == null) {
                event.consume();
            }
        });
        
        setResultConverter(dialogButton -> {
            if (dialogButton != null && dialogButton.getButtonData() == ButtonBar.ButtonData.OK_DONE) {
                return pendingResult;
            }
            return null;
        });
    }
    
    private VBox createContent() {
        VBox vbox = new VBox(15);
        vbox.setPadding(new Insets(20));
        
        // Status indicator
        HBox statusBox = new HBox(10);
        boolean needsReview = !initialValidationErrors.isEmpty();
        boolean successfulStatus = isValidPayload && !needsReview;
        SvgIcon statusIcon = new SvgIcon(
            successfulStatus ? "check-circle-outline" : "alert-circle-outline",
            20
        );
        statusIcon.getStyleClass().add(successfulStatus ? "icon-success" : "icon-warning");
        String statusMessage;
        if (needsReview) {
            statusMessage = i18n.getString("dialog.scan.status.review_required");
        } else {
            statusMessage = isValidPayload
                ? i18n.getString("dialog.scan.status.supported")
                : i18n.getString("dialog.scan.status.invalid");
        }
        Label statusText = new Label(statusMessage);
        statusText.setStyle(successfulStatus ? "-fx-text-fill: #27ae60;" : "-fx-text-fill: #e67e22;");
        statusBox.getChildren().addAll(statusIcon, statusText);

        // Raw data section
        Label rawLabel = new Label(i18n.getString("dialog.scan.label.raw"));
        rawLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 15px;");

        TextArea rawDataArea = new TextArea(rawData);
        rawDataArea.setEditable(false);
        rawDataArea.setWrapText(true);
        rawDataArea.setPrefRowCount(4);
        rawDataArea.setStyle("-fx-font-family: 'Source Sans 3', 'Segoe UI', 'Noto Sans', sans-serif; -fx-font-size: 13px;");
        
        // Parsed data section
        Label parsedLabel = new Label(i18n.getString("dialog.scan.label.parsed"));
        parsedLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 15px; -fx-padding: 10 0 0 0;");
        
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(8);
        grid.setPadding(new Insets(10, 0, 0, 0));
        
        int row = 0;
        for (Map.Entry<String, String> entry : parsedData.entrySet()) {
            String jsonKey = entry.getKey();
            String displayName = getDisplayName(jsonKey);
            
            Label keyLabel = new Label(displayName + ":");
            keyLabel.setStyle("-fx-font-weight: bold; -fx-min-width: 180px;");
            
            TextField valueField = new TextField(entry.getValue());
            valueField.setEditable(true);
            valueField.setPrefWidth(380);
            
            // Store reference for later retrieval
            fieldEditors.put(jsonKey, valueField);
            
            // Highlight required fields
            if (isRequiredField(jsonKey)) {
                keyLabel.setText(displayName + " *:");
                keyLabel.setStyle("-fx-font-weight: bold; -fx-min-width: 180px; -fx-text-fill: #2980b9;");
            }
            
            grid.add(keyLabel, 0, row);
            grid.add(valueField, 1, row);
            row++;
        }
        
        // If no parsed data, show message
        if (parsedData.isEmpty()) {
            Label noDataLabel = new Label(i18n.getString("dialog.scan.error.parse"));
            noDataLabel.setStyle("-fx-text-fill: #e74c3c;");
            grid.add(noDataLabel, 0, 0, 2, 1);
        }
        
        // Data info
        HBox infoBox = new HBox(10);
        infoBox.setStyle("-fx-padding: 10 0 0 0;");
        String infoText = i18n.getString("dialog.scan.info.fields", parsedData.size());
        Label infoLabel = new Label(infoText);
        infoLabel.setStyle("-fx-font-size: 13px; -fx-text-fill: #7f8c8d;");
        infoBox.getChildren().add(infoLabel);
        
        vbox.getChildren().addAll(
            statusBox,
            new Separator(),
            rawLabel,
            rawDataArea
        );

        if (!initialValidationErrors.isEmpty()) {
            VBox validationBox = new VBox(4);
            validationBox.setStyle(
                "-fx-background-color: #fff4e5; -fx-background-radius: 6; -fx-padding: 10;"
            );
            Label validationTitle = new Label(i18n.getString("dialog.scan.review.title"));
            validationTitle.setStyle("-fx-font-weight: bold; -fx-text-fill: #a65300;");
            validationBox.getChildren().add(validationTitle);
            for (String error : initialValidationErrors) {
                Label errorLabel = new Label("• " + error);
                errorLabel.setWrapText(true);
                validationBox.getChildren().add(errorLabel);
            }
            vbox.getChildren().add(validationBox);
        }
        
        vbox.getChildren().addAll(
            new Separator(),
            parsedLabel,
            grid,
            infoBox
        );
        
        return vbox;
    }
    
    /**
     * Build Thesis entity from edited field values
     */
    private Thesis buildThesisFromFields() {
        try {
            Map<String, String> editedFields = new LinkedHashMap<>();
            fieldEditors.forEach((key, editor) -> {
                String value = editor.getText();
                if (value != null && !value.isBlank()) {
                    editedFields.put(key, value.trim());
                }
            });
            Thesis thesis = QrImportService.createThesisFromFields(editedFields);
            
            // Validate all fields using centralized validation
            java.util.List<String> validationErrors = ThesisValidation.validateThesisData(thesis, false);
            String validationError = null;
            if (!validationErrors.isEmpty()) {
                StringBuilder formattedErrors = new StringBuilder();
                for (String error : validationErrors) {
                    formattedErrors.append("• ").append(error).append("\n");
                }
                validationError = formattedErrors.toString();
            }
            if (validationError != null) {
                InAppAlerts.error(
                    getDialogPane(),
                    i18n.getString("dialog.scan.validation.title"),
                    i18n.getString("dialog.scan.validation.message") + "\n" + validationError
                );
                return null;
            }
            return thesis;
        } catch (IllegalArgumentException e) {
            InAppAlerts.error(
                getDialogPane(),
                i18n.getString("dialog.scan.validation.title"),
                i18n.getString("dialog.scan.validation.message") + "\n• " + e.getMessage()
            );
            return null;
        } catch (Exception e) {
            LogManager.logSystemError("Failed to build thesis from scanned fields", e);
            InAppAlerts.error(
                getDialogPane(),
                i18n.getString("dialog.scan.validation.title"),
                i18n.getString("dialog.scan.validation.unexpected")
            );
            return null;
        }
    }
    
    /**
     * Check if field is required
     */
    private boolean isRequiredField(String key) {
        return key.equals("student_id") || key.equals("name") || key.equals("surname") 
            || key.equals("uni_email") || key.equals("dob") || key.equals("birth_place")
            || key.equals("degree") || key.equals("field_of_study") || key.equals("examination_regulations")
            || key.equals("examiner") || key.equals("reviewer") || key.equals("title") 
            || key.equals("start_date");
    }
    
    /**
     * Format field name for display (convert snake_case to Title Case)
     */
    private String formatFieldName(String fieldName) {
        if (fieldName == null || fieldName.isEmpty()) {
            return fieldName;
        }
        String[] parts = fieldName.split("_");
        StringBuilder result = new StringBuilder();
        for (String part : parts) {
            if (!part.isEmpty()) {
                result.append(Character.toUpperCase(part.charAt(0)))
                      .append(part.substring(1).toLowerCase())
                      .append(" ");
            }
        }
        return result.toString().trim();
    }

    private String getDisplayName(String jsonKey) {
        String i18nKey = FIELD_I18N_KEYS.get(jsonKey);
        if (i18nKey != null) {
            return i18n.getString(i18nKey);
        }
        return formatFieldName(jsonKey);
    }
    
    /**
     * Copy data to clipboard
     */
    private void copyToClipboard() {
        javafx.scene.input.Clipboard clipboard = javafx.scene.input.Clipboard.getSystemClipboard();
        javafx.scene.input.ClipboardContent content = new javafx.scene.input.ClipboardContent();
        
        StringBuilder sb = new StringBuilder();
        sb.append(i18n.getString("dialog.scan.label.raw")).append("\n").append(rawData).append("\n\n");
        sb.append(i18n.getString("dialog.scan.copy.parsed")).append("\n");
        for (Map.Entry<String, String> entry : parsedData.entrySet()) {
            String displayName = getDisplayName(entry.getKey());
            sb.append(displayName).append(": ").append(entry.getValue()).append("\n");
        }
        
        content.putString(sb.toString());
        clipboard.setContent(content);
        
        app.services.DesktopNotificationService.getInstance()
            .notifyImportExport(i18n.getString("dialog.scan.button.copy"), "success", i18n.getString("dialog.scan.copy.success"));
    }
    
    /**
     * Get parsed data map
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
    
    /** Check whether a supported university QR payload was detected. */
    public boolean isValidPayload() {
        return isValidPayload;
    }
}
