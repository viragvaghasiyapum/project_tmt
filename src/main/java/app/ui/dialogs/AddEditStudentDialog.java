package app.ui.dialogs;

import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;

import java.time.LocalDate;
import java.util.Optional;

// Data class for student information
class StudentData {
    private String name;
    private String studentId;
    private String email;
    private String phone;
    private String department;
    private String program;
    private LocalDate enrollmentDate;
    private String notes;
    
    public StudentData(String name, String studentId, String email, String phone,
                      String department, String program, LocalDate enrollmentDate, String notes) {
        this.name = name;
        this.studentId = studentId;
        this.email = email;
        this.phone = phone;
        this.department = department;
        this.program = program;
        this.enrollmentDate = enrollmentDate;
        this.notes = notes;
    }
    
    // Getters
    public String getName() { return name; }
    public String getStudentId() { return studentId; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public String getDepartment() { return department; }
    public String getProgram() { return program; }
    public LocalDate getEnrollmentDate() { return enrollmentDate; }
    public String getNotes() { return notes; }
}

public class AddEditStudentDialog extends Dialog<StudentData> {
    
    private TextField nameField;
    private TextField studentIdField;
    private TextField emailField;
    private TextField phoneField;
    private TextField departmentField;
    private DatePicker enrollmentDatePicker;
    private ComboBox<String> programComboBox;
    private TextArea notesArea;
    
    private StudentData existingStudent;
    private boolean isEditMode;
    
    public AddEditStudentDialog(StudentData student) {
        this.existingStudent = student;
        this.isEditMode = student != null;
        
        setTitle(isEditMode ? "Edit Student" : "Add New Student");
        setHeaderText(isEditMode ? "Edit student information" : "Add a new student");
        
        DialogPane dialogPane = getDialogPane();
        dialogPane.getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        
        GridPane grid = createForm();
        dialogPane.setContent(grid);
        
        if (isEditMode) {
            populateFields(student);
        }
        
        setResultConverter(dialogButton -> {
            if (dialogButton == ButtonType.OK) {
                return createStudentFromFields();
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
        
        // Name
        Label nameLabel = new Label("Full Name:*");
        nameField = new TextField();
        nameField.setPromptText("Enter student full name");
        nameField.setPrefWidth(300);
        grid.add(nameLabel, 0, row);
        grid.add(nameField, 1, row++);
        
        // Student ID
        Label idLabel = new Label("Student ID:*");
        studentIdField = new TextField();
        studentIdField.setPromptText("e.g., STU001");
        grid.add(idLabel, 0, row);
        grid.add(studentIdField, 1, row++);
        
        // Email
        Label emailLabel = new Label("Email:*");
        emailField = new TextField();
        emailField.setPromptText("student@university.edu");
        grid.add(emailLabel, 0, row);
        grid.add(emailField, 1, row++);
        
        // Phone
        Label phoneLabel = new Label("Phone:");
        phoneField = new TextField();
        phoneField.setPromptText("+1 234 567 8900");
        grid.add(phoneLabel, 0, row);
        grid.add(phoneField, 1, row++);
        
        // Department
        Label deptLabel = new Label("Department:");
        departmentField = new TextField();
        departmentField.setPromptText("e.g., Computer Science");
        grid.add(deptLabel, 0, row);
        grid.add(departmentField, 1, row++);
        
        // Program
        Label programLabel = new Label("Program:*");
        programComboBox = new ComboBox<>();
        programComboBox.getItems().addAll(
            "Bachelor of Science (BSc)",
            "Master of Science (MSc)",
            "Doctor of Philosophy (PhD)",
            "Master of Business Administration (MBA)"
        );
        programComboBox.setValue("Bachelor of Science (BSc)");
        grid.add(programLabel, 0, row);
        grid.add(programComboBox, 1, row++);
        
        // Enrollment Date
        Label enrollmentLabel = new Label("Enrollment Date:*");
        enrollmentDatePicker = new DatePicker(LocalDate.now());
        grid.add(enrollmentLabel, 0, row);
        grid.add(enrollmentDatePicker, 1, row++);
        
        // Notes
        Label notesLabel = new Label("Notes:");
        notesArea = new TextArea();
        notesArea.setPromptText("Additional notes about the student");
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
    
    private void populateFields(StudentData student) {
        nameField.setText(student.getName());
        studentIdField.setText(student.getStudentId());
        emailField.setText(student.getEmail());
        phoneField.setText(student.getPhone());
        departmentField.setText(student.getDepartment());
        programComboBox.setValue(student.getProgram());
        enrollmentDatePicker.setValue(student.getEnrollmentDate());
        notesArea.setText(student.getNotes());
    }
    
    private boolean validateFields() {
        StringBuilder errors = new StringBuilder();
        
        if (nameField.getText().trim().isEmpty()) {
            errors.append("• Full Name is required\n");
        }
        if (studentIdField.getText().trim().isEmpty()) {
            errors.append("• Student ID is required\n");
        }
        if (emailField.getText().trim().isEmpty()) {
            errors.append("• Email is required\n");
        } else if (!emailField.getText().contains("@")) {
            errors.append("• Email must be valid\n");
        }
        if (enrollmentDatePicker.getValue() == null) {
            errors.append("• Enrollment Date is required\n");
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
    
    private StudentData createStudentFromFields() {
        return new StudentData(
            nameField.getText().trim(),
            studentIdField.getText().trim(),
            emailField.getText().trim(),
            phoneField.getText().trim(),
            departmentField.getText().trim(),
            programComboBox.getValue(),
            enrollmentDatePicker.getValue(),
            notesArea.getText().trim()
        );
    }
    
    public static Optional<StudentData> showAddDialog() {
        AddEditStudentDialog dialog = new AddEditStudentDialog(null);
        return dialog.showAndWait();
    }
    
    public static Optional<StudentData> showEditDialog(StudentData student) {
        AddEditStudentDialog dialog = new AddEditStudentDialog(student);
        return dialog.showAndWait();
    }
}
