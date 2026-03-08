package app.ui.dialogs;

import app.entities.Thesis;
import app.services.ThesisService;
import app.services.ConfigService;
import app.utils.ValidationUtils;
import app.utils.ThesisValidation;
import app.utils.I18nManager;
import app.ui.FontSizeManager;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.Optional;

public class AddEditThesisDialog extends Dialog<Thesis> {
    
    // Services
    private ThesisService thesisService;
    private ConfigService configService;
    private I18nManager i18n;
    
    // Student input fields (now direct part of thesis)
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
    
    // New thesis fields
    private TextField researchGroupField;
    private DatePicker extension1Picker;
    private DatePicker extension2Picker;
    private DatePicker firstReviewDeadlinePicker;
    private DatePicker firstReviewReceivedDatePicker;
    private DatePicker defenseDatePicker;
    private DatePicker degreeCompletionDatePicker;
    private CheckBox certificateIssuedCheck;
    private DatePicker certificateIssueDatePicker;
    private TextField formVersionField;
    private CheckBox isExternalThesisCheck;
    
    private Thesis existingThesis;
    private boolean isEditMode;
    
    public AddEditThesisDialog(Thesis thesis) {
        this.existingThesis = thesis;
        this.isEditMode = thesis != null;
        this.thesisService = new ThesisService();
        this.configService = new ConfigService();
        this.i18n = I18nManager.getInstance();
        
        setTitle(isEditMode ? i18n.getString("dialog.thesis.title.edit") : i18n.getString("dialog.thesis.title.add"));
        setHeaderText(isEditMode ? i18n.getString("dialog.thesis.header.edit") : i18n.getString("dialog.thesis.header.add"));
        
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
        } else {
            // Set defaults for new thesis
            startDatePicker.setValue(LocalDate.now());
            preferredLangComboBox.setValue("DE");
        }
        
        // Convert the result when OK is clicked
        setResultConverter(dialogButton -> {
            if (dialogButton == ButtonType.OK) {
                if (validateFields()) {
                    Thesis t = createThesisFromFields();
                    if (t != null) {
                        // Check for duplicate thesis (same student_id + degree + field_of_study + submitted_date)
                        Long excludeId = isEditMode ? existingThesis.getId() : null;
                        if (ThesisValidation.existsDuplicate(t.getStudentId(), t.getDegree(), t.getFieldOfStudy(), t.getSubmittedDate(), excludeId)) {
                            // Show error alert
                            javafx.scene.control.Alert alert = new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.ERROR);
                            alert.setTitle(i18n.getString("thesisgrid.duplicate.title"));
                            alert.setHeaderText(i18n.getString("thesisgrid.duplicate.header"));
                            alert.setContentText(i18n.getString("thesisgrid.duplicate.message"));
                            alert.showAndWait();
                            return null;
                        }
                        
                        thesisService.save(t);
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
        mainBox.getChildren().add(createSectionHeader(i18n.getString("dialog.thesis.section.student")));
        mainBox.getChildren().add(createStudentSection());
        
        // Section 2: Thesis Details
        mainBox.getChildren().add(createSectionHeader(i18n.getString("dialog.thesis.section.details")));
        mainBox.getChildren().add(createThesisDetailsSection());
        
        // Section 3: Supervision
        mainBox.getChildren().add(createSectionHeader(i18n.getString("dialog.thesis.section.supervision")));
        mainBox.getChildren().add(createSupervisionSection());
        
        // Section 4: Timeline
        mainBox.getChildren().add(createSectionHeader(i18n.getString("dialog.thesis.section.timeline")));
        mainBox.getChildren().add(createTimelineSection());
        
        // Section 5: Additional Information
        mainBox.getChildren().add(createSectionHeader(i18n.getString("dialog.thesis.section.additional")));
        mainBox.getChildren().add(createAdditionalInfoSection());
        
        // Section 6: Additional Requirements
        mainBox.getChildren().add(createSectionHeader(i18n.getString("dialog.thesis.section.requirements")));
        mainBox.getChildren().add(createRequirementsSection());
        
        // Section 6: Alumni Participation
        mainBox.getChildren().add(createSectionHeader(i18n.getString("dialog.thesis.section.alumni")));
        mainBox.getChildren().add(createAlumniSection());
        
        // Section 6: Comments
        mainBox.getChildren().add(createSectionHeader(i18n.getString("dialog.thesis.section.comments")));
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
        
        GridPane studentGrid = new GridPane();
        studentGrid.setHgap(10);
        studentGrid.setVgap(10);
        
        int row = 0;
        
        // Student ID
        Label idLabel = new Label(i18n.getString("dialog.thesis.studentid"));
        studentIdField = new TextField();
        studentIdField.setPromptText(i18n.getString("dialog.thesis.studentid.prompt"));
        studentIdField.setPrefWidth(500);
        studentGrid.add(idLabel, 0, row);
        studentGrid.add(studentIdField, 1, row++);
        
        // Name
        Label nameLabel = new Label(i18n.getString("dialog.thesis.firstname"));
        nameField = new TextField();
        nameField.setPromptText(i18n.getString("dialog.thesis.firstname.prompt"));
        nameField.setPrefWidth(500);
        studentGrid.add(nameLabel, 0, row);
        studentGrid.add(nameField, 1, row++);
        
        // Surname
        Label surnameLabel = new Label(i18n.getString("dialog.thesis.surname"));
        surnameField = new TextField();
        surnameField.setPromptText(i18n.getString("dialog.thesis.surname.prompt"));
        surnameField.setPrefWidth(500);
        studentGrid.add(surnameLabel, 0, row);
        studentGrid.add(surnameField, 1, row++);
        
        // University Email
        Label uniEmailLabel = new Label(i18n.getString("dialog.thesis.uniemail"));
        uniEmailField = new TextField();
        uniEmailField.setPromptText(i18n.getString("dialog.thesis.uniemail.prompt"));
        uniEmailField.setPrefWidth(500);
        studentGrid.add(uniEmailLabel, 0, row);
        studentGrid.add(uniEmailField, 1, row++);
        
        // Private Email
        Label privateEmailLabel = new Label(i18n.getString("dialog.thesis.privateemail"));
        privateEmailField = new TextField();
        privateEmailField.setPromptText(i18n.getString("dialog.thesis.privateemail.prompt"));
        privateEmailField.setPrefWidth(500);
        studentGrid.add(privateEmailLabel, 0, row);
        studentGrid.add(privateEmailField, 1, row++);
        
        // Phone
        Label phoneLabel = new Label(i18n.getString("dialog.thesis.phone"));
        phoneField = new TextField();
        phoneField.setPromptText(i18n.getString("dialog.thesis.phone.prompt"));
        phoneField.setPrefWidth(500);
        studentGrid.add(phoneLabel, 0, row);
        studentGrid.add(phoneField, 1, row++);
        
        // Postal Address
        Label postalAddressLabel = new Label(i18n.getString("dialog.thesis.address"));
        postalAddressField = new TextField();
        postalAddressField.setPromptText(i18n.getString("dialog.thesis.address.prompt"));
        postalAddressField.setPrefWidth(500);
        studentGrid.add(postalAddressLabel, 0, row);
        studentGrid.add(postalAddressField, 1, row++);
        
        // Date of Birth
        Label dobLabel = new Label(i18n.getString("dialog.thesis.dob"));
        dobPicker = new DatePicker();
        dobPicker.setPromptText(i18n.getString("dialog.thesis.dob.prompt"));
        dobPicker.setPrefWidth(500);
        studentGrid.add(dobLabel, 0, row);
        studentGrid.add(dobPicker, 1, row++);
        
        // Birth Place
        Label birthPlaceLabel = new Label(i18n.getString("dialog.thesis.birthplace"));
        birthPlaceField = new TextField();
        birthPlaceField.setPromptText(i18n.getString("dialog.thesis.birthplace.prompt"));
        birthPlaceField.setPrefWidth(500);
        studentGrid.add(birthPlaceLabel, 0, row);
        studentGrid.add(birthPlaceField, 1, row++);
        
        // Degree
        Label degreeLabel = new Label(i18n.getString("dialog.thesis.degree"));
        degreeField = new ComboBox<>();
        degreeField.setPromptText(i18n.getString("dialog.thesis.degree.prompt"));
        degreeField.getItems().addAll(configService.getDropdownValues("degree"));
        degreeField.setPrefWidth(500);
        studentGrid.add(degreeLabel, 0, row);
        studentGrid.add(degreeField, 1, row++);
        
        // Field of Study
        Label fieldOfStudyLabel = new Label(i18n.getString("dialog.thesis.fieldofstudy"));
        fieldOfStudyField = new ComboBox<>();
        fieldOfStudyField.setPromptText(i18n.getString("dialog.thesis.fieldofstudy.prompt"));
        fieldOfStudyField.getItems().addAll(configService.getDropdownValues("field_of_study"));
        fieldOfStudyField.setPrefWidth(500);
        studentGrid.add(fieldOfStudyLabel, 0, row);
        studentGrid.add(fieldOfStudyField, 1, row++);
        
        // Examination Regulations
        Label examinationRegulationsLabel = new Label(i18n.getString("dialog.thesis.examregulations"));
        examinationRegulationsField = new TextField();
        examinationRegulationsField.setPromptText(i18n.getString("dialog.thesis.examregulations.prompt"));
        examinationRegulationsField.setPrefWidth(500);
        studentGrid.add(examinationRegulationsLabel, 0, row);
        studentGrid.add(examinationRegulationsField, 1, row++);
        
        vbox.getChildren().add(studentGrid);
        
        return vbox;
    }
    
    private GridPane createThesisDetailsSection() {
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        
        int row = 0;
        
        // Title
        Label titleLabel = new Label(i18n.getString("dialog.thesis.title"));
        titleField = new TextArea();
        titleField.setPromptText(i18n.getString("dialog.thesis.title.prompt"));
        titleField.setPrefRowCount(3);
        titleField.setPrefWidth(500);
        titleField.setWrapText(true);
        grid.add(titleLabel, 0, row);
        grid.add(titleField, 1, row++);
        
        // Preferred Language
        Label preferredLangLabel = new Label(i18n.getString("dialog.thesis.preferredlang"));
        preferredLangComboBox = new ComboBox<>();

        LinkedHashSet<String> normalizedLanguageValues = new LinkedHashSet<>();
        for (String value : configService.getDropdownValues("language")) {
            normalizedLanguageValues.add(normalizePreferredLanguageCode(value));
        }
        if (normalizedLanguageValues.isEmpty()) {
            normalizedLanguageValues.add("DE");
            normalizedLanguageValues.add("EN");
            normalizedLanguageValues.add("FR");
            normalizedLanguageValues.add("ES");
        }
        preferredLangComboBox.getItems().addAll(normalizedLanguageValues);

        if (!preferredLangComboBox.getItems().isEmpty()) {
            preferredLangComboBox.setValue(preferredLangComboBox.getItems().contains("DE") ? "DE" : preferredLangComboBox.getItems().get(0));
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
        Label examinerLabel = new Label(i18n.getString("dialog.thesis.examiner"));
        examinerField = new ComboBox<>();
        examinerField.setPromptText(i18n.getString("dialog.thesis.examiner.prompt"));
        examinerField.getItems().addAll(configService.getDropdownValues("examiner"));
        examinerField.setPrefWidth(500);
        grid.add(examinerLabel, 0, row);
        grid.add(examinerField, 1, row++);
        
        // Reviewer
        Label reviewerLabel = new Label(i18n.getString("dialog.thesis.reviewer"));
        reviewerField = new ComboBox<>();
        reviewerField.setPromptText(i18n.getString("dialog.thesis.reviewer.prompt"));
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
        Label startDateLabel = new Label(i18n.getString("dialog.thesis.startdate"));
        startDatePicker = new DatePicker();
        startDatePicker.setPromptText(i18n.getString("dialog.thesis.date.prompt"));
        startDatePicker.setPrefWidth(500);
        grid.add(startDateLabel, 0, row);
        grid.add(startDatePicker, 1, row++);
        
        // End Date
        Label endDateLabel = new Label(i18n.getString("dialog.thesis.enddate"));
        endDatePicker = new DatePicker();
        endDatePicker.setPromptText(i18n.getString("dialog.thesis.enddate.prompt"));
        endDatePicker.setPrefWidth(500);
        grid.add(endDateLabel, 0, row);
        grid.add(endDatePicker, 1, row++);
        
        // Submitted Date
        Label submittedDateLabel = new Label(i18n.getString("dialog.thesis.submitteddate"));
        submittedDatePicker = new DatePicker();
        submittedDatePicker.setPromptText(i18n.getString("dialog.thesis.submitteddate.prompt"));
        submittedDatePicker.setPrefWidth(500);
        grid.add(submittedDateLabel, 0, row);
        grid.add(submittedDatePicker, 1, row++);
        
        return grid;
    }
    
    private GridPane createAdditionalInfoSection() {
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        
        int row = 0;
        
        // Research Group
        Label researchGroupLabel = new Label(i18n.getString("dialog.thesis.researchgroup"));
        researchGroupField = new TextField();
        researchGroupField.setPromptText(i18n.getString("dialog.thesis.researchgroup.prompt"));
        researchGroupField.setPrefWidth(500);
        grid.add(researchGroupLabel, 0, row);
        grid.add(researchGroupField, 1, row++);
        
        // Extension 1
        Label extension1Label = new Label(i18n.getString("dialog.thesis.extension1"));
        extension1Picker = new DatePicker();
        extension1Picker.setPromptText(i18n.getString("dialog.thesis.extension1.prompt"));
        extension1Picker.setPrefWidth(500);
        grid.add(extension1Label, 0, row);
        grid.add(extension1Picker, 1, row++);
        
        // Extension 2
        Label extension2Label = new Label(i18n.getString("dialog.thesis.extension2"));
        extension2Picker = new DatePicker();
        extension2Picker.setPromptText(i18n.getString("dialog.thesis.extension2.prompt"));
        extension2Picker.setPrefWidth(500);
        grid.add(extension2Label, 0, row);
        grid.add(extension2Picker, 1, row++);
        
        // First Review Deadline
        Label firstReviewDeadlineLabel = new Label(i18n.getString("dialog.thesis.firstreviewdeadline"));
        firstReviewDeadlinePicker = new DatePicker();
        firstReviewDeadlinePicker.setPromptText(i18n.getString("dialog.thesis.firstreviewdeadline.prompt"));
        firstReviewDeadlinePicker.setPrefWidth(500);
        grid.add(firstReviewDeadlineLabel, 0, row);
        grid.add(firstReviewDeadlinePicker, 1, row++);
        
        // First Review Received Date
        Label firstReviewReceivedLabel = new Label(i18n.getString("dialog.thesis.firstreviewreceived"));
        firstReviewReceivedDatePicker = new DatePicker();
        firstReviewReceivedDatePicker.setPromptText(i18n.getString("dialog.thesis.firstreviewreceived.prompt"));
        firstReviewReceivedDatePicker.setPrefWidth(500);
        grid.add(firstReviewReceivedLabel, 0, row);
        grid.add(firstReviewReceivedDatePicker, 1, row++);
        
        // Defense Date
        Label defenseDateLabel = new Label(i18n.getString("dialog.thesis.defensedate"));
        defenseDatePicker = new DatePicker();
        defenseDatePicker.setPromptText(i18n.getString("dialog.thesis.defensedate.prompt"));
        defenseDatePicker.setPrefWidth(500);
        grid.add(defenseDateLabel, 0, row);
        grid.add(defenseDatePicker, 1, row++);
        
        // Degree Completion Date
        Label degreeCompletionLabel = new Label(i18n.getString("dialog.thesis.degreecompletion"));
        degreeCompletionDatePicker = new DatePicker();
        degreeCompletionDatePicker.setPromptText(i18n.getString("dialog.thesis.degreecompletion.prompt"));
        degreeCompletionDatePicker.setPrefWidth(500);
        grid.add(degreeCompletionLabel, 0, row);
        grid.add(degreeCompletionDatePicker, 1, row++);
        
        // Certificate Issued
        certificateIssuedCheck = new CheckBox(i18n.getString("dialog.thesis.certificateissued"));
        grid.add(certificateIssuedCheck, 0, row, 2, 1);
        row++;
        
        // Certificate Issue Date
        Label certificateIssueDateLabel = new Label(i18n.getString("dialog.thesis.certificateissuedate"));
        certificateIssueDatePicker = new DatePicker();
        certificateIssueDatePicker.setPromptText(i18n.getString("dialog.thesis.certificateissuedate.prompt"));
        certificateIssueDatePicker.setPrefWidth(500);
        grid.add(certificateIssueDateLabel, 0, row);
        grid.add(certificateIssueDatePicker, 1, row++);
        
        // Form Version
        Label formVersionLabel = new Label(i18n.getString("dialog.thesis.formversion"));
        formVersionField = new TextField();
        formVersionField.setPromptText(i18n.getString("dialog.thesis.formversion.prompt"));
        formVersionField.setPrefWidth(500);
        grid.add(formVersionLabel, 0, row);
        grid.add(formVersionField, 1, row++);
        
        // External Thesis
        isExternalThesisCheck = new CheckBox(i18n.getString("dialog.thesis.external"));
        grid.add(isExternalThesisCheck, 0, row, 2, 1);
        row++;
        
        return grid;
    }
    
    private GridPane createRequirementsSection() {
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(15);
        
        int row = 0;
        
        requirementMetCheck = new CheckBox(i18n.getString("dialog.thesis.requirements.met"));
        grid.add(requirementMetCheck, 0, row++, 2, 1);
        
        return grid;
    }
    
    private GridPane createAlumniSection() {
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(15);
        
        int row = 0;
        
        alumniParticipationCheck = new CheckBox(i18n.getString("dialog.thesis.alumni.participate"));
        grid.add(alumniParticipationCheck, 0, row++, 2, 1);
        
        return grid;
    }
    
    private GridPane createCommentsSection() {
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        
        int row = 0;
        
        // Comment
        Label commentLabel = new Label(i18n.getString("dialog.thesis.comments"));
        commentField = new TextArea();
        commentField.setPromptText(i18n.getString("dialog.thesis.comments.prompt"));
        commentField.setPrefRowCount(4);
        commentField.setPrefWidth(500);
        commentField.setWrapText(true);
        grid.add(commentLabel, 0, row);
        grid.add(commentField, 1, row++);
        
        return grid;
    }
    

    
    private void populateFields(Thesis thesis) {
        // Populate student fields directly from thesis
        if (thesis.getStudentId() != null) {
            studentIdField.setText(thesis.getStudentId());
        }
        if (thesis.getName() != null) {
            nameField.setText(thesis.getName());
        }
        if (thesis.getSurname() != null) {
            surnameField.setText(thesis.getSurname());
        }
        if (thesis.getUniEmail() != null) {
            uniEmailField.setText(thesis.getUniEmail());
        }
        if (thesis.getPrivateEmail() != null) {
            privateEmailField.setText(thesis.getPrivateEmail());
        }
        if (thesis.getPhone() != null) {
            phoneField.setText(thesis.getPhone());
        }
        if (thesis.getPostalAddress() != null) {
            postalAddressField.setText(thesis.getPostalAddress());
        }
        if (thesis.getDob() != null) {
            dobPicker.setValue(thesis.getDob());
        }
        if (thesis.getBirthPlace() != null) {
            birthPlaceField.setText(thesis.getBirthPlace());
        }
        if (thesis.getDegree() != null) {
            degreeField.setValue(thesis.getDegree());
        }
        if (thesis.getFieldOfStudy() != null) {
            fieldOfStudyField.setValue(thesis.getFieldOfStudy());
        }
        if (thesis.getExaminationRegulations() != null) {
            examinationRegulationsField.setText(thesis.getExaminationRegulations());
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
            preferredLangComboBox.setValue(normalizePreferredLanguageCode(thesis.getPreferredLang()));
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
        
        // Populate new fields
        if (thesis.getResearchGroup() != null) {
            researchGroupField.setText(thesis.getResearchGroup());
        }
        if (thesis.getExtension1() != null) {
            extension1Picker.setValue(thesis.getExtension1());
        }
        if (thesis.getExtension2() != null) {
            extension2Picker.setValue(thesis.getExtension2());
        }
        if (thesis.getFirstReviewDeadline() != null) {
            firstReviewDeadlinePicker.setValue(thesis.getFirstReviewDeadline());
        }
        if (thesis.getFirstReviewReceivedDate() != null) {
            firstReviewReceivedDatePicker.setValue(thesis.getFirstReviewReceivedDate());
        }
        if (thesis.getDefenseDate() != null) {
            defenseDatePicker.setValue(thesis.getDefenseDate());
        }
        if (thesis.getDegreeCompletionDate() != null) {
            degreeCompletionDatePicker.setValue(thesis.getDegreeCompletionDate());
        }
        if (thesis.getCertificateIssued() != null) {
            certificateIssuedCheck.setSelected(thesis.getCertificateIssued());
        }
        if (thesis.getCertificateIssueDate() != null) {
            certificateIssueDatePicker.setValue(thesis.getCertificateIssueDate());
        }
        if (thesis.getFormVersion() != null) {
            formVersionField.setText(thesis.getFormVersion());
        }
        if (thesis.getIsExternalThesis() != null) {
            isExternalThesisCheck.setSelected(thesis.getIsExternalThesis());
        }
    }
    
    private boolean validateFields() {
        StringBuilder errors = new StringBuilder();
        
        // Student field validations
        String error;
        
        error = ThesisValidation.validateStudentId(studentIdField.getText(), true);
        if (error != null) errors.append("• ").append(error).append("\n");
        
        error = ThesisValidation.validateFirstName(nameField.getText(), true);
        if (error != null) errors.append("• ").append(error).append("\n");
        
        error = ThesisValidation.validateSurname(surnameField.getText(), true);
        if (error != null) errors.append("• ").append(error).append("\n");
        
        error = ThesisValidation.validateUniversityEmail(uniEmailField.getText(), true);
        if (error != null) errors.append("• ").append(error).append("\n");
        
        error = ThesisValidation.validatePrivateEmail(privateEmailField.getText(), false);
        if (error != null) errors.append("• ").append(error).append("\n");
        
        error = ThesisValidation.validatePhone(phoneField.getText(), false);
        if (error != null) errors.append("• ").append(error).append("\n");
        
        error = ThesisValidation.validateDegree(
            degreeField.getValue() != null ? degreeField.getValue() : "", true);
        if (error != null) errors.append("• ").append(error).append("\n");
        
        error = ThesisValidation.validateFieldOfStudy(
            fieldOfStudyField.getValue() != null ? fieldOfStudyField.getValue() : "", true);
        if (error != null) errors.append("• ").append(error).append("\n");
        
        error = ThesisValidation.validateExaminationRegulations(examinationRegulationsField.getText(), true);
        if (error != null) errors.append("• ").append(error).append("\n");
        
        error = ThesisValidation.validateDateOfBirth(dobPicker.getValue(), true);
        if (error != null) errors.append("• ").append(error).append("\n");
        
        error = ThesisValidation.validateBirthPlace(birthPlaceField.getText(), true);
        if (error != null) errors.append("• ").append(error).append("\n");
        
        // Thesis field validations
        error = ThesisValidation.validateTitle(titleField.getText(), true);
        if (error != null) errors.append("• ").append(error).append("\n");
        
        error = ThesisValidation.validateExaminer(
            examinerField.getValue() != null ? examinerField.getValue() : "", true);
        if (error != null) errors.append("• ").append(error).append("\n");
        
        error = ThesisValidation.validateReviewer(
            reviewerField.getValue() != null ? reviewerField.getValue() : "", true);
        if (error != null) errors.append("• ").append(error).append("\n");
        
        error = ThesisValidation.validateStartDate(startDatePicker.getValue(), true);
        if (error != null) errors.append("• ").append(error).append("\n");
        
        error = ThesisValidation.validateEndDate(endDatePicker.getValue(), false);
        if (error != null) errors.append("• ").append(error).append("\n");
        
        error = ThesisValidation.validateSubmittedDate(submittedDatePicker.getValue(), false);
        if (error != null) errors.append("• ").append(error).append("\n");
        
        error = ThesisValidation.validatePreferredLanguage(
            preferredLangComboBox.getValue() != null ? preferredLangComboBox.getValue() : "", true);
        if (error != null) errors.append("• ").append(error).append("\n");
        
        // Comprehensive date chronology validations
        java.util.List<String> dateErrors = ThesisValidation.validateAllDateChronology(
            startDatePicker.getValue(),
            endDatePicker.getValue(),
            submittedDatePicker.getValue(),
            firstReviewDeadlinePicker.getValue(),
            firstReviewReceivedDatePicker.getValue(),
            defenseDatePicker.getValue(),
            degreeCompletionDatePicker.getValue(),
            certificateIssueDatePicker.getValue()
        );
        for (String dateError : dateErrors) {
            errors.append("• ").append(dateError).append("\n");
        }
        
        // Duplicate check (for both add and edit modes)
        error = ThesisValidation.checkDuplicateThesis(
            studentIdField.getText(),
            degreeField.getValue() != null ? degreeField.getValue() : "",
            fieldOfStudyField.getValue() != null ? fieldOfStudyField.getValue() : "",
            submittedDatePicker.getValue(),
            isEditMode ? existingThesis.getId() : null,
            thesisService);
        if (error != null) errors.append("• ").append(error).append("\n");
        
        if (errors.length() > 0) {
            app.services.DesktopNotificationService.getInstance()
                .notifyImportExport(i18n.getString("dialog.thesis.validation.title"), "failed", 
                    i18n.getString("dialog.thesis.validation.message") + "\n" + errors.toString());
            return false;
        }
        
        return true;
    }
    
    private Thesis createThesisFromFields() {
        // Create or update thesis with sanitized values
        Thesis thesis = isEditMode ? existingThesis : new Thesis();
        
        // Set student fields directly on thesis
        thesis.setStudentId(ValidationUtils.sanitize(studentIdField.getText()));
        thesis.setName(ValidationUtils.sanitize(nameField.getText()));
        thesis.setSurname(ValidationUtils.sanitize(surnameField.getText()));
        thesis.setUniEmail(ValidationUtils.sanitizeEmail(uniEmailField.getText()));
        
        String privateEmail = ValidationUtils.sanitizeEmail(privateEmailField.getText());
        thesis.setPrivateEmail(privateEmail.isEmpty() ? null : privateEmail);
        
        String phone = ValidationUtils.sanitizePhone(phoneField.getText());
        thesis.setPhone(phone.isEmpty() ? null : phone);
        
        String postalAddress = ValidationUtils.sanitize(postalAddressField.getText());
        thesis.setPostalAddress(postalAddress.isEmpty() ? null : postalAddress);
        
        thesis.setDob(dobPicker.getValue());
        thesis.setBirthPlace(ValidationUtils.sanitize(birthPlaceField.getText()));
        thesis.setDegree(ValidationUtils.sanitize(degreeField.getValue()));
        thesis.setFieldOfStudy(ValidationUtils.sanitize(fieldOfStudyField.getValue()));
        thesis.setExaminationRegulations(ValidationUtils.sanitize(examinationRegulationsField.getText()));
        
        // Set thesis fields
        thesis.setTitle(ValidationUtils.sanitize(titleField.getText()));
        thesis.setExaminer(ValidationUtils.sanitize(examinerField.getValue()));
        thesis.setReviewer(ValidationUtils.sanitize(reviewerField.getValue()));
        thesis.setStartDate(startDatePicker.getValue());
        thesis.setEndDate(endDatePicker.getValue());
        thesis.setSubmittedDate(submittedDatePicker.getValue());
        thesis.setPreferredLang(normalizePreferredLanguageCode(ValidationUtils.sanitize(preferredLangComboBox.getValue())));
        thesis.setAlumniParticipation(alumniParticipationCheck.isSelected());
        thesis.setRequirementMet(requirementMetCheck.isSelected());
        
        String comment = ValidationUtils.sanitize(commentField.getText());
        thesis.setComment(comment.isEmpty() ? null : comment);
        
        // Set new fields
        String researchGroup = ValidationUtils.sanitize(researchGroupField.getText());
        thesis.setResearchGroup(researchGroup.isEmpty() ? null : researchGroup);
        
        thesis.setExtension1(extension1Picker.getValue());
        thesis.setExtension2(extension2Picker.getValue());
        thesis.setFirstReviewDeadline(firstReviewDeadlinePicker.getValue());
        thesis.setFirstReviewReceivedDate(firstReviewReceivedDatePicker.getValue());
        thesis.setDefenseDate(defenseDatePicker.getValue());
        thesis.setDegreeCompletionDate(degreeCompletionDatePicker.getValue());
        thesis.setCertificateIssued(certificateIssuedCheck.isSelected());
        thesis.setCertificateIssueDate(certificateIssueDatePicker.getValue());
        
        String formVersion = ValidationUtils.sanitize(formVersionField.getText());
        thesis.setFormVersion(formVersion.isEmpty() ? null : formVersion);
        
        thesis.setIsExternalThesis(isExternalThesisCheck.isSelected());
        
        return thesis;
    }
    
    public static Optional<Thesis> showAddDialog() {
        AddEditThesisDialog dialog = new AddEditThesisDialog(null);
        return dialog.showAndWait();
    }
    
    public static Optional<Thesis> showEditDialog(Thesis thesis) {
        AddEditThesisDialog dialog = new AddEditThesisDialog(thesis);
        return dialog.showAndWait();
    }

    private String normalizePreferredLanguageCode(String value) {
        return I18nManager.normalizeLanguageCode(value);
    }
}
