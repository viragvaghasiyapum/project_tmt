package app.ui.dialogs;

import app.entities.Student;
import app.services.StudentService;
import app.services.ConfigService;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public class AddEditStudentDialog extends Dialog<Student> {
    
    private StudentService studentService;
    private ConfigService configService;
    
    // Input fields
    private TextField studentIdField;
    private TextField nameField;
    private TextField surnameField;
    private TextField uniEmailField;
    private TextField privateEmailField;
    private TextField phoneField;
    private TextField postalAddressField;
    private DatePicker dobPicker;
    private TextField birthPlaceField;
    private ComboBox<String> degreeField;
    private ComboBox<String> fieldOfStudyField;
    private TextField examinationRegulationsField;
    
    private Student existingStudent;
    private boolean isEditMode;
    
    public AddEditStudentDialog(Student student) {
        this.existingStudent = student;
        this.isEditMode = student != null;
        this.studentService = new StudentService();
        this.configService = new ConfigService();
        
        setTitle(isEditMode ? "Edit Student" : "Add New Student");
        setHeaderText(isEditMode ? "Edit student details" : "Create a new student record");
        
        DialogPane dialogPane = getDialogPane();
        dialogPane.getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        dialogPane.setPrefWidth(600);
        
        ScrollPane scrollPane = new ScrollPane();
        scrollPane.setFitToWidth(true);
        scrollPane.setPrefHeight(500);
        
        VBox mainContent = createForm();
        scrollPane.setContent(mainContent);
        dialogPane.setContent(scrollPane);
        
        // Populate fields if editing
        if (isEditMode) {
            populateFields(student);
        }
        
        // Convert the result when OK is clicked
        setResultConverter(dialogButton -> {
            if (dialogButton == ButtonType.OK) {
                if (validateFields()) {
                    Student s = createStudentFromFields();
                    if (s != null) {
                        studentService.save(s);
                        return s;
                    }
                }
            }
            return null;
        });
    }
    
    private VBox createForm() {
        VBox mainBox = new VBox(15);
        mainBox.setPadding(new Insets(20));
        
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(15);
        
        int row = 0;
        
        // Student ID
        Label idLabel = new Label("Student ID:*");
        studentIdField = new TextField();
        studentIdField.setPromptText("Enter student ID (e.g., matriculation number)");
        studentIdField.setPrefWidth(450);
        grid.add(idLabel, 0, row);
        grid.add(studentIdField, 1, row++);
        
        // Name
        Label nameLabel = new Label("First Name:*");
        nameField = new TextField();
        nameField.setPromptText("Enter first name");
        nameField.setPrefWidth(450);
        grid.add(nameLabel, 0, row);
        grid.add(nameField, 1, row++);
        
        // Surname
        Label surnameLabel = new Label("Surname:*");
        surnameField = new TextField();
        surnameField.setPromptText("Enter surname");
        surnameField.setPrefWidth(450);
        grid.add(surnameLabel, 0, row);
        grid.add(surnameField, 1, row++);
        
        // University Email
        Label uniEmailLabel = new Label("University Email:*");
        uniEmailField = new TextField();
        uniEmailField.setPromptText("student@uni-marburg.de");
        uniEmailField.setPrefWidth(450);
        grid.add(uniEmailLabel, 0, row);
        grid.add(uniEmailField, 1, row++);
        
        // Private Email
        Label privateEmailLabel = new Label("Private Email:");
        privateEmailField = new TextField();
        privateEmailField.setPromptText("student@gmail.com");
        privateEmailField.setPrefWidth(450);
        grid.add(privateEmailLabel, 0, row);
        grid.add(privateEmailField, 1, row++);
        
        // Phone
        Label phoneLabel = new Label("Phone:");
        phoneField = new TextField();
        phoneField.setPromptText("+49 123 456789");
        phoneField.setPrefWidth(450);
        grid.add(phoneLabel, 0, row);
        grid.add(phoneField, 1, row++);
        
        // Postal Address
        Label postalAddressLabel = new Label("Postal Address:");
        postalAddressField = new TextField();
        postalAddressField.setPromptText("Street, City, Postal Code");
        postalAddressField.setPrefWidth(450);
        grid.add(postalAddressLabel, 0, row);
        grid.add(postalAddressField, 1, row++);
        
        // Date of Birth
        Label dobLabel = new Label("Date of Birth:*");
        dobPicker = new DatePicker();
        dobPicker.setPromptText("DD.MM.YYYY");
        dobPicker.setPrefWidth(450);
        grid.add(dobLabel, 0, row);
        grid.add(dobPicker, 1, row++);
        
        // Birth Place
        Label birthPlaceLabel = new Label("Birth Place:*");
        birthPlaceField = new TextField();
        birthPlaceField.setPromptText("City, Country");
        birthPlaceField.setPrefWidth(450);
        grid.add(birthPlaceLabel, 0, row);
        grid.add(birthPlaceField, 1, row++);
        
        // Degree
        Label degreeLabel = new Label("Degree:*");
        degreeField = new ComboBox<>();
        degreeField.setEditable(true);
        degreeField.setPromptText("e.g., Bachelor, Master, PhD");
        degreeField.getItems().addAll(configService.getDropdownValues("degree"));
        degreeField.setPrefWidth(450);
        grid.add(degreeLabel, 0, row);
        grid.add(degreeField, 1, row++);
        
        // Field of Study
        Label fieldOfStudyLabel = new Label("Field of Study:*");
        fieldOfStudyField = new ComboBox<>();
        fieldOfStudyField.setEditable(true);
        fieldOfStudyField.setPromptText("e.g., Computer Science, Mathematics");
        fieldOfStudyField.getItems().addAll(configService.getDropdownValues("field_of_study"));
        fieldOfStudyField.setPrefWidth(450);
        grid.add(fieldOfStudyLabel, 0, row);
        grid.add(fieldOfStudyField, 1, row++);
        
        // Examination Regulations
        Label examinationRegulationsLabel = new Label("Examination Regulations:*");
        examinationRegulationsField = new TextField();
        examinationRegulationsField.setPromptText("e.g., PO 2020, PO 2023");
        examinationRegulationsField.setPrefWidth(450);
        grid.add(examinationRegulationsLabel, 0, row);
        grid.add(examinationRegulationsField, 1, row++);
        
        mainBox.getChildren().add(grid);
        
        return mainBox;
    }
    
    private void populateFields(Student student) {
        if (student.getStudentId() != null) {
            studentIdField.setText(student.getStudentId());
        }
        nameField.setText(student.getName());
        surnameField.setText(student.getSurname());
        uniEmailField.setText(student.getUniEmail());
        
        if (student.getPrivateEmail() != null) {
            privateEmailField.setText(student.getPrivateEmail());
        }
        if (student.getPhone() != null) {
            phoneField.setText(student.getPhone());
        }
        if (student.getPostalAddress() != null) {
            postalAddressField.setText(student.getPostalAddress());
        }
        if (student.getDob() != null) {
            dobPicker.setValue(student.getDob());
        }
        if (student.getBirthPlace() != null) {
            birthPlaceField.setText(student.getBirthPlace());
        }
        if (student.getDegree() != null) {
            degreeField.setValue(student.getDegree());
        }
        if (student.getFieldOfStudy() != null) {
            fieldOfStudyField.setValue(student.getFieldOfStudy());
        }
        if (student.getExaminationRegulations() != null) {
            examinationRegulationsField.setText(student.getExaminationRegulations());
        }
    }
    
    private boolean validateFields() {
        StringBuilder errors = new StringBuilder();
        
        if (studentIdField.getText().trim().isEmpty()) {
            errors.append("• Student ID is required\n");
        } else {
            // Check for duplicate student ID
            String studentId = studentIdField.getText().trim();
            List<Student> allStudents = studentService.getAll();
            boolean isDuplicate = allStudents.stream()
                .filter(s -> !isEditMode || !s.getId().equals(existingStudent.getId()))
                .anyMatch(s -> studentId.equals(s.getStudentId()));
            if (isDuplicate) {
                errors.append("• Student ID already exists\n");
            }
        }
        if (nameField.getText().trim().isEmpty()) {
            errors.append("• First Name is required\n");
        }
        if (surnameField.getText().trim().isEmpty()) {
            errors.append("• Surname is required\n");
        }
        if (uniEmailField.getText().trim().isEmpty()) {
            errors.append("• University Email is required\n");
        }
        if (dobPicker.getValue() == null) {
            errors.append("• Date of Birth is required\n");
        }
        if (birthPlaceField.getText().trim().isEmpty()) {
            errors.append("• Birth Place is required\n");
        }
        if (degreeField.getValue() == null || degreeField.getValue().trim().isEmpty()) {
            errors.append("• Degree is required\n");
        }
        if (fieldOfStudyField.getValue() == null || fieldOfStudyField.getValue().trim().isEmpty()) {
            errors.append("• Field of Study is required\n");
        }
        if (examinationRegulationsField.getText().trim().isEmpty()) {
            errors.append("• Examination Regulations is required\n");
        }
        
        if (errors.length() > 0) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Validation Error");
            alert.setHeaderText("Please correct the following errors:");
            alert.setContentText(errors.toString());
            alert.showAndWait();
            return false;
        }
        
        return true;
    }
    
    private Student createStudentFromFields() {
        Student student;
        
        if (isEditMode) {
            student = existingStudent;
        } else {
            student = new Student();
        }
        
        // Set Student ID
        student.setStudentId(studentIdField.getText().trim());
        
        student.setName(nameField.getText().trim());
        student.setSurname(surnameField.getText().trim());
        student.setUniEmail(uniEmailField.getText().trim());
        
        if (!privateEmailField.getText().trim().isEmpty()) {
            student.setPrivateEmail(privateEmailField.getText().trim());
        }
        if (!phoneField.getText().trim().isEmpty()) {
            student.setPhone(phoneField.getText().trim());
        }
        if (!postalAddressField.getText().trim().isEmpty()) {
            student.setPostalAddress(postalAddressField.getText().trim());
        }
        
        student.setDob(dobPicker.getValue());
        student.setBirthPlace(birthPlaceField.getText().trim());
        student.setDegree(degreeField.getValue().trim());
        student.setFieldOfStudy(fieldOfStudyField.getValue().trim());
        student.setExaminationRegulations(examinationRegulationsField.getText().trim());
        
        return student;
    }
    
    public static Optional<Student> showAddDialog() {
        AddEditStudentDialog dialog = new AddEditStudentDialog(null);
        return dialog.showAndWait();
    }
    
    public static Optional<Student> showEditDialog(Student student) {
        AddEditStudentDialog dialog = new AddEditStudentDialog(student);
        return dialog.showAndWait();
    }
}
