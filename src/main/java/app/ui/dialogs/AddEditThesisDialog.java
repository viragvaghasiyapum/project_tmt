package app.ui.dialogs;

import app.entities.Thesis;
import app.entities.Student;
import app.services.StudentService;
import app.services.ThesisService;
import app.services.ConfigService;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class AddEditThesisDialog extends Dialog<Thesis> {
    
    // Services
    private ThesisService thesisService;
    private StudentService studentService;
    private ConfigService configService;
    
    // All students list for filtering
    private List<Student> allStudents;
    
    // Student fields - for selection or creation
    private RadioButton selectExistingStudentRadio;
    private RadioButton createNewStudentRadio;
    private ComboBox<Student> studentComboBox;
    private VBox newStudentFields;
    
    // New student input fields
    private TextField newStudentStudentIdField;
    private TextField newStudentNameField;
    private TextField newStudentSurnameField;
    private TextField newStudentUniEmailField;
    private TextField newStudentPrivateEmailField;
    private TextField newStudentPhoneField;
    private TextField newStudentPostalAddressField;
    private DatePicker newStudentDobPicker;
    private TextField newStudentBirthPlaceField;
    private ComboBox<String> newStudentDegreeField;
    private ComboBox<String> newStudentFieldOfStudyField;
    private TextField newStudentExaminationRegulationsField;
    
    // Thesis fields (matching database schema exactly)
    private TextArea titleField;
    private ComboBox<String> examinerField;
    private ComboBox<String> reviewerField;
    private DatePicker startDatePicker;
    private DatePicker endDatePicker;
    private DatePicker submittedDatePicker;
    private ComboBox<String> preferredLangComboBox;
    private CheckBox alumniParticipationCheck;
    private CheckBox requirementMetCheck;
    private TextArea commentField;
    
    private Thesis existingThesis;
    private boolean isEditMode;
    
    public AddEditThesisDialog(Thesis thesis) {
        this.existingThesis = thesis;
        this.isEditMode = thesis != null;
        this.studentService = new StudentService();
        this.thesisService = new ThesisService();
        this.configService = new ConfigService();
        
        setTitle(isEditMode ? "Edit Thesis" : "Add New Thesis");
        setHeaderText(isEditMode ? "Edit thesis registration details" : "Create a new thesis registration");
        
        DialogPane dialogPane = getDialogPane();
        dialogPane.getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        dialogPane.setPrefWidth(750);
        
        ScrollPane scrollPane = new ScrollPane();
        scrollPane.setFitToWidth(true);
        scrollPane.setPrefHeight(650);
        
        VBox mainContent = createForm();
        scrollPane.setContent(mainContent);
        dialogPane.setContent(scrollPane);

        // Load students
        loadStudents();
        
        // If editing, populate fields
        if (isEditMode) {
            populateFields(thesis);
            // Disable student selection in edit mode
            selectExistingStudentRadio.setDisable(true);
            createNewStudentRadio.setDisable(true);
            studentComboBox.setDisable(true);
            newStudentFields.setDisable(true);
        } else {
            // Set defaults for new thesis
            startDatePicker.setValue(LocalDate.now());
            preferredLangComboBox.setValue("DE");
            createNewStudentRadio.setSelected(true);
            toggleStudentInputMode();
        }
        
        // Convert the result when OK is clicked
        setResultConverter(dialogButton -> {
            if (dialogButton == ButtonType.OK) {
                if (validateFields()) {
                    Thesis t = createThesisFromFields();
                    if (t != null) {
                        // Track if this is a new thesis or submitted thesis
                        boolean isNewThesis = !isEditMode;
                        boolean wasNotSubmitted = isEditMode && existingThesis.getSubmittedDate() == null;
                        boolean isNowSubmitted = t.getSubmittedDate() != null;
                        
                        thesisService.save(t);
                        
                        // Email notifications will be sent by EmailSchedulerService
                        
                        return t;
                    }
                }
            }
            return null;
        });
    }
    
    private VBox createForm() {
        VBox mainBox = new VBox(15);
        mainBox.setPadding(new Insets(20));
        
        // Section 1: Student Information
        mainBox.getChildren().add(createSectionHeader("Student Information"));
        mainBox.getChildren().add(createStudentSection());
        
        // Section 2: Thesis Details
        mainBox.getChildren().add(createSectionHeader("Thesis Details"));
        mainBox.getChildren().add(createThesisDetailsSection());
        
        // Section 3: Supervision
        mainBox.getChildren().add(createSectionHeader("Supervision"));
        mainBox.getChildren().add(createSupervisionSection());
        
        // Section 4: Timeline
        mainBox.getChildren().add(createSectionHeader("Timeline"));
        mainBox.getChildren().add(createTimelineSection());
        
        // Section 5: Additional Requirements
        mainBox.getChildren().add(createSectionHeader("Admission Requirements"));
        mainBox.getChildren().add(createRequirementsSection());
        
        // Section 6: Alumni Participation
        mainBox.getChildren().add(createSectionHeader("Alumni Participation (Optional)"));
        mainBox.getChildren().add(createAlumniSection());
        
        // Section 6: Comments
        mainBox.getChildren().add(createSectionHeader("Comments"));
        mainBox.getChildren().add(createCommentsSection());
        
        return mainBox;
    }
    
    private Label createSectionHeader(String text) {
        Label header = new Label(text);
        header.setFont(Font.font("System", FontWeight.BOLD, 14));
        header.setStyle("-fx-text-fill: #2c3e50;");
        return header;
    }
    
    private VBox createStudentSection() {
        VBox vbox = new VBox(10);
        
        // Radio buttons for selection mode
        ToggleGroup studentToggle = new ToggleGroup();
        selectExistingStudentRadio = new RadioButton("Select existing student");
        createNewStudentRadio = new RadioButton("Create new student");
        selectExistingStudentRadio.setToggleGroup(studentToggle);
        createNewStudentRadio.setToggleGroup(studentToggle);
        
        selectExistingStudentRadio.setOnAction(e -> toggleStudentInputMode());
        createNewStudentRadio.setOnAction(e -> toggleStudentInputMode());
        
        vbox.getChildren().addAll(selectExistingStudentRadio, createNewStudentRadio);
        
        // Existing student selection
        studentComboBox = new ComboBox<>();
        studentComboBox.setPrefWidth(500);
        studentComboBox.setPromptText("Type to search or select a student");
        studentComboBox.setEditable(true);
        studentComboBox.setButtonCell(new StudentListCell());
        studentComboBox.setCellFactory(listView -> new StudentListCell());
        
        // Add converter to handle editable ComboBox properly
        studentComboBox.setConverter(new javafx.util.StringConverter<Student>() {
            @Override
            public String toString(Student student) {
                return student == null ? "" : student.toString();
            }
            
            @Override
            public Student fromString(String string) {
                // Return the selected item if the string matches
                Student selected = studentComboBox.getSelectionModel().getSelectedItem();
                if (selected != null && selected.toString().equals(string)) {
                    return selected;
                }
                // Try to find matching student in items
                for (Student student : studentComboBox.getItems()) {
                    if (student.toString().equals(string)) {
                        return student;
                    }
                }
                return null;
            }
        });
        
        setupStudentComboBoxFiltering();
        vbox.getChildren().add(studentComboBox);
        
        // New student fields container
        newStudentFields = new VBox(10);
        GridPane newStudentGrid = new GridPane();
        newStudentGrid.setHgap(10);
        newStudentGrid.setVgap(10);
        
        int row = 0;
        
        // Student ID
        Label idLabel = new Label("Student ID:*");
        newStudentStudentIdField = new TextField();
        newStudentStudentIdField.setPromptText("Enter student ID (e.g., matriculation number)");
        newStudentStudentIdField.setPrefWidth(500);
        newStudentGrid.add(idLabel, 0, row);
        newStudentGrid.add(newStudentStudentIdField, 1, row++);
        
        // Name
        Label nameLabel = new Label("First Name:*");
        newStudentNameField = new TextField();
        newStudentNameField.setPromptText("Enter first name");
        newStudentNameField.setPrefWidth(500);
        newStudentGrid.add(nameLabel, 0, row);
        newStudentGrid.add(newStudentNameField, 1, row++);
        
        // Surname
        Label surnameLabel = new Label("Surname:*");
        newStudentSurnameField = new TextField();
        newStudentSurnameField.setPromptText("Enter surname");
        newStudentSurnameField.setPrefWidth(500);
        newStudentGrid.add(surnameLabel, 0, row);
        newStudentGrid.add(newStudentSurnameField, 1, row++);
        
        // University Email
        Label uniEmailLabel = new Label("University Email:*");
        newStudentUniEmailField = new TextField();
        newStudentUniEmailField.setPromptText("student@uni-marburg.de");
        newStudentUniEmailField.setPrefWidth(500);
        newStudentGrid.add(uniEmailLabel, 0, row);
        newStudentGrid.add(newStudentUniEmailField, 1, row++);
        
        // Private Email
        Label privateEmailLabel = new Label("Private Email:");
        newStudentPrivateEmailField = new TextField();
        newStudentPrivateEmailField.setPromptText("student@gmail.com");
        newStudentPrivateEmailField.setPrefWidth(500);
        newStudentGrid.add(privateEmailLabel, 0, row);
        newStudentGrid.add(newStudentPrivateEmailField, 1, row++);
        
        // Phone
        Label phoneLabel = new Label("Phone:");
        newStudentPhoneField = new TextField();
        newStudentPhoneField.setPromptText("+49 123 456789");
        newStudentPhoneField.setPrefWidth(500);
        newStudentGrid.add(phoneLabel, 0, row);
        newStudentGrid.add(newStudentPhoneField, 1, row++);
        
        // Postal Address
        Label postalAddressLabel = new Label("Postal Address:");
        newStudentPostalAddressField = new TextField();
        newStudentPostalAddressField.setPromptText("Street, City, Postal Code");
        newStudentPostalAddressField.setPrefWidth(500);
        newStudentGrid.add(postalAddressLabel, 0, row);
        newStudentGrid.add(newStudentPostalAddressField, 1, row++);
        
        // Date of Birth
        Label dobLabel = new Label("Date of Birth:*");
        newStudentDobPicker = new DatePicker();
        newStudentDobPicker.setPromptText("DD/MM/YYYY");
        newStudentDobPicker.setPrefWidth(500);
        newStudentGrid.add(dobLabel, 0, row);
        newStudentGrid.add(newStudentDobPicker, 1, row++);
        
        // Birth Place
        Label birthPlaceLabel = new Label("Birth Place:*");
        newStudentBirthPlaceField = new TextField();
        newStudentBirthPlaceField.setPromptText("City, Country");
        newStudentBirthPlaceField.setPrefWidth(500);
        newStudentGrid.add(birthPlaceLabel, 0, row);
        newStudentGrid.add(newStudentBirthPlaceField, 1, row++);
        
        // Degree
        Label degreeLabel = new Label("Degree:*");
        newStudentDegreeField = new ComboBox<>();
        newStudentDegreeField.setEditable(true);
        newStudentDegreeField.setPromptText("e.g., Bachelor, Master, PhD");
        newStudentDegreeField.getItems().addAll(configService.getDropdownValues("degree"));
        newStudentDegreeField.setPrefWidth(500);
        newStudentGrid.add(degreeLabel, 0, row);
        newStudentGrid.add(newStudentDegreeField, 1, row++);
        
        // Field of Study
        Label fieldOfStudyLabel = new Label("Field of Study:*");
        newStudentFieldOfStudyField = new ComboBox<>();
        newStudentFieldOfStudyField.setEditable(true);
        newStudentFieldOfStudyField.setPromptText("e.g., Computer Science, Mathematics");
        newStudentFieldOfStudyField.getItems().addAll(configService.getDropdownValues("field_of_study"));
        newStudentFieldOfStudyField.setPrefWidth(500);
        newStudentGrid.add(fieldOfStudyLabel, 0, row);
        newStudentGrid.add(newStudentFieldOfStudyField, 1, row++);
        
        // Examination Regulations
        Label examinationRegulationsLabel = new Label("Examination Regulations:*");
        newStudentExaminationRegulationsField = new TextField();
        newStudentExaminationRegulationsField.setPromptText("e.g., Since Summer 2018, Since Winter 2023/24");
        newStudentExaminationRegulationsField.setPrefWidth(500);
        newStudentGrid.add(examinationRegulationsLabel, 0, row);
        newStudentGrid.add(newStudentExaminationRegulationsField, 1, row++);
        
        newStudentFields.getChildren().add(newStudentGrid);
        vbox.getChildren().add(newStudentFields);
        
        return vbox;
    }
    
    private GridPane createThesisDetailsSection() {
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        
        int row = 0;
        
        // Title
        Label titleLabel = new Label("Title:*");
        titleField = new TextArea();
        titleField.setPromptText("Enter the full thesis title");
        titleField.setPrefRowCount(3);
        titleField.setPrefWidth(500);
        titleField.setWrapText(true);
        grid.add(titleLabel, 0, row);
        grid.add(titleField, 1, row++);
        
        // Preferred Language
        Label preferredLangLabel = new Label("Preferred Language:*");
        preferredLangComboBox = new ComboBox<>();
        preferredLangComboBox.setEditable(true);
        preferredLangComboBox.getItems().addAll(configService.getDropdownValues("language"));
        if (!preferredLangComboBox.getItems().isEmpty()) {
            preferredLangComboBox.setValue(preferredLangComboBox.getItems().get(0));
        }
        preferredLangComboBox.setPrefWidth(500);
        grid.add(preferredLangLabel, 0, row);
        grid.add(preferredLangComboBox, 1, row++);
        
        return grid;
    }
    
    private GridPane createSupervisionSection() {
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        
        int row = 0;
        
        // Examiner
        Label examinerLabel = new Label("Examiner:*");
        examinerField = new ComboBox<>();
        examinerField.setEditable(true);
        examinerField.setPromptText("e.g., Prof. Dr. Max Mustermann");
        examinerField.getItems().addAll(configService.getDropdownValues("examiner"));
        examinerField.setPrefWidth(500);
        grid.add(examinerLabel, 0, row);
        grid.add(examinerField, 1, row++);
        
        // Reviewer
        Label reviewerLabel = new Label("Reviewer:*");
        reviewerField = new ComboBox<>();
        reviewerField.setEditable(true);
        reviewerField.setPromptText("e.g., Dr. Maria Schmidt");
        reviewerField.getItems().addAll(configService.getDropdownValues("reviewer"));
        reviewerField.setPrefWidth(500);
        grid.add(reviewerLabel, 0, row);
        grid.add(reviewerField, 1, row++);
        
        return grid;
    }
    
    private GridPane createTimelineSection() {
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        
        int row = 0;
        
        // Start Date
        Label startDateLabel = new Label("Start Date:*");
        startDatePicker = new DatePicker();
        startDatePicker.setPromptText("DD/MM/YYYY");
        startDatePicker.setPrefWidth(500);
        grid.add(startDateLabel, 0, row);
        grid.add(startDatePicker, 1, row++);
        
        // End Date
        Label endDateLabel = new Label("End Date:");
        endDatePicker = new DatePicker();
        endDatePicker.setPromptText("Expected or actual completion date");
        endDatePicker.setPrefWidth(500);
        grid.add(endDateLabel, 0, row);
        grid.add(endDatePicker, 1, row++);
        
        // Submitted Date
        Label submittedDateLabel = new Label("Submitted Date:");
        submittedDatePicker = new DatePicker();
        submittedDatePicker.setPromptText("Date when thesis was submitted");
        submittedDatePicker.setPrefWidth(500);
        grid.add(submittedDateLabel, 0, row);
        grid.add(submittedDatePicker, 1, row++);
        
        return grid;
    }
    
    private GridPane createRequirementsSection() {
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(15);
        
        int row = 0;
        
        requirementMetCheck = new CheckBox("All Requirements Met");
        grid.add(requirementMetCheck, 0, row++, 2, 1);
        
        return grid;
    }
    
    private GridPane createAlumniSection() {
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(15);
        
        int row = 0;
        
        alumniParticipationCheck = new CheckBox("Participate in Alumni Program");
        grid.add(alumniParticipationCheck, 0, row++, 2, 1);
        
        return grid;
    }
    
    private GridPane createCommentsSection() {
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        
        int row = 0;
        
        // Comment
        Label commentLabel = new Label("Comments:");
        commentField = new TextArea();
        commentField.setPromptText("Additional notes, requirements, or special considerations");
        commentField.setPrefRowCount(4);
        commentField.setPrefWidth(500);
        commentField.setWrapText(true);
        grid.add(commentLabel, 0, row);
        grid.add(commentField, 1, row++);
        
        return grid;
    }
    
    private void toggleStudentInputMode() {
        boolean selectExisting = selectExistingStudentRadio.isSelected();
        studentComboBox.setVisible(selectExisting);
        studentComboBox.setManaged(selectExisting);
        newStudentFields.setVisible(!selectExisting);
        newStudentFields.setManaged(!selectExisting);
    }
    
    private void loadStudents() {
        allStudents = studentService.getAll();
        studentComboBox.getItems().setAll(allStudents);
    }
    
    private void setupStudentComboBoxFiltering() {
        studentComboBox.getEditor().textProperty().addListener((obs, oldValue, newValue) -> {
            // Skip filtering when a student is selected (to avoid infinite loop)
            Student selectedItem = studentComboBox.getSelectionModel().getSelectedItem();
            if (selectedItem != null && newValue != null && newValue.equals(selectedItem.toString())) {
                return;
            }
            
            if (newValue == null || newValue.isEmpty()) {
                studentComboBox.getItems().setAll(allStudents);
                studentComboBox.hide();
            } else {
                String filterText = newValue.toLowerCase();
                List<Student> filtered = new ArrayList<>();
                
                for (Student student : allStudents) {
                    String studentText = student.toString().toLowerCase();
                    if (studentText.contains(filterText)) {
                        filtered.add(student);
                    }
                }
                
                studentComboBox.getItems().setAll(filtered);
                
                if (!filtered.isEmpty() && !studentComboBox.isShowing()) {
                    studentComboBox.show();
                }
            }
        });
    }
    
    private void populateFields(Thesis thesis) {
        if (thesis.getStudent() != null) {
            studentComboBox.setValue(thesis.getStudent());
            selectExistingStudentRadio.setSelected(true);
            toggleStudentInputMode();
        }
        
        if (thesis.getTitle() != null) {
            titleField.setText(thesis.getTitle());
        }
        
        if (thesis.getExaminer() != null) {
            examinerField.setValue(thesis.getExaminer());
        }
        if (thesis.getReviewer() != null) {
            reviewerField.setValue(thesis.getReviewer());
        }
        
        if (thesis.getStartDate() != null) {
            startDatePicker.setValue(thesis.getStartDate());
        }
        if (thesis.getEndDate() != null) {
            endDatePicker.setValue(thesis.getEndDate());
        }
        if (thesis.getSubmittedDate() != null) {
            submittedDatePicker.setValue(thesis.getSubmittedDate());
        }
        
        if (thesis.getPreferredLang() != null) {
            preferredLangComboBox.setValue(thesis.getPreferredLang());
        }
        if (thesis.getAlumniParticipation() != null) {
            alumniParticipationCheck.setSelected(thesis.getAlumniParticipation());
        }
        if (thesis.getRequirementMet() != null) {
            requirementMetCheck.setSelected(thesis.getRequirementMet());
        }
        
        if (thesis.getComment() != null) {
            commentField.setText(thesis.getComment());
        }
    }
    
    private boolean validateFields() {
        StringBuilder errors = new StringBuilder();
        
        // Student validation
        if (selectExistingStudentRadio.isSelected()) {
            if (studentComboBox.getValue() == null) {
                errors.append("• Student selection is required\n");
            }
        } else {
            // Validate new student fields
            if (newStudentStudentIdField.getText().trim().isEmpty()) {
                errors.append("• Student ID is required\n");
            } else {
                // Check for duplicate student ID
                String studentId = newStudentStudentIdField.getText().trim();
                List<Student> allStudents = studentService.getAll();
                boolean isDuplicate = allStudents.stream()
                    .anyMatch(s -> studentId.equals(s.getStudentId()));
                if (isDuplicate) {
                    errors.append("• Student ID already exists\n");
                }
            }
            if (newStudentNameField.getText().trim().isEmpty()) {
                errors.append("• Student First Name is required\n");
            }
            if (newStudentSurnameField.getText().trim().isEmpty()) {
                errors.append("• Student Surname is required\n");
            }
            if (newStudentUniEmailField.getText().trim().isEmpty()) {
                errors.append("• Student University Email is required\n");
            } else if (!newStudentUniEmailField.getText().trim().matches("^[A-Za-z0-9+_.-]+@(.+)$")) {
                errors.append("• Student University Email must be a valid email address\n");
            }
            if (newStudentDegreeField.getValue() == null || newStudentDegreeField.getValue().trim().isEmpty()) {
                errors.append("• Student Degree is required\n");
            }
            if (newStudentFieldOfStudyField.getValue() == null || newStudentFieldOfStudyField.getValue().trim().isEmpty()) {
                errors.append("• Student Field of Study is required\n");
            }
            if (newStudentExaminationRegulationsField.getText().trim().isEmpty()) {
                errors.append("• Student Examination Regulations is required\n");
            }
            if (newStudentDobPicker.getValue() == null) {
                errors.append("• Student Date of Birth is required\n");
            }
            if (newStudentBirthPlaceField.getText().trim().isEmpty()) {
                errors.append("• Student Birth Place is required\n");
            }
        }
        
        // Thesis validation
        if (titleField.getText().trim().isEmpty()) {
            errors.append("• Title is required\n");
        }
        if (examinerField.getValue() == null || examinerField.getValue().trim().isEmpty()) {
            errors.append("• Examiner is required\n");
        }
        if (reviewerField.getValue() == null || reviewerField.getValue().trim().isEmpty()) {
            errors.append("• Reviewer is required\n");
        }
        if (startDatePicker.getValue() == null) {
            errors.append("• Start Date is required\n");
        }
        if (preferredLangComboBox.getValue() == null || preferredLangComboBox.getValue().trim().isEmpty()) {
            errors.append("• Preferred Language is required\n");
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
    
    private Thesis createThesisFromFields() {
        Student student;
        
        // Get or create student
        if (selectExistingStudentRadio.isSelected()) {
            // Use getSelectedItem() instead of getValue() for editable ComboBox
            student = studentComboBox.getSelectionModel().getSelectedItem();
            if (student == null) {
                throw new IllegalStateException("Please select a valid student from the dropdown");
            }
        } else {
            // Create new student
            student = new Student();
            student.setStudentId(newStudentStudentIdField.getText().trim());
            student.setName(newStudentNameField.getText().trim());
            student.setSurname(newStudentSurnameField.getText().trim());
            student.setUniEmail(newStudentUniEmailField.getText().trim());
            
            if (!newStudentPrivateEmailField.getText().trim().isEmpty()) {
                student.setPrivateEmail(newStudentPrivateEmailField.getText().trim());
            }
            if (!newStudentPhoneField.getText().trim().isEmpty()) {
                student.setPhone(newStudentPhoneField.getText().trim());
            }
            if (!newStudentPostalAddressField.getText().trim().isEmpty()) {
                student.setPostalAddress(newStudentPostalAddressField.getText().trim());
            }
            student.setDob(newStudentDobPicker.getValue());
            student.setBirthPlace(newStudentBirthPlaceField.getText().trim());
            
            student.setDegree(newStudentDegreeField.getValue().trim());
            student.setFieldOfStudy(newStudentFieldOfStudyField.getValue().trim());
            student.setExaminationRegulations(newStudentExaminationRegulationsField.getText().trim());
            
            // Save student first to get the ID
            try {
                studentService.save(student);
                // Reload to get the persisted student with ID
                List<Student> students = studentService.getAll();
                student = students.stream()
                    .filter(s -> s.getUniEmail().equals(newStudentUniEmailField.getText().trim()))
                    .findFirst()
                    .orElse(student);
            } catch (Exception e) {
                Alert alert = new Alert(Alert.AlertType.ERROR);
                alert.setTitle("Error");
                alert.setHeaderText("Failed to create student");
                alert.setContentText("Could not create student record: " + e.getMessage());
                alert.showAndWait();
                return null;
            }
        }
        
        // Create or update thesis
        Thesis thesis = isEditMode ? existingThesis : new Thesis();
        
        thesis.setStudent(student);
        thesis.setTitle(titleField.getText().trim());
        thesis.setExaminer(examinerField.getValue().trim());
        thesis.setReviewer(reviewerField.getValue().trim());
        thesis.setStartDate(startDatePicker.getValue());
        thesis.setEndDate(endDatePicker.getValue());
        thesis.setSubmittedDate(submittedDatePicker.getValue());
        thesis.setPreferredLang(preferredLangComboBox.getValue());
        thesis.setAlumniParticipation(alumniParticipationCheck.isSelected());
        thesis.setRequirementMet(requirementMetCheck.isSelected());
        
        String comment = commentField.getText().trim();
        thesis.setComment(comment.isEmpty() ? null : comment);
        
        return thesis;
    }
    
    // Custom cell for displaying Student in ComboBox
    private static class StudentListCell extends ListCell<Student> {
        @Override
        protected void updateItem(Student student, boolean empty) {
            super.updateItem(student, empty);
            if (empty || student == null) {
                setText(null);
            } else {
                setText(student.getFullName() + " (" + student.getUniEmail() + ")");
            }
        }
    }
    
    public static Optional<Thesis> showAddDialog() {
        AddEditThesisDialog dialog = new AddEditThesisDialog(null);
        return dialog.showAndWait();
    }
    
    public static Optional<Thesis> showEditDialog(Thesis thesis) {
        AddEditThesisDialog dialog = new AddEditThesisDialog(thesis);
        return dialog.showAndWait();
    }
}
