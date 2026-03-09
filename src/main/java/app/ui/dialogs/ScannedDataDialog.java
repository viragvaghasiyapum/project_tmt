package app.ui.dialogs;

import app.entities.Thesis;
import app.ui.FontSizeManager;
import app.utils.ThesisValidation;
import app.utils.I18nManager;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonSyntaxException;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.zip.GZIPInputStream;

public class ScannedDataDialog extends Dialog<Thesis> {
    
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE;
    private static final Gson GSON = new GsonBuilder().create();
    
    private final String rawData;
    private final I18nManager i18n;
    private String decodedData; // Stores the decoded/decompressed JSON
    private final Map<String, String> parsedData;
    private final Map<String, TextField> fieldEditors = new LinkedHashMap<>();
    private boolean isValidJson = false;
    private boolean wasCompressed = false;
    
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
        this.rawData = scannedData;
        this.i18n = I18nManager.getInstance();
        this.parsedData = parseData(scannedData);
        
        setTitle(i18n.getString("dialog.scan.title"));
        String headerText = isValidJson 
            ? (wasCompressed ? i18n.getString("dialog.scan.header.compressed") : i18n.getString("dialog.scan.header.json"))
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
        saveButton.setDisable(!isValidJson || parsedData.isEmpty());
        
        setResultConverter(dialogButton -> {
            if (dialogButton != null && dialogButton.getButtonData() == ButtonBar.ButtonData.OK_DONE) {
                return buildThesisFromFields();
            }
            return null;
        });
    }
    
    private VBox createContent() {
        VBox vbox = new VBox(15);
        vbox.setPadding(new Insets(20));
        
        // Status indicator
        HBox statusBox = new HBox(10);
        String iconPath = isValidJson ? "/icons/check-circle-outline.png" : "/icons/alert-circle-outline.png";
        ImageView statusIcon = new ImageView(new Image(getClass().getResourceAsStream(iconPath)));
        statusIcon.setFitWidth(20);
        statusIcon.setFitHeight(20);
        statusIcon.setPreserveRatio(true);
        String statusMessage;
        if (isValidJson) {
            statusMessage = wasCompressed 
                ? i18n.getString("dialog.scan.status.decompressed")
                : i18n.getString("dialog.scan.status.json");
        } else {
            statusMessage = i18n.getString("dialog.scan.status.invalid");
        }
        Label statusText = new Label(statusMessage);
        statusText.setStyle(isValidJson ? "-fx-text-fill: #27ae60;" : "-fx-text-fill: #e67e22;");
        statusBox.getChildren().addAll(statusIcon, statusText);
        
        // Raw data section
        Label rawLabel = new Label(wasCompressed ? i18n.getString("dialog.scan.label.compressed") : i18n.getString("dialog.scan.label.raw"));
        rawLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 13px;");
        
        TextArea rawDataArea = new TextArea(rawData);
        rawDataArea.setEditable(false);
        rawDataArea.setWrapText(true);
        rawDataArea.setPrefRowCount(wasCompressed ? 2 : 4);
        rawDataArea.setStyle("-fx-font-family: 'DejaVu Sans Mono', 'Courier New', Consolas, monospace; -fx-font-size: 11px;");
        VBox decompressedSection = new VBox(5);
        if (wasCompressed && decodedData != null) {
            Label decompressedLabel = new Label(i18n.getString("dialog.scan.label.decompressed"));
            decompressedLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 13px;");
            
            TextArea decompressedArea = new TextArea(decodedData);
            decompressedArea.setEditable(false);
            decompressedArea.setWrapText(true);
            decompressedArea.setPrefRowCount(3);
            decompressedArea.setStyle("-fx-font-family: 'DejaVu Sans Mono', 'Courier New', Consolas, monospace; -fx-font-size: 11px;");
            
            decompressedSection.getChildren().addAll(decompressedLabel, decompressedArea);
        }
        
        // Parsed data section
        Label parsedLabel = new Label(i18n.getString("dialog.scan.label.parsed"));
        parsedLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 13px; -fx-padding: 10 0 0 0;");
        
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
        if (wasCompressed) {
            int compressionRatio = rawData.length() > 0 
                ? (int) ((1 - (double) rawData.length() / decodedData.length()) * -100)
                : 0;
            infoText += "  |  " + i18n.getString("dialog.scan.info.compression", Math.abs(compressionRatio));
        }
        Label infoLabel = new Label(infoText);
        infoLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #7f8c8d;");
        infoBox.getChildren().add(infoLabel);
        
        vbox.getChildren().addAll(
            statusBox,
            new Separator(),
            rawLabel,
            rawDataArea
        );
        
        // Add decompressed section if data was compressed
        if (wasCompressed && !decompressedSection.getChildren().isEmpty()) {
            vbox.getChildren().add(decompressedSection);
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
     * Parse scanned data - supports JSON, Array JSON, and GZIP+Base64 compressed formats
     */
    private Map<String, String> parseData(String data) {
        if (data == null || data.trim().isEmpty()) {
            return new LinkedHashMap<>();
        }
        
        // Remove BOM if present
        data = data.trim().replaceAll("^\\uFEFF", "");
        this.decodedData = data;
        
        // Check if it's raw JSON object
        if (data.startsWith("{")) {
            Map<String, String> jsonResult = parseJsonData(data);
            if (!jsonResult.isEmpty()) {
                isValidJson = true;
                return jsonResult;
            }
        }
        
        // Check if it's JSON array format
        if (data.startsWith("[")) {
            Map<String, String> arrayResult = parseArrayData(data);
            if (!arrayResult.isEmpty()) {
                isValidJson = true;
                return arrayResult;
            }
        }
        
        // Try to decompress as GZIP + Base64
        String decompressed = tryDecompress(data);
        if (decompressed != null) {
            this.decodedData = decompressed;
            wasCompressed = true;
            
            // Parse the decompressed JSON
            if (decompressed.startsWith("{")) {
                Map<String, String> jsonResult = parseJsonData(decompressed);
                if (!jsonResult.isEmpty()) {
                    isValidJson = true;
                    return jsonResult;
                }
            } else if (decompressed.startsWith("[")) {
                Map<String, String> arrayResult = parseArrayData(decompressed);
                if (!arrayResult.isEmpty()) {
                    isValidJson = true;
                    return arrayResult;
                }
            }
        }
        
        // Invalid format - return empty
        return new LinkedHashMap<>();
    }
    
    /**
     * Try to decompress Base64 + GZIP data
     * @return decompressed string or null if failed
     */
    private String tryDecompress(String data) {
        try {
            // Try URL-safe Base64 first, then standard Base64
            byte[] compressed;
            try {
                compressed = Base64.getUrlDecoder().decode(data);
            } catch (IllegalArgumentException e) {
                try {
                    compressed = Base64.getDecoder().decode(data);
                } catch (IllegalArgumentException e2) {
                    return null;
                }
            }
            
            // Check for GZIP magic number (1f 8b)
            if (compressed.length < 2 || 
                (compressed[0] & 0xFF) != 0x1F || 
                (compressed[1] & 0xFF) != 0x8B) {
                return null;
            }
            
            // Decompress GZIP
            try (GZIPInputStream gzip = new GZIPInputStream(new ByteArrayInputStream(compressed));
                 ByteArrayOutputStream out = new ByteArrayOutputStream()) {
                
                byte[] buffer = new byte[1024];
                int len;
                while ((len = gzip.read(buffer)) > 0) {
                    out.write(buffer, 0, len);
                }
                return out.toString(StandardCharsets.UTF_8.name());
            }
            
        } catch (IOException | IllegalArgumentException e) {
            System.err.println("Decompression failed: " + e.getMessage());
            return null;
        }
    }
    
    /**
     * Parse JSON array format into field map
     * Expected order: student_id, name, surname, uni_email, dob, birth_place, degree, 
     *                 field_of_study, examination_regulations, examiner, reviewer, title, start_date, ...
     */
    private Map<String, String> parseArrayData(String jsonArray) {
        Map<String, String> result = new LinkedHashMap<>();
        
        try {
            Object[] array = GSON.fromJson(jsonArray, Object[].class);
            
            if (array == null || array.length == 0) {
                return result;
            }
            
            // Field order for array format
            String[] fieldOrder = {
                "student_id", "name", "surname", "uni_email", "dob", "birth_place",
                "degree", "field_of_study", "examination_regulations", "examiner", 
                "reviewer", "title", "start_date", "end_date", "submitted_date",
                "preferred_lang", "alumni_participation", "requirement_met", "comment",
                "private_email", "phone", "postal_address", "research_group",
                "extension_1", "extension_2", "first_review_deadline", 
                "first_review_received_date", "defense_date", "degree_completion_date",
                "certificate_issued", "certificate_issue_date", "form_version", 
                "is_external_thesis", "registration_email_sent", "submission_email_sent",
                "deadline_email_sent"
            };
            
            for (int i = 0; i < array.length && i < fieldOrder.length; i++) {
                if (array[i] != null) {
                    String value = convertValueToString(array[i]);
                    if (!value.isEmpty()) {
                        result.put(fieldOrder[i], value);
                    }
                }
            }
            
        } catch (JsonSyntaxException e) {
            System.err.println("Failed to parse JSON array: " + e.getMessage());
        }
        
        return result;
    }
    
    /**
     * Parse JSON data into field map
     */
    @SuppressWarnings("unchecked")
    private Map<String, String> parseJsonData(String json) {
        Map<String, String> result = new LinkedHashMap<>();
        
        try {
            Map<String, Object> jsonMap = GSON.fromJson(json, Map.class);
            
            if (jsonMap == null) {
                return result;
            }
            
            // Process fields in display order
            for (String key : FIELD_I18N_KEYS.keySet()) {
                if (jsonMap.containsKey(key)) {
                    Object value = jsonMap.get(key);
                    if (value != null) {
                        result.put(key, convertValueToString(value));
                    }
                }
            }
            
            // Add any extra fields not in our predefined list
            for (Map.Entry<String, Object> entry : jsonMap.entrySet()) {
                String key = entry.getKey();
                if (!FIELD_I18N_KEYS.containsKey(key) && !key.equals("id") 
                    && !key.equals("created_at") && !key.equals("updated_at")) {
                    Object value = entry.getValue();
                    if (value != null) {
                        result.put(key, convertValueToString(value));
                    }
                }
            }
            
        } catch (JsonSyntaxException e) {
            System.err.println("Failed to parse JSON: " + e.getMessage());
        }
        
        return result;
    }
    
    /**
     * Convert JSON value to string representation
     */
    private String convertValueToString(Object value) {
        if (value == null) {
            return "";
        }
        if (value instanceof Boolean) {
            return value.toString();
        }
        if (value instanceof Number) {
            // Handle integer values (Gson parses all numbers as Double)
            double d = ((Number) value).doubleValue();
            if (d == Math.floor(d) && !Double.isInfinite(d)) {
                return String.valueOf((long) d);
            }
            return value.toString();
        }
        return value.toString();
    }
    
    /**
     * Build Thesis entity from edited field values
     */
    private Thesis buildThesisFromFields() {
        Thesis thesis = new Thesis();
        
        try {
            thesis.setStudentId(getFieldValue("student_id"));
            thesis.setName(getFieldValue("name"));
            thesis.setSurname(getFieldValue("surname"));
            thesis.setUniEmail(getFieldValue("uni_email"));
            thesis.setPrivateEmail(getFieldValue("private_email"));
            thesis.setPhone(getFieldValue("phone"));
            thesis.setPostalAddress(getFieldValue("postal_address"));
            thesis.setDob(parseDate(getFieldValue("dob")));
            thesis.setBirthPlace(getFieldValue("birth_place"));
            thesis.setDegree(getFieldValue("degree"));
            thesis.setFieldOfStudy(getFieldValue("field_of_study"));
            thesis.setExaminationRegulations(getFieldValue("examination_regulations"));
            thesis.setExaminer(getFieldValue("examiner"));
            thesis.setReviewer(getFieldValue("reviewer"));
            thesis.setTitle(getFieldValue("title"));
            thesis.setStartDate(parseDate(getFieldValue("start_date")));
            thesis.setEndDate(parseDate(getFieldValue("end_date")));
            thesis.setSubmittedDate(parseDate(getFieldValue("submitted_date")));
            thesis.setPreferredLang(I18nManager.normalizeLanguageCode(getFieldValue("preferred_lang", "DE")));
            thesis.setAlumniParticipation(parseBoolean(getFieldValue("alumni_participation")));
            thesis.setRequirementMet(parseBoolean(getFieldValue("requirement_met")));
            thesis.setComment(getFieldValue("comment"));
            thesis.setResearchGroup(getFieldValue("research_group"));
            thesis.setExtension1(parseDate(getFieldValue("extension_1")));
            thesis.setExtension2(parseDate(getFieldValue("extension_2")));
            thesis.setFirstReviewDeadline(parseDate(getFieldValue("first_review_deadline")));
            thesis.setFirstReviewReceivedDate(parseDate(getFieldValue("first_review_received_date")));
            thesis.setDefenseDate(parseDate(getFieldValue("defense_date")));
            thesis.setDegreeCompletionDate(parseDate(getFieldValue("degree_completion_date")));
            thesis.setCertificateIssued(parseBoolean(getFieldValue("certificate_issued")));
            thesis.setCertificateIssueDate(parseDate(getFieldValue("certificate_issue_date")));
            thesis.setFormVersion(getFieldValue("form_version"));
            thesis.setIsExternalThesis(parseBoolean(getFieldValue("is_external_thesis")));
            thesis.setRegistrationEmailSent(parseBoolean(getFieldValue("registration_email_sent"), false));
            thesis.setSubmissionEmailSent(parseBoolean(getFieldValue("submission_email_sent"), false));
            thesis.setDeadlineEmailSent(parseBoolean(getFieldValue("deadline_email_sent"), false));
            
            // Validate all fields using ThesisValidation
            String validationError = validateThesisFields(thesis);
            if (validationError != null) {
                Alert alert = new Alert(Alert.AlertType.ERROR);
                alert.setTitle(i18n.getString("dialog.scan.validation.title"));
                alert.setHeaderText(i18n.getString("dialog.scan.validation.header"));
                alert.setContentText(i18n.getString("dialog.scan.validation.message") + "\n\n" + validationError);
                alert.setResizable(true);
                alert.showAndWait();
                return null;
            }
            
        } catch (Exception e) {
            System.err.println("Error building thesis from scanned data: " + e.getMessage());
        }
        
        return thesis;
    }
    
    /**
     * Validate thesis fields using centralized validation
     */
    private String validateThesisFields(Thesis thesis) {
        StringBuilder errors = new StringBuilder();
        String error;
        
        // Student field validations
        error = ThesisValidation.validateStudentId(thesis.getStudentId(), true);
        if (error != null) errors.append("• ").append(error).append("\n");
        
        error = ThesisValidation.validateFirstName(thesis.getName(), true);
        if (error != null) errors.append("• ").append(error).append("\n");
        
        error = ThesisValidation.validateSurname(thesis.getSurname(), true);
        if (error != null) errors.append("• ").append(error).append("\n");
        
        error = ThesisValidation.validateUniversityEmail(thesis.getUniEmail(), true);
        if (error != null) errors.append("• ").append(error).append("\n");
        
        error = ThesisValidation.validatePrivateEmail(thesis.getPrivateEmail(), false);
        if (error != null) errors.append("• ").append(error).append("\n");
        
        error = ThesisValidation.validatePhone(thesis.getPhone(), false);
        if (error != null) errors.append("• ").append(error).append("\n");
        
        error = ThesisValidation.validateDegree(thesis.getDegree(), true);
        if (error != null) errors.append("• ").append(error).append("\n");
        
        error = ThesisValidation.validateFieldOfStudy(thesis.getFieldOfStudy(), true);
        if (error != null) errors.append("• ").append(error).append("\n");
        
        error = ThesisValidation.validateExaminationRegulations(thesis.getExaminationRegulations(), true);
        if (error != null) errors.append("• ").append(error).append("\n");
        
        error = ThesisValidation.validateDateOfBirth(thesis.getDob(), true);
        if (error != null) errors.append("• ").append(error).append("\n");
        
        error = ThesisValidation.validateBirthPlace(thesis.getBirthPlace(), true);
        if (error != null) errors.append("• ").append(error).append("\n");
        
        // Thesis field validations
        error = ThesisValidation.validateTitle(thesis.getTitle(), true);
        if (error != null) errors.append("• ").append(error).append("\n");
        
        error = ThesisValidation.validateExaminer(thesis.getExaminer(), true);
        if (error != null) errors.append("• ").append(error).append("\n");
        
        error = ThesisValidation.validateReviewer(thesis.getReviewer(), true);
        if (error != null) errors.append("• ").append(error).append("\n");
        
        error = ThesisValidation.validateStartDate(thesis.getStartDate(), true);
        if (error != null) errors.append("• ").append(error).append("\n");
        
        error = ThesisValidation.validateEndDate(thesis.getEndDate(), false);
        if (error != null) errors.append("• ").append(error).append("\n");
        
        error = ThesisValidation.validateSubmittedDate(thesis.getSubmittedDate(), false);
        if (error != null) errors.append("• ").append(error).append("\n");
        
        error = ThesisValidation.validatePreferredLanguage(thesis.getPreferredLang(), true);
        if (error != null) errors.append("• ").append(error).append("\n");
        
        // Comprehensive date chronology validations
        java.util.List<String> dateErrors = ThesisValidation.validateAllDateChronology(
            thesis.getStartDate(),
            thesis.getEndDate(),
            thesis.getSubmittedDate(),
            thesis.getFirstReviewDeadline(),
            thesis.getFirstReviewReceivedDate(),
            thesis.getDefenseDate(),
            thesis.getDegreeCompletionDate(),
            thesis.getCertificateIssueDate()
        );
        for (String dateError : dateErrors) {
            errors.append("• ").append(dateError).append("\n");
        }
        
        return errors.length() > 0 ? errors.toString() : null;
    }
    
    /**
     * Get field value from editor or parsed data
     */
    private String getFieldValue(String key) {
        TextField field = fieldEditors.get(key);
        if (field != null) {
            String value = field.getText();
            return (value != null && !value.trim().isEmpty()) ? value.trim() : null;
        }
        return null;
    }
    
    private String getFieldValue(String key, String defaultValue) {
        String value = getFieldValue(key);
        return value != null ? value : defaultValue;
    }
    
    /**
     * Parse date string to LocalDate
     */
    private LocalDate parseDate(String dateStr) {
        if (dateStr == null || dateStr.trim().isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(dateStr.trim(), DATE_FORMATTER);
        } catch (DateTimeParseException e) {
            // Try other common formats
            try {
                return LocalDate.parse(dateStr.trim(), DateTimeFormatter.ofPattern("dd.MM.yyyy"));
            } catch (DateTimeParseException e2) {
                try {
                    return LocalDate.parse(dateStr.trim(), DateTimeFormatter.ofPattern("dd/MM/yyyy"));
                } catch (DateTimeParseException e3) {
                    System.err.println("Could not parse date: " + dateStr);
                    return null;
                }
            }
        }
    }
    
    /**
     * Parse boolean string
     */
    private Boolean parseBoolean(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        String lower = value.trim().toLowerCase();
        return lower.equals("true") || lower.equals("yes") || lower.equals("1");
    }
    
    private boolean parseBoolean(String value, boolean defaultValue) {
        Boolean result = parseBoolean(value);
        return result != null ? result : defaultValue;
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
    
    /**
     * Check if valid JSON was detected
     */
    public boolean isValidJson() {
        return isValidJson;
    }
}
