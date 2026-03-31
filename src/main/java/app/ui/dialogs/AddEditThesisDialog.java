package app.ui.dialogs;

import app.entities.Thesis;
import app.entities.Student;
import app.services.StudentService;
import app.services.ThesisService;
import app.services.ConfigService;
import app.utils.ValidationUtils;
import app.ui.FontSizeManager;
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
    
    // Student fields - for selection or creation
    private RadioButton selectExistingStudentRadio;
    private RadioButton createNewStudentRadio;
    private TextField studentIdSearchField;
    private Button searchStudentButton;
    private VBox studentSearchResultBox;
    private Student foundStudent;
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
        
        // Apply font sizes
        FontSizeManager.getInstance().applyFontSizes(mainContent);
        
        // If editing, populate fields
        if (isEditMode) {
            populateFields(thesis);
            // Disable student selection in edit mode
            selectExistingStudentRadio.setDisable(true);
            createNewStudentRadio.setDisable(true);
            studentIdSearchField.setDisable(true);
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
        
        // Student search by ID
        Label searchLabel = new Label("Search by Student ID:");
        javafx.scene.layout.HBox searchBox = new javafx.scene.layout.HBox(10);
        searchBox.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        
        studentIdSearchField = new TextField();
        studentIdSearchField.setPromptText("Enter exact Student ID...");
        studentIdSearchField.setPrefWidth(400);
        
        searchStudentButton = new Button("Search");
        searchStudentButton.setStyle("-fx-background-color: #4CAF50; -fx-text-fill: white;");
        searchStudentButton.setOnAction(e -> performStudentSearch());
        
        // Allow Enter key to trigger search
        studentIdSearchField.setOnAction(e -> performStudentSearch());
        
        searchBox.getChildren().addAll(studentIdSearchField, searchStudentButton);
        
        // Student result display box
        studentSearchResultBox = new VBox(5);
        studentSearchResultBox.setStyle("-fx-padding: 10; -fx-background-color: #f5f5f5; " +
                                        "-fx-border-color: #ddd; -fx-border-width: 1; " +
                                        "-fx-border-radius: 5; -fx-background-radius: 5;");
        studentSearchResultBox.setVisible(false);
        studentSearchResultBox.setManaged(false);
        
        vbox.getChildren().addAll(searchLabel, searchBox, studentSearchResultBox);
        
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
        studentIdSearchField.setVisible(selectExisting);
        studentIdSearchField.setManaged(selectExisting);
        searchStudentButton.setVisible(selectExisting);
        searchStudentButton.setManaged(selectExisting);
        // studentSearchResultBox visibility controlled by search results
        newStudentFields.setVisible(!selectExisting);
        newStudentFields.setManaged(!selectExisting);
        
        // Clear search results when switching modes
        if (!selectExisting) {
            studentSearchResultBox.getChildren().clear();
            studentSearchResultBox.setVisible(false);
            studentSearchResultBox.setManaged(false);
            foundStudent = null;
        }
    }
    
    private void performStudentSearch() {
        String searchId = studentIdSearchField.getText();
        
        studentSearchResultBox.getChildren().clear();
        
        if (searchId == null || searchId.trim().isEmpty()) {
            Label warningLabel = new Label("⚠ Please enter a Student ID");
            warningLabel.setStyle("-fx-text-fill: #ff9800; -fx-font-size: 13px;");
            studentSearchResultBox.getChildren().add(warningLabel);
            studentSearchResultBox.setVisible(true);
            studentSearchResultBox.setManaged(true);
            foundStudent = null;
            return;
        }
        
        // Search by exact Student ID (trimmed)
        searchId = searchId.trim();
        foundStudent = studentService.findByStudentId(searchId);
        
        if (foundStudent != null) {
            // Success header
            Label headerLabel = new Label("✓ Student Found");
            headerLabel.setStyle("-fx-text-fill: #4CAF50; -fx-font-weight: bold; -fx-font-size: 14px;");
            
            // Student details grid
            GridPane detailsGrid = new GridPane();
            detailsGrid.setHgap(10);
            detailsGrid.setVgap(5);
            detailsGrid.setStyle("-fx-padding: 5 0 0 0;");
            
            int row = 0;
            
            // Name
            Label nameLabel = new Label("Name:");
            nameLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #555;");
            Label nameValue = new Label(foundStudent.getName() + " " + foundStudent.getSurname());
            nameValue.setStyle("-fx-text-fill: #333;");
            detailsGrid.add(nameLabel, 0, row);
            detailsGrid.add(nameValue, 1, row++);
            
            // Email
            Label emailLabel = new Label("Email:");
            emailLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #555;");
            Label emailValue = new Label(foundStudent.getUniEmail());
            emailValue.setStyle("-fx-text-fill: #333;");
            detailsGrid.add(emailLabel, 0, row);
            detailsGrid.add(emailValue, 1, row++);
            
            // Degree
            Label degreeLabel = new Label("Degree:");
            degreeLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #555;");
            Label degreeValue = new Label(foundStudent.getDegree() != null ? foundStudent.getDegree() : "N/A");
            degreeValue.setStyle("-fx-text-fill: #333;");
            detailsGrid.add(degreeLabel, 0, row);
            detailsGrid.add(degreeValue, 1, row++);
            
            // Field of Study
            Label fosLabel = new Label("Field of Study:");
            fosLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #555;");
            Label fosValue = new Label(foundStudent.getFieldOfStudy() != null ? foundStudent.getFieldOfStudy() : "N/A");
            fosValue.setStyle("-fx-text-fill: #333;");
            fosValue.setWrapText(true);
            detailsGrid.add(fosLabel, 0, row);
            detailsGrid.add(fosValue, 1, row++);
            
            studentSearchResultBox.getChildren().addAll(headerLabel, detailsGrid);
            studentSearchResultBox.setStyle("-fx-padding: 10; -fx-background-color: #e8f5e9; " +
                                           "-fx-border-color: #4CAF50; -fx-border-width: 1; " +
                                           "-fx-border-radius: 5; -fx-background-radius: 5;");
        } else {
            // Error message
            Label errorHeader = new Label("✗ Student Not Found");
            errorHeader.setStyle("-fx-text-fill: #f44336; -fx-font-weight: bold; -fx-font-size: 14px;");
            
            Label errorMessage = new Label("No student found with ID: " + searchId);
            errorMessage.setStyle("-fx-text-fill: #666; -fx-font-size: 12px;");
            
            studentSearchResultBox.getChildren().addAll(errorHeader, errorMessage);
            studentSearchResultBox.setStyle("-fx-padding: 10; -fx-background-color: #ffebee; " +
                                           "-fx-border-color: #f44336; -fx-border-width: 1; " +
                                           "-fx-border-radius: 5; -fx-background-radius: 5;");
        }
        
        studentSearchResultBox.setVisible(true);
        studentSearchResultBox.setManaged(true);
    }
    
    private void populateFields(Thesis thesis) {
        if (thesis.getStudent() != null) {
            studentIdSearchField.setText(thesis.getStudent().getStudentId());
            foundStudent = thesis.getStudent();
            performStudentSearch(); // Display student info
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
            if (foundStudent == null) {
                errors.append("• Please enter a valid Student ID\n");
            }
        } else {
            // Validate new student fields with sanitization only
            String studentId = ValidationUtils.sanitize(newStudentStudentIdField.getText());
            if (!ValidationUtils.isNotEmpty(studentId)) {
                errors.append("• Student ID is required\n");
            } else {
                // Check for duplicate student ID - optimized query
                Student existingStudent = studentService.findByStudentId(studentId);
                if (existingStudent != null) {
                    errors.append(String.format(
                        "• Student ID already exists (ID: %s - %s %s)\n" +
                        "  Try searching: Select 'Existing Student' and search for ID '%s'\n",
                        existingStudent.getStudentId(),
                        existingStudent.getName(),
                        existingStudent.getSurname(),
                        existingStudent.getStudentId()
                    ));
                }
            }
            
            String firstName = ValidationUtils.sanitize(newStudentNameField.getText());
            if (!ValidationUtils.isNotEmpty(firstName)) {
                errors.append("• Student First Name is required\n");
            }
            
            String surname = ValidationUtils.sanitize(newStudentSurnameField.getText());
            if (!ValidationUtils.isNotEmpty(surname)) {
                errors.append("• Student Surname is required\n");
            }
            
            String uniEmail = ValidationUtils.sanitizeEmail(newStudentUniEmailField.getText());
            if (!ValidationUtils.isNotEmpty(uniEmail)) {
                errors.append("• Student University Email is required\n");
            } else if (!ValidationUtils.isValidEmail(uniEmail)) {
                errors.append("• Student University Email must be a valid email address\n");
            }
            
            String privateEmail = ValidationUtils.sanitizeEmail(newStudentPrivateEmailField.getText());
            if (ValidationUtils.isNotEmpty(privateEmail) && !ValidationUtils.isValidEmail(privateEmail)) {
                errors.append("• Student Private Email must be a valid email address\n");
            }
            
            String phone = ValidationUtils.sanitizePhone(newStudentPhoneField.getText());
            if (ValidationUtils.isNotEmpty(phone) && !ValidationUtils.isValidPhone(phone)) {
                errors.append("• Student Phone number format is invalid\n");
            }
            
            String postalAddress = ValidationUtils.sanitize(newStudentPostalAddressField.getText());
            
            if (newStudentDegreeField.getValue() == null || newStudentDegreeField.getValue().trim().isEmpty()) {
                errors.append("• Student Degree is required\n");
            }
            if (newStudentFieldOfStudyField.getValue() == null || newStudentFieldOfStudyField.getValue().trim().isEmpty()) {
                errors.append("• Student Field of Study is required\n");
            }
            
            String examRegulations = ValidationUtils.sanitize(newStudentExaminationRegulationsField.getText());
            if (!ValidationUtils.isNotEmpty(examRegulations)) {
                errors.append("• Student Examination Regulations is required\n");
            }
            
            if (newStudentDobPicker.getValue() == null) {
                errors.append("• Student Date of Birth is required\n");
            } else if (!ValidationUtils.isValidPastDate(newStudentDobPicker.getValue())) {
                errors.append("• Student Date of Birth cannot be in the future\n");
            }
            
            String birthPlace = ValidationUtils.sanitize(newStudentBirthPlaceField.getText());
            if (!ValidationUtils.isNotEmpty(birthPlace)) {
                errors.append("• Student Birth Place is required\n");
            }
        }
        
        // Thesis validation (sanitization only)
        String title = ValidationUtils.sanitize(titleField.getText());
        if (!ValidationUtils.isNotEmpty(title)) {
            errors.append("• Thesis Title is required\n");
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
        
        // Date range validation
        if (startDatePicker.getValue() != null && endDatePicker.getValue() != null) {
            if (!ValidationUtils.isValidDateRange(startDatePicker.getValue(), endDatePicker.getValue())) {
                errors.append("• End Date must be after or equal to Start Date\n");
            }
        }
        
        if (startDatePicker.getValue() != null && submittedDatePicker.getValue() != null) {
            if (!ValidationUtils.isValidDateRange(startDatePicker.getValue(), submittedDatePicker.getValue())) {
                errors.append("• Submitted Date cannot be before Start Date\n");
            }
        }
        
        if (preferredLangComboBox.getValue() == null || preferredLangComboBox.getValue().trim().isEmpty()) {
            errors.append("• Preferred Language is required\n");
        }
        
        if (errors.length() > 0) {
            app.services.DesktopNotificationService.getInstance()
                .notifyImportExport("Thesis Validation", "failed", 
                    "Please fix the following errors:\n" + errors.toString());
            return false;
        }
        
        return true;
    }
    
    private Thesis createThesisFromFields() {
        Student student;
        
        // Get or create student
        if (selectExistingStudentRadio.isSelected()) {
            // Use found student from search
            student = foundStudent;
            if (student == null) {
                throw new IllegalStateException("Please enter a valid Student ID");
            }
        } else {
            // Create new student with sanitized values
            student = new Student();
            student.setStudentId(ValidationUtils.sanitize(newStudentStudentIdField.getText()));
            student.setName(ValidationUtils.sanitize(newStudentNameField.getText()));
            student.setSurname(ValidationUtils.sanitize(newStudentSurnameField.getText()));
            student.setUniEmail(ValidationUtils.sanitizeEmail(newStudentUniEmailField.getText()));
            
            String privateEmail = ValidationUtils.sanitizeEmail(newStudentPrivateEmailField.getText());
            if (!privateEmail.isEmpty()) {
                student.setPrivateEmail(privateEmail);
            } else {
                student.setPrivateEmail(null);
            }
            
            String phone = ValidationUtils.sanitizePhone(newStudentPhoneField.getText());
            if (!phone.isEmpty()) {
                student.setPhone(phone);
            } else {
                student.setPhone(null);
            }
            
            String postalAddress = ValidationUtils.sanitize(newStudentPostalAddressField.getText());
            if (!postalAddress.isEmpty()) {
                student.setPostalAddress(postalAddress);
            } else {
                student.setPostalAddress(null);
            }
            
            student.setDob(newStudentDobPicker.getValue());
            student.setBirthPlace(ValidationUtils.sanitize(newStudentBirthPlaceField.getText()));
            student.setDegree(ValidationUtils.sanitize(newStudentDegreeField.getValue()));
            student.setFieldOfStudy(ValidationUtils.sanitize(newStudentFieldOfStudyField.getValue()));
            student.setExaminationRegulations(ValidationUtils.sanitize(newStudentExaminationRegulationsField.getText()));
            
            // Save student first to get the ID
            try {
                studentService.save(student);
                // Reload to get the persisted student with ID - optimized query
                String email = newStudentUniEmailField.getText().trim();
                Student reloadedStudent = studentService.findByUniEmail(email);
                if (reloadedStudent != null) {
                    student = reloadedStudent;
                }
            } catch (Exception e) {
                app.services.DesktopNotificationService.getInstance()
                    .notifyImportExport("Student Creation", "failed", 
                        "Could not create student record: " + e.getMessage());
                return null;
            }
        }
        
        // Create or update thesis with sanitized values
        Thesis thesis = isEditMode ? existingThesis : new Thesis();
        
        thesis.setStudent(student);
        thesis.setTitle(ValidationUtils.sanitize(titleField.getText()));
        thesis.setExaminer(ValidationUtils.sanitize(examinerField.getValue()));
        thesis.setReviewer(ValidationUtils.sanitize(reviewerField.getValue()));
        thesis.setStartDate(startDatePicker.getValue());
        thesis.setEndDate(endDatePicker.getValue());
        thesis.setSubmittedDate(submittedDatePicker.getValue());
        thesis.setPreferredLang(ValidationUtils.sanitize(preferredLangComboBox.getValue()));
        thesis.setAlumniParticipation(alumniParticipationCheck.isSelected());
        thesis.setRequirementMet(requirementMetCheck.isSelected());
        
        String comment = ValidationUtils.sanitize(commentField.getText());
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
