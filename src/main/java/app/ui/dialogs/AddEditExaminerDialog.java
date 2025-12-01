package app.ui.dialogs;

import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;

import java.util.Optional;

// Data class for examiner information
class ExaminerData {
    private String title;
    private String name;
    private String email;
    private String phone;
    private String department;
    private String specialization;
    private String office;
    private String availability;
    private String notes;
    
    public ExaminerData(String title, String name, String email, String phone,
                       String department, String specialization, String office,
                       String availability, String notes) {
        this.title = title;
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.department = department;
        this.specialization = specialization;
        this.office = office;
        this.availability = availability;
        this.notes = notes;
    }
    
    // Getters
    public String getTitle() { return title; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public String getDepartment() { return department; }
    public String getSpecialization() { return specialization; }
    public String getOffice() { return office; }
    public String getAvailability() { return availability; }
    public String getNotes() { return notes; }
}

public class AddEditExaminerDialog extends Dialog<ExaminerData> {
    
    private TextField nameField;
    private TextField titleField;
    private TextField emailField;
    private TextField phoneField;
    private TextField departmentField;
    private TextField specializationField;
    private ComboBox<String> availabilityComboBox;
    private TextField officeField;
    private TextArea notesArea;
    
    private ExaminerData existingExaminer;
    private boolean isEditMode;
    
    public AddEditExaminerDialog(ExaminerData examiner) {
        this.existingExaminer = examiner;
        this.isEditMode = examiner != null;
        
        setTitle(isEditMode ? "Edit Examiner" : "Add New Examiner");
        setHeaderText(isEditMode ? "Edit examiner information" : "Add a new examiner");
        
        DialogPane dialogPane = getDialogPane();
        dialogPane.getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        
        GridPane grid = createForm();
        dialogPane.setContent(grid);
        
        if (isEditMode) {
            populateFields(examiner);
        }
        
        setResultConverter(dialogButton -> {
            if (dialogButton == ButtonType.OK) {
                return createExaminerFromFields();
            }
            return null;
        });
        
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
        
        // Title
        Label titleLabel = new Label("Title:*");
        titleField = new TextField();
        titleField.setPromptText("e.g., Dr., Prof.");
        titleField.setPrefWidth(300);
        grid.add(titleLabel, 0, row);
        grid.add(titleField, 1, row++);
        
        // Name
        Label nameLabel = new Label("Full Name:*");
        nameField = new TextField();
        nameField.setPromptText("Enter examiner full name");
        grid.add(nameLabel, 0, row);
        grid.add(nameField, 1, row++);
        
        // Email
        Label emailLabel = new Label("Email:*");
        emailField = new TextField();
        emailField.setPromptText("examiner@university.edu");
        grid.add(emailLabel, 0, row);
        grid.add(emailField, 1, row++);
        
        // Phone
        Label phoneLabel = new Label("Phone:");
        phoneField = new TextField();
        phoneField.setPromptText("+1 234 567 8900");
        grid.add(phoneLabel, 0, row);
        grid.add(phoneField, 1, row++);
        
        // Department
        Label deptLabel = new Label("Department:*");
        departmentField = new TextField();
        departmentField.setPromptText("e.g., Computer Science");
        grid.add(deptLabel, 0, row);
        grid.add(departmentField, 1, row++);
        
        // Specialization
        Label specLabel = new Label("Specialization:");
        specializationField = new TextField();
        specializationField.setPromptText("e.g., Machine Learning, Database Systems");
        grid.add(specLabel, 0, row);
        grid.add(specializationField, 1, row++);
        
        // Office
        Label officeLabel = new Label("Office:");
        officeField = new TextField();
        officeField.setPromptText("e.g., Building A, Room 301");
        grid.add(officeLabel, 0, row);
        grid.add(officeField, 1, row++);
        
        // Availability
        Label availLabel = new Label("Availability:*");
        availabilityComboBox = new ComboBox<>();
        availabilityComboBox.getItems().addAll(
            "Available",
            "Limited Availability",
            "Fully Booked",
            "On Leave",
            "Not Available"
        );
        availabilityComboBox.setValue("Available");
        grid.add(availLabel, 0, row);
        grid.add(availabilityComboBox, 1, row++);
        
        // Notes
        Label notesLabel = new Label("Notes:");
        notesArea = new TextArea();
        notesArea.setPromptText("Additional notes about the examiner");
        notesArea.setPrefRowCount(3);
        notesArea.setWrapText(true);
        grid.add(notesLabel, 0, row);
        grid.add(notesArea, 1, row++);
        
        // Required fields note
        Label noteLabel = new Label("* Required fields");
        noteLabel.setStyle("-fx-font-size: 10px; -fx-text-fill: #e74c3c;");
        grid.add(noteLabel, 1, row);
        
        return grid;
    }
    
    private void populateFields(ExaminerData examiner) {
        titleField.setText(examiner.getTitle());
        nameField.setText(examiner.getName());
        emailField.setText(examiner.getEmail());
        phoneField.setText(examiner.getPhone());
        departmentField.setText(examiner.getDepartment());
        specializationField.setText(examiner.getSpecialization());
        officeField.setText(examiner.getOffice());
        availabilityComboBox.setValue(examiner.getAvailability());
        notesArea.setText(examiner.getNotes());
    }
    
    private boolean validateFields() {
        StringBuilder errors = new StringBuilder();
        
        if (titleField.getText().trim().isEmpty()) {
            errors.append("• Title is required\n");
        }
        if (nameField.getText().trim().isEmpty()) {
            errors.append("• Full Name is required\n");
        }
        if (emailField.getText().trim().isEmpty()) {
            errors.append("• Email is required\n");
        } else if (!emailField.getText().contains("@")) {
            errors.append("• Email must be valid\n");
        }
        if (departmentField.getText().trim().isEmpty()) {
            errors.append("• Department is required\n");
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
    
    private ExaminerData createExaminerFromFields() {
        return new ExaminerData(
            titleField.getText().trim(),
            nameField.getText().trim(),
            emailField.getText().trim(),
            phoneField.getText().trim(),
            departmentField.getText().trim(),
            specializationField.getText().trim(),
            officeField.getText().trim(),
            availabilityComboBox.getValue(),
            notesArea.getText().trim()
        );
    }
    
    public static Optional<ExaminerData> showAddDialog() {
        AddEditExaminerDialog dialog = new AddEditExaminerDialog(null);
        return dialog.showAndWait();
    }
    
    public static Optional<ExaminerData> showEditDialog(ExaminerData examiner) {
        AddEditExaminerDialog dialog = new AddEditExaminerDialog(examiner);
        return dialog.showAndWait();
    }
}
