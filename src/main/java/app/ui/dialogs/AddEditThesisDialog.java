package app.ui.dialogs;

import app.entities.ThesisRecord;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.util.Callback;

import java.time.LocalDate;
import java.util.Optional;

public class AddEditThesisDialog extends Dialog<ThesisRecord> {
    
    private TextField studentNameField;
    private TextField studentIdField;
    private TextField topicField;
    private TextField supervisorField;
    private TextField examinerField;
    private DatePicker startDatePicker;
    private DatePicker deadlinePicker;
    private ComboBox<String> statusComboBox;
    private Slider progressSlider;
    private Label progressLabel;
    private ComboBox<String> gradeComboBox;
    
    private ThesisRecord existingThesis;
    private boolean isEditMode;
    
    public AddEditThesisDialog(ThesisRecord thesis) {
        this.existingThesis = thesis;
        this.isEditMode = thesis != null;
        
        setTitle(isEditMode ? "Edit Thesis" : "Add New Thesis");
        setHeaderText(isEditMode ? "Edit thesis record" : "Create a new thesis record");
        
        // Set dialog icon
        DialogPane dialogPane = getDialogPane();
        dialogPane.getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        
        // Create form
        GridPane grid = createForm();
        dialogPane.setContent(grid);
        
        // Populate fields if editing
        if (isEditMode) {
            populateFields(thesis);
        }
        
        // Result converter
        setResultConverter(dialogButton -> {
            if (dialogButton == ButtonType.OK) {
                return createThesisFromFields();
            }
            return null;
        });
        
        // Validation
        Button okButton = (Button) dialogPane.lookupButton(ButtonType.OK);
        okButton.addEventFilter(javafx.event.ActionEvent.ACTION, event -> {
            if (!validateFields()) {
                event.consume();
            }
        });
    }
    
    private GridPane createForm() {
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20, 150, 10, 10));
        
        int row = 0;
        
        // Student Name
        Label studentNameLabel = new Label("Student Name:*");
        studentNameField = new TextField();
        studentNameField.setPromptText("Enter student name");
        studentNameField.setPrefWidth(300);
        grid.add(studentNameLabel, 0, row);
        grid.add(studentNameField, 1, row++);
        
        // Student ID
        Label studentIdLabel = new Label("Student ID:*");
        studentIdField = new TextField();
        studentIdField.setPromptText("e.g., STU001");
        grid.add(studentIdLabel, 0, row);
        grid.add(studentIdField, 1, row++);
        
        // Topic
        Label topicLabel = new Label("Thesis Topic:*");
        topicField = new TextField();
        topicField.setPromptText("Enter thesis topic");
        grid.add(topicLabel, 0, row);
        grid.add(topicField, 1, row++);
        
        // Supervisor
        Label supervisorLabel = new Label("Supervisor:*");
        supervisorField = new TextField();
        supervisorField.setPromptText("e.g., Dr. Smith");
        grid.add(supervisorLabel, 0, row);
        grid.add(supervisorField, 1, row++);
        
        // Examiner
        Label examinerLabel = new Label("Examiner:");
        examinerField = new TextField();
        examinerField.setPromptText("e.g., Prof. Johnson");
        grid.add(examinerLabel, 0, row);
        grid.add(examinerField, 1, row++);
        
        // Start Date
        Label startDateLabel = new Label("Start Date:*");
        startDatePicker = new DatePicker(LocalDate.now());
        grid.add(startDateLabel, 0, row);
        grid.add(startDatePicker, 1, row++);
        
        // Deadline
        Label deadlineLabel = new Label("Deadline:");
        deadlinePicker = new DatePicker(LocalDate.now().plusMonths(6));
        grid.add(deadlineLabel, 0, row);
        grid.add(deadlinePicker, 1, row++);
        
        // Status
        Label statusLabel = new Label("Status:*");
        statusComboBox = new ComboBox<>();
        statusComboBox.getItems().addAll(
            "In Progress",
            "Completed",
            "Under Review",
            "Approved",
            "Revision Required",
            "On Hold",
            "Cancelled"
        );
        statusComboBox.setValue("In Progress");
        grid.add(statusLabel, 0, row);
        grid.add(statusComboBox, 1, row++);
        
        // Progress
        Label progressLabel = new Label("Progress:");
        VBox progressBox = new VBox(5);
        progressSlider = new Slider(0, 100, 0);
        progressSlider.setShowTickLabels(true);
        progressSlider.setShowTickMarks(true);
        progressSlider.setMajorTickUnit(25);
        progressSlider.setBlockIncrement(5);
        this.progressLabel = new Label("0%");
        progressSlider.valueProperty().addListener((obs, oldVal, newVal) -> {
            this.progressLabel.setText(String.format("%.0f%%", newVal.doubleValue()));
        });
        HBox progressLabelBox = new HBox(10, progressSlider, this.progressLabel);
        progressBox.getChildren().add(progressLabelBox);
        grid.add(progressLabel, 0, row);
        grid.add(progressBox, 1, row++);
        
        // Grade
        Label gradeLabel = new Label("Grade:");
        gradeComboBox = new ComboBox<>();
        gradeComboBox.getItems().addAll(
            "Pending",
            "A",
            "B+",
            "B",
            "C+",
            "C",
            "D",
            "F"
        );
        gradeComboBox.setValue("Pending");
        grid.add(gradeLabel, 0, row);
        grid.add(gradeComboBox, 1, row++);
        
        // Required fields note
        Label noteLabel = new Label("* Required fields");
        noteLabel.setStyle("-fx-font-size: 10px; -fx-text-fill: #e74c3c;");
        grid.add(noteLabel, 1, row);
        
        return grid;
    }
    
    private void populateFields(ThesisRecord thesis) {
        studentNameField.setText(thesis.getStudentName());
        studentIdField.setText(thesis.getStudentId());
        topicField.setText(thesis.getTopic());
        supervisorField.setText(thesis.getSupervisor());
        examinerField.setText(thesis.getExaminer());
        
        if (thesis.getStartDate() != null) {
            startDatePicker.setValue(thesis.getStartDate());
        }
        if (thesis.getDeadline() != null) {
            deadlinePicker.setValue(thesis.getDeadline());
        }
        if (thesis.getStatus() != null) {
            statusComboBox.setValue(thesis.getStatus());
        }
        if (thesis.getProgress() != null) {
            progressSlider.setValue(thesis.getProgress());
        }
        if (thesis.getGrade() != null) {
            gradeComboBox.setValue(thesis.getGrade());
        }
    }
    
    private boolean validateFields() {
        StringBuilder errors = new StringBuilder();
        
        if (studentNameField.getText().trim().isEmpty()) {
            errors.append("• Student Name is required\n");
        }
        if (studentIdField.getText().trim().isEmpty()) {
            errors.append("• Student ID is required\n");
        }
        if (topicField.getText().trim().isEmpty()) {
            errors.append("• Thesis Topic is required\n");
        }
        if (supervisorField.getText().trim().isEmpty()) {
            errors.append("• Supervisor is required\n");
        }
        if (startDatePicker.getValue() == null) {
            errors.append("• Start Date is required\n");
        }
        
        if (errors.length() > 0) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Validation Error");
            alert.setHeaderText("Please fix the following errors:");
            alert.setContentText(errors.toString());
            alert.showAndWait();
            return false;
        }
        
        return true;
    }
    
    private ThesisRecord createThesisFromFields() {
        ThesisRecord thesis = isEditMode ? existingThesis : new ThesisRecord();
        
        thesis.setStudentName(studentNameField.getText().trim());
        thesis.setStudentId(studentIdField.getText().trim());
        thesis.setTopic(topicField.getText().trim());
        thesis.setSupervisor(supervisorField.getText().trim());
        thesis.setExaminer(examinerField.getText().trim());
        thesis.setStartDate(startDatePicker.getValue());
        thesis.setDeadline(deadlinePicker.getValue());
        thesis.setStatus(statusComboBox.getValue());
        thesis.setProgress((int) progressSlider.getValue());
        thesis.setGrade(gradeComboBox.getValue());
        
        return thesis;
    }
    
    public static Optional<ThesisRecord> showAddDialog() {
        AddEditThesisDialog dialog = new AddEditThesisDialog(null);
        return dialog.showAndWait();
    }
    
    public static Optional<ThesisRecord> showEditDialog(ThesisRecord thesis) {
        AddEditThesisDialog dialog = new AddEditThesisDialog(thesis);
        return dialog.showAndWait();
    }
}
