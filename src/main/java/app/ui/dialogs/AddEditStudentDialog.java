package app.ui.dialogs;

import app.entities.Student;
import app.services.StudentService;
import app.services.ConfigService;
import app.utils.ValidationUtils;
import app.ui.FontSizeManager;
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
        
        // Apply font sizes
        FontSizeManager.getInstance().applyFontSizes(mainContent);
        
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
        
        // Student ID validation (sanitization only)
        String studentId = ValidationUtils.sanitize(studentIdField.getText());
        if (!ValidationUtils.isNotEmpty(studentId)) {
            errors.append("• Student ID is required\n");
        } else {
            // Check for duplicate student ID - optimized query
            Student existingWithId = studentService.findByStudentId(studentId);
            boolean isDuplicate = existingWithId != null && 
                (!isEditMode || !existingWithId.getId().equals(existingStudent.getId()));
            if (isDuplicate) {
                errors.append(String.format(
                    "• Student ID already exists (ID: %s - %s %s)\n" +
                    "  This student is already registered in the system.\n",
                    existingWithId.getStudentId(),
                    existingWithId.getName(),
                    existingWithId.getSurname()
                ));
            }
        }
        
        // Name validation (sanitization only)
        String firstName = ValidationUtils.sanitize(nameField.getText());
        if (!ValidationUtils.isNotEmpty(firstName)) {
            errors.append("• First Name is required\n");
        }
        
        // Surname validation (sanitization only)
        String surname = ValidationUtils.sanitize(surnameField.getText());
        if (!ValidationUtils.isNotEmpty(surname)) {
            errors.append("• Surname is required\n");
        }
        
        // University Email validation
        String uniEmail = ValidationUtils.sanitizeEmail(uniEmailField.getText());
        if (!ValidationUtils.isNotEmpty(uniEmail)) {
            errors.append("• University Email is required\n");
        } else if (!ValidationUtils.isValidEmail(uniEmail)) {
            errors.append("• University Email must be a valid email address\n");
        }
        
        // Private Email validation (optional)
        String privateEmail = ValidationUtils.sanitizeEmail(privateEmailField.getText());
        if (ValidationUtils.isNotEmpty(privateEmail) && !ValidationUtils.isValidEmail(privateEmail)) {
            errors.append("• Private Email must be a valid email address\n");
        }
        
        // Phone validation (optional)
        String phone = ValidationUtils.sanitizePhone(phoneField.getText());
        if (ValidationUtils.isNotEmpty(phone) && !ValidationUtils.isValidPhone(phone)) {
            errors.append("• Phone number format is invalid (min 7 digits)\n");
        }
        
        // Postal Address validation (sanitization only, optional)
        String postalAddress = ValidationUtils.sanitize(postalAddressField.getText());
        
        // Date of Birth validation
        if (dobPicker.getValue() == null) {
            errors.append("• Date of Birth is required\n");
        } else if (!ValidationUtils.isValidPastDate(dobPicker.getValue())) {
            errors.append("• Date of Birth cannot be in the future\n");
        }
        
        // Birth Place validation (sanitization only)
        String birthPlace = ValidationUtils.sanitize(birthPlaceField.getText());
        if (!ValidationUtils.isNotEmpty(birthPlace)) {
            errors.append("• Birth Place is required\n");
        }
        
        // Degree validation
        if (degreeField.getValue() == null || degreeField.getValue().trim().isEmpty()) {
            errors.append("• Degree is required\n");
        }
        
        // Field of Study validation
        if (fieldOfStudyField.getValue() == null || fieldOfStudyField.getValue().trim().isEmpty()) {
            errors.append("• Field of Study is required\n");
        }
        
        // Examination Regulations validation (sanitization only)
        String examRegulations = ValidationUtils.sanitize(examinationRegulationsField.getText());
        if (!ValidationUtils.isNotEmpty(examRegulations)) {
            errors.append("• Examination Regulations is required\n");
        }
        
        if (errors.length() > 0) {
            app.services.DesktopNotificationService.getInstance()
                .notifyImportExport("Student Validation", "failed", 
                    "Please correct the following errors:\n" + errors.toString());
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
        
        // Set sanitized values
        student.setStudentId(ValidationUtils.sanitize(studentIdField.getText()));
        student.setName(ValidationUtils.sanitize(nameField.getText()));
        student.setSurname(ValidationUtils.sanitize(surnameField.getText()));
        student.setUniEmail(ValidationUtils.sanitizeEmail(uniEmailField.getText()));
        
        // Optional fields - only set if not empty after sanitization
        String privateEmail = ValidationUtils.sanitizeEmail(privateEmailField.getText());
        if (!privateEmail.isEmpty()) {
            student.setPrivateEmail(privateEmail);
        } else {
            student.setPrivateEmail(null);
        }
        
        String phone = ValidationUtils.sanitizePhone(phoneField.getText());
        if (!phone.isEmpty()) {
            student.setPhone(phone);
        } else {
            student.setPhone(null);
        }
        
        String postalAddress = ValidationUtils.sanitize(postalAddressField.getText());
        if (!postalAddress.isEmpty()) {
            student.setPostalAddress(postalAddress);
        } else {
            student.setPostalAddress(null);
        }
        
        student.setDob(dobPicker.getValue());
        student.setBirthPlace(ValidationUtils.sanitize(birthPlaceField.getText()));
        student.setDegree(ValidationUtils.sanitize(degreeField.getValue()));
        student.setFieldOfStudy(ValidationUtils.sanitize(fieldOfStudyField.getValue()));
        student.setExaminationRegulations(ValidationUtils.sanitize(examinationRegulationsField.getText()));
        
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
