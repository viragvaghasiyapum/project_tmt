package app.ui.controllers;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.Node;
import javafx.scene.control.TabPane;
import javafx.scene.control.Tab;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.geometry.Insets;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.stage.FileChooser;
import app.utils.ValidationUtils;
import app.utils.ThesisValidation;
import app.utils.I18nManager;

import java.io.File;
import java.io.IOException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;
import java.util.Optional;

import app.entities.Thesis;
import app.services.ThesisService;
import app.services.CsvImportExportService;
import app.services.ConfigService;
import app.services.MailtoLinkService;
import app.services.FilterCriteria;
import app.ui.dialogs.AddEditThesisDialog;
import app.ui.history.EditHistoryManager;
import app.ui.history.FieldEditCommand;
import app.ui.FontSizeManager;

public class ThesisGridController {

    // Search and Filter Components
    @FXML private TextField searchField;
    @FXML private Button searchBtn;
    @FXML private Button clearSearchBtn;
    @FXML private Button filtersBtn;
    @FXML private Button viewBtn;
    @FXML private Button addBtn;
    
    // Bulk Actions
    @FXML private MenuButton bulkActionsMenu;
    @FXML private MenuItem deleteSelectedMenuItem;
    @FXML private MenuItem exportSelectedMenuItem;
    @FXML private MenuItem markRegistrationEmailSentMenuItem;
    @FXML private MenuItem markSubmissionEmailSentMenuItem;
    @FXML private MenuItem markDeadlineEmailSentMenuItem;
    @FXML private MenuItem markRegistrationEmailNotSentMenuItem;
    @FXML private MenuItem markSubmissionEmailNotSentMenuItem;
    @FXML private MenuItem markDeadlineEmailNotSentMenuItem;
    
    // Active Filters
    @FXML private HBox activeFiltersContainer;
    @FXML private ScrollPane activeFiltersScroll;
    @FXML private HBox activeFiltersBox;
    @FXML private Button clearAllFiltersBtn;
    
    // Table
    @FXML private TableView<Thesis> tableView;
    @FXML private TableColumn<Thesis, Void> colCheckbox;
    @FXML private TableColumn<Thesis, String> colThesisId;
    @FXML private TableColumn<Thesis, String> colStudentId;
    @FXML private TableColumn<Thesis, String> colStudentName;
    @FXML private TableColumn<Thesis, String> colStudentSurname;
    @FXML private TableColumn<Thesis, String> colStudentEmail;
    @FXML private TableColumn<Thesis, String> colPrivateEmail;
    @FXML private TableColumn<Thesis, String> colPhone;
    @FXML private TableColumn<Thesis, String> colPostalAddress;
    @FXML private TableColumn<Thesis, LocalDate> colDob;
    @FXML private TableColumn<Thesis, String> colBirthPlace;
    @FXML private TableColumn<Thesis, String> colDegree;
    @FXML private TableColumn<Thesis, String> colFieldOfStudy;
    @FXML private TableColumn<Thesis, String> colExamRegulations;
    @FXML private TableColumn<Thesis, String> colTitle;
    @FXML private TableColumn<Thesis, String> colExaminer;
    @FXML private TableColumn<Thesis, String> colReviewer;
    @FXML private TableColumn<Thesis, LocalDate> colStartDate;
    @FXML private TableColumn<Thesis, LocalDate> colEndDate;
    @FXML private TableColumn<Thesis, LocalDate> colSubmittedDate;
    @FXML private TableColumn<Thesis, Boolean> colRegistrationEmailSent;
    @FXML private TableColumn<Thesis, Boolean> colSubmissionEmailSent;
    @FXML private TableColumn<Thesis, Boolean> colDeadlineEmailSent;
    @FXML private TableColumn<Thesis, String> colPreferredLang;
    @FXML private TableColumn<Thesis, Boolean> colAlumniPart;
    @FXML private TableColumn<Thesis, Boolean> colRequirementMet;
    @FXML private TableColumn<Thesis, String> colComment;
    @FXML private TableColumn<Thesis, String> colResearchGroup;
    @FXML private TableColumn<Thesis, LocalDate> colExtension1;
    @FXML private TableColumn<Thesis, LocalDate> colExtension2;
    @FXML private TableColumn<Thesis, LocalDate> colFirstReviewDeadline;
    @FXML private TableColumn<Thesis, LocalDate> colFirstReviewReceivedDate;
    @FXML private TableColumn<Thesis, LocalDate> colDefenseDate;
    @FXML private TableColumn<Thesis, LocalDate> colDegreeCompletionDate;
    @FXML private TableColumn<Thesis, Boolean> colCertificateIssued;
    @FXML private TableColumn<Thesis, LocalDate> colCertificateIssueDate;
    @FXML private TableColumn<Thesis, String> colFormVersion;
    @FXML private TableColumn<Thesis, Boolean> colIsExternalThesis;
    @FXML private TableColumn<Thesis, String> colCreatedAt;
    @FXML private TableColumn<Thesis, String> colUpdatedAt;
    @FXML private TableColumn<Thesis, Void> colActions;
    
    // Pagination
    @FXML private ComboBox<String> recordsPerPageCombo;
    @FXML private Label pageInfoLabel;
    @FXML private Label totalRecordsLabel;
    @FXML private Label selectedItemsLabel;
    @FXML private Button firstPageBtn;
    @FXML private Button prevPageBtn;
    @FXML private Button nextPageBtn;
    @FXML private Button lastPageBtn;
    @FXML private HBox pageNumbersContainer;
    
    // Data and State
    private ObservableList<Thesis> currentPageData;
    
    private Map<Thesis, CheckBox> rowCheckBoxes = new HashMap<>();
    private Map<String, Object> filterValues = new HashMap<>(); // Store filter values for UI
    
    // Pagination State
    private int currentPage = 0;
    private int recordsPerPage = 25;
    private int totalPages = 0;
    private long totalRecords = 0;
    
    // Search and Sort State
    private String currentSearchKeyword = null;
    private String currentSortField = null;
    private boolean currentSortAscending = true;
    private app.services.FilterCriteria currentFilters = null; // Advanced filters
    
    private ThesisService thesisService;
    private ConfigService configService;
    private EditHistoryManager historyManager;
    private I18nManager i18n;
    
    // Keyboard shortcuts for undo/redo
    private final KeyCodeCombination undoShortcut = new KeyCodeCombination(KeyCode.Z, KeyCombination.CONTROL_DOWN);
    private final KeyCodeCombination redoShortcut = new KeyCodeCombination(KeyCode.Y, KeyCombination.CONTROL_DOWN);
    
    // Static instance for cross-controller communication
    private static ThesisGridController instance;
    
    // Column Visibility
    private Map<String, BooleanProperty> columnVisibility = new HashMap<>();
    
    public ThesisGridController() {
        instance = this;
    }
    
    public static ThesisGridController getInstance() {
        return instance;
    }
    
    public void initialize() {
        thesisService = new ThesisService();
        configService = new ConfigService();
        historyManager = new EditHistoryManager();
        i18n = I18nManager.getInstance();
        initializeData();
        setupTable();
        setupSearch();
        setupPagination();
        setupColumnVisibility();
        setupKeyboardShortcuts();
        // Clear all checkboxes on initial load (ensure map is initialized first)
        if (rowCheckBoxes != null) {
            rowCheckBoxes.clear();
        }
        loadData();
        updateDisplay();
        
        // Apply font sizes
        javafx.application.Platform.runLater(() -> {
            FontSizeManager.getInstance().applyToTableView(tableView);
        });
    }
    
    private void initializeData() {
        currentPageData = FXCollections.observableArrayList();
        
        tableView.setItems(currentPageData);
        tableView.setEditable(true);
        
        // Listen to sort changes and reload from database
        tableView.comparatorProperty().addListener((obs, oldVal, newVal) -> {
            handleSortChange();
        });
    }
    
    private void setupKeyboardShortcuts() {
        tableView.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (undoShortcut.match(event)) {
                handleUndo();
                event.consume();
            } else if (redoShortcut.match(event)) {
                handleRedo();
                event.consume();
            }
        });
    }
    
    private void handleUndo() {
        if (historyManager.undo()) {
            tableView.refresh();
        }
    }
    
    private void handleRedo() {
        if (historyManager.redo()) {
            tableView.refresh();
        }
    }
    
    private void executeCommandWithHistoryUpdate(app.ui.history.EditCommand command) {
        historyManager.executeCommand(command);
    }
    
    private void setupTable() {
        // Configure columns based on database schema
        
        // Thesis ID with checkbox
        setupCheckboxColumn();
        
        // Regular Thesis ID column
        colThesisId.setCellValueFactory(cellData -> 
            new javafx.beans.property.SimpleStringProperty(
                cellData.getValue().getId() != null ? cellData.getValue().getId().toString() : "-"));
        
        // Student ID (editable)
        colStudentId.setCellValueFactory(new PropertyValueFactory<>("studentId"));
        setupEditableTextColumn(colStudentId, (thesis, newValue) -> {
            String oldValue = thesis.getStudentId();
            String degree = thesis.getDegree();
            String fieldOfStudy = thesis.getFieldOfStudy();
            java.time.LocalDate submittedDate = thesis.getSubmittedDate();
            Long excludeId = thesis.getId();
            // Check for duplicate before allowing change
            if (ThesisValidation.existsDuplicate(newValue, degree, fieldOfStudy, submittedDate, excludeId)) {
                Alert alert = new Alert(Alert.AlertType.ERROR);
                alert.setTitle(i18n.getString("thesisgrid.duplicate.title"));
                alert.setHeaderText(i18n.getString("thesisgrid.duplicate.header"));
                alert.setContentText(i18n.getString("thesisgrid.duplicate.message"));
                alert.showAndWait();
                return;
            }
            FieldEditCommand<Thesis, String> command = new FieldEditCommand<>(
                thesis, i18n.getString("column.studentid"), oldValue, newValue,
                Thesis::setStudentId, Thesis::getStudentId,
                () -> thesisService.save(thesis)
            );
            executeCommandWithHistoryUpdate(command);
        });
        
        // Student name (editable)
        colStudentName.setCellValueFactory(new PropertyValueFactory<>("name"));
        setupEditableTextColumn(colStudentName, (thesis, newValue) -> {
            String oldValue = thesis.getName();
            FieldEditCommand<Thesis, String> command = new FieldEditCommand<>(
                thesis, i18n.getString("column.firstname"), oldValue, newValue,
                Thesis::setName, Thesis::getName,
                () -> thesisService.save(thesis)
            );
            executeCommandWithHistoryUpdate(command);
        });
        
        // Student surname (editable)
        colStudentSurname.setCellValueFactory(new PropertyValueFactory<>("surname"));
        setupEditableTextColumn(colStudentSurname, (thesis, newValue) -> {
            String oldValue = thesis.getSurname();
            FieldEditCommand<Thesis, String> command = new FieldEditCommand<>(
                thesis, i18n.getString("column.surname"), oldValue, newValue,
                Thesis::setSurname, Thesis::getSurname,
                () -> thesisService.save(thesis)
            );
            executeCommandWithHistoryUpdate(command);
        });
        
        colStudentEmail.setCellValueFactory(new PropertyValueFactory<>("uniEmail"));
        setupEditableTextColumn(colStudentEmail, (thesis, newValue) -> {
            String oldValue = thesis.getUniEmail();
            FieldEditCommand<Thesis, String> command = new FieldEditCommand<>(
                thesis, i18n.getString("column.uniemail"), oldValue, newValue,
                Thesis::setUniEmail, Thesis::getUniEmail,
                () -> thesisService.save(thesis)
            );
            executeCommandWithHistoryUpdate(command);
        });
        
        colPrivateEmail.setCellValueFactory(new PropertyValueFactory<>("privateEmail"));
        setupEditableTextColumn(colPrivateEmail, (thesis, newValue) -> {
            String oldValue = thesis.getPrivateEmail();
            FieldEditCommand<Thesis, String> command = new FieldEditCommand<>(
                thesis, i18n.getString("column.privateemail"), oldValue, newValue,
                Thesis::setPrivateEmail, Thesis::getPrivateEmail,
                () -> thesisService.save(thesis)
            );
            executeCommandWithHistoryUpdate(command);
        });
        
        colPhone.setCellValueFactory(new PropertyValueFactory<>("phone"));
        setupEditableTextColumn(colPhone, (thesis, newValue) -> {
            String oldValue = thesis.getPhone();
            FieldEditCommand<Thesis, String> command = new FieldEditCommand<>(
                thesis, i18n.getString("column.phone"), oldValue, newValue,
                Thesis::setPhone, Thesis::getPhone,
                () -> thesisService.save(thesis)
            );
            executeCommandWithHistoryUpdate(command);
        });
        
        colPostalAddress.setCellValueFactory(new PropertyValueFactory<>("postalAddress"));
        setupEditableTextColumn(colPostalAddress, (thesis, newValue) -> {
            String oldValue = thesis.getPostalAddress();
            FieldEditCommand<Thesis, String> command = new FieldEditCommand<>(
                thesis, i18n.getString("column.address"), oldValue, newValue,
                Thesis::setPostalAddress, Thesis::getPostalAddress,
                () -> thesisService.save(thesis)
            );
            executeCommandWithHistoryUpdate(command);
        });
        
        colDob.setCellValueFactory(new PropertyValueFactory<>("dob"));
        setupEditableDateColumn(colDob, (thesis, newValue) -> {
            LocalDate oldValue = thesis.getDob();
            FieldEditCommand<Thesis, LocalDate> command = new FieldEditCommand<>(
                thesis, i18n.getString("column.dob"), oldValue, newValue,
                Thesis::setDob, Thesis::getDob,
                () -> thesisService.save(thesis)
            );
            executeCommandWithHistoryUpdate(command);
        });
        
        colBirthPlace.setCellValueFactory(new PropertyValueFactory<>("birthPlace"));
        setupEditableTextColumn(colBirthPlace, (thesis, newValue) -> {
            String oldValue = thesis.getBirthPlace();
            FieldEditCommand<Thesis, String> command = new FieldEditCommand<>(
                thesis, i18n.getString("column.birthplace"), oldValue, newValue,
                Thesis::setBirthPlace, Thesis::getBirthPlace,
                () -> thesisService.save(thesis)
            );
            executeCommandWithHistoryUpdate(command);
        });
        
        colDegree.setCellValueFactory(new PropertyValueFactory<>("degree"));
        setupEditableComboBoxColumn(colDegree, "degree", (thesis, newValue) -> {
            String oldValue = thesis.getDegree();
            String studentId = thesis.getStudentId();
            String fieldOfStudy = thesis.getFieldOfStudy();
            java.time.LocalDate submittedDate = thesis.getSubmittedDate();
            Long excludeId = thesis.getId();
            // Check for duplicate before allowing change
            if (ThesisValidation.existsDuplicate(studentId, newValue, fieldOfStudy, submittedDate, excludeId)) {
                Alert alert = new Alert(Alert.AlertType.ERROR);
                alert.setTitle(i18n.getString("thesisgrid.duplicate.title"));
                alert.setHeaderText(i18n.getString("thesisgrid.duplicate.header"));
                alert.setContentText(i18n.getString("thesisgrid.duplicate.message"));
                alert.showAndWait();
                return;
            }
            FieldEditCommand<Thesis, String> command = new FieldEditCommand<>(
                thesis, i18n.getString("column.degree"), oldValue, newValue,
                Thesis::setDegree, Thesis::getDegree,
                () -> thesisService.save(thesis)
            );
            executeCommandWithHistoryUpdate(command);
        });
        
        colFieldOfStudy.setCellValueFactory(new PropertyValueFactory<>("fieldOfStudy"));
        setupEditableComboBoxColumn(colFieldOfStudy, "field_of_study", (thesis, newValue) -> {
            String oldValue = thesis.getFieldOfStudy();
            String studentId = thesis.getStudentId();
            String degree = thesis.getDegree();
            java.time.LocalDate submittedDate = thesis.getSubmittedDate();
            Long excludeId = thesis.getId();
            // Check for duplicate before allowing change
            if (ThesisValidation.existsDuplicate(studentId, degree, newValue, submittedDate, excludeId)) {
                Alert alert = new Alert(Alert.AlertType.ERROR);
                alert.setTitle(i18n.getString("thesisgrid.duplicate.title"));
                alert.setHeaderText(i18n.getString("thesisgrid.duplicate.header"));
                alert.setContentText(i18n.getString("thesisgrid.duplicate.message"));
                alert.showAndWait();
                return;
            }
            FieldEditCommand<Thesis, String> command = new FieldEditCommand<>(
                thesis, i18n.getString("column.fieldofstudy"), oldValue, newValue,
                Thesis::setFieldOfStudy, Thesis::getFieldOfStudy,
                () -> thesisService.save(thesis)
            );
            executeCommandWithHistoryUpdate(command);
        });
        
        colExamRegulations.setCellValueFactory(new PropertyValueFactory<>("examinationRegulations"));
        setupEditableTextColumn(colExamRegulations, (thesis, newValue) -> {
            String oldValue = thesis.getExaminationRegulations();
            FieldEditCommand<Thesis, String> command = new FieldEditCommand<>(
                thesis, i18n.getString("column.examregulations"), oldValue, newValue,
                Thesis::setExaminationRegulations, Thesis::getExaminationRegulations,
                () -> thesisService.save(thesis)
            );
            executeCommandWithHistoryUpdate(command);
        });
        
        // Thesis details (editable)
        colTitle.setCellValueFactory(new PropertyValueFactory<>("title"));
        setupEditableTextColumn(colTitle, (thesis, newValue) -> {
            String oldValue = thesis.getTitle();
            FieldEditCommand<Thesis, String> command = new FieldEditCommand<>(
                thesis, i18n.getString("column.thesistitle"), oldValue, newValue,
                Thesis::setTitle, Thesis::getTitle,
                () -> thesisService.save(thesis)
            );
            executeCommandWithHistoryUpdate(command);
        });
        
        colExaminer.setCellValueFactory(new PropertyValueFactory<>("examiner"));
        setupEditableComboBoxColumn(colExaminer, "examiner", (thesis, newValue) -> {
            String oldValue = thesis.getExaminer();
            FieldEditCommand<Thesis, String> command = new FieldEditCommand<>(
                thesis, i18n.getString("column.examiner"), oldValue, newValue,
                Thesis::setExaminer, Thesis::getExaminer,
                () -> thesisService.save(thesis)
            );
            executeCommandWithHistoryUpdate(command);
        });
        
        colReviewer.setCellValueFactory(new PropertyValueFactory<>("reviewer"));
        setupEditableComboBoxColumn(colReviewer, "reviewer", (thesis, newValue) -> {
            String oldValue = thesis.getReviewer();
            FieldEditCommand<Thesis, String> command = new FieldEditCommand<>(
                thesis, i18n.getString("column.reviewer"), oldValue, newValue,
                Thesis::setReviewer, Thesis::getReviewer,
                () -> thesisService.save(thesis)
            );
            executeCommandWithHistoryUpdate(command);
        });
        
        // Date columns (editable)
        colStartDate.setCellValueFactory(new PropertyValueFactory<>("startDate"));
        setupEditableDateColumnWithValidation(colStartDate, (thesis, newValue) -> {
            LocalDate oldValue = thesis.getStartDate();
            FieldEditCommand<Thesis, LocalDate> command = new FieldEditCommand<>(
                thesis, i18n.getString("column.startdate"), oldValue, newValue,
                Thesis::setStartDate, Thesis::getStartDate,
                () -> thesisService.save(thesis)
            );
            executeCommandWithHistoryUpdate(command);
        }, (thesis, newValue) -> {
            String error = ThesisValidation.validateStartDate(newValue, false);
            if (error != null) return error;
            return ThesisValidation.validateStartDateWithExistingEndDate(newValue, thesis.getEndDate());
        });
        
        colEndDate.setCellValueFactory(new PropertyValueFactory<>("endDate"));
        setupEditableDateColumnWithValidation(colEndDate, (thesis, newValue) -> {
            LocalDate oldValue = thesis.getEndDate();
            FieldEditCommand<Thesis, LocalDate> command = new FieldEditCommand<>(
                thesis, i18n.getString("column.enddate"), oldValue, newValue,
                Thesis::setEndDate, Thesis::getEndDate,
                () -> thesisService.save(thesis)
            );
            executeCommandWithHistoryUpdate(command);
        }, (thesis, newValue) -> {
            String error = ThesisValidation.validateEndDate(newValue, false);
            if (error != null) return error;
            return ThesisValidation.validateEndDateWithExistingStartDate(thesis.getStartDate(), newValue);
        });
        
        colSubmittedDate.setCellValueFactory(new PropertyValueFactory<>("submittedDate"));
        setupEditableDateColumnWithValidation(colSubmittedDate, (thesis, newValue) -> {
            LocalDate oldValue = thesis.getSubmittedDate();
            String studentId = thesis.getStudentId();
            String degree = thesis.getDegree();
            String fieldOfStudy = thesis.getFieldOfStudy();
            Long excludeId = thesis.getId();
            // Check for duplicate before allowing change
            if (ThesisValidation.existsDuplicate(studentId, degree, fieldOfStudy, newValue, excludeId)) {
                Alert alert = new Alert(Alert.AlertType.ERROR);
                alert.setTitle(i18n.getString("thesisgrid.duplicate.title"));
                alert.setHeaderText(i18n.getString("thesisgrid.duplicate.header"));
                alert.setContentText(i18n.getString("thesisgrid.duplicate.message"));
                alert.showAndWait();
                return;
            }
            FieldEditCommand<Thesis, LocalDate> command = new FieldEditCommand<>(
                thesis, i18n.getString("column.submitted"), oldValue, newValue,
                Thesis::setSubmittedDate, Thesis::getSubmittedDate,
                () -> thesisService.save(thesis)
            );
            executeCommandWithHistoryUpdate(command);
        }, (thesis, newValue) -> {
            String error = ThesisValidation.validateSubmittedDate(newValue, false);
            if (error != null) return error;
            return ThesisValidation.validateSubmittedDateWithExistingStartDate(thesis.getStartDate(), newValue);
        });
        
        // Email sent status columns (editable checkboxes with confirmation)
        colRegistrationEmailSent.setCellValueFactory(new PropertyValueFactory<>("registrationEmailSent"));
        colRegistrationEmailSent.setCellFactory(col -> new TableCell<Thesis, Boolean>() {
            private final CheckBox checkBox = new CheckBox();
            
            {
                checkBox.setOnAction(event -> {
                    Thesis thesis = getTableRow().getItem();
                    if (thesis != null) {
                        boolean newValue = checkBox.isSelected();
                        boolean oldValue = thesis.getRegistrationEmailSent();
                        
                        // Show confirmation dialog
                        Alert confirmAlert = new Alert(Alert.AlertType.CONFIRMATION);
                        confirmAlert.setTitle(i18n.getString("thesisgrid.confirm.change.title"));
                        confirmAlert.setHeaderText(i18n.getString("thesisgrid.confirm.change.emailstatus.header", "Registration"));
                        confirmAlert.setContentText(i18n.getString("thesisgrid.confirm.change.emailstatus.message", "registration", newValue ? i18n.getString("thesisgrid.emailstatus.sent") : i18n.getString("thesisgrid.emailstatus.notsent")));
                        
                        Optional<ButtonType> result = confirmAlert.showAndWait();
                        if (result.isPresent() && result.get() == ButtonType.OK) {
                            FieldEditCommand<Thesis, Boolean> command = new FieldEditCommand<>(
                                thesis, i18n.getString("column.regemail"), oldValue, newValue,
                                (t, v) -> t.setRegistrationEmailSent(v),
                                t -> t.getRegistrationEmailSent(),
                                () -> thesisService.save(thesis)
                            );
                            executeCommandWithHistoryUpdate(command);
                        } else {
                            // Revert checkbox
                            checkBox.setSelected(oldValue);
                        }
                    }
                });
            }
            
            @Override
            protected void updateItem(Boolean item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                } else {
                    checkBox.setSelected(item);
                    setGraphic(checkBox);
                }
            }
        });
        
        colSubmissionEmailSent.setCellValueFactory(new PropertyValueFactory<>("submissionEmailSent"));
        colSubmissionEmailSent.setCellFactory(col -> new TableCell<Thesis, Boolean>() {
            private final CheckBox checkBox = new CheckBox();
            
            {
                checkBox.setOnAction(event -> {
                    Thesis thesis = getTableRow().getItem();
                    if (thesis != null) {
                        boolean newValue = checkBox.isSelected();
                        boolean oldValue = thesis.getSubmissionEmailSent();
                        
                        // Show confirmation dialog
                        Alert confirmAlert = new Alert(Alert.AlertType.CONFIRMATION);
                        confirmAlert.setTitle(i18n.getString("thesisgrid.confirm.change.title"));
                        confirmAlert.setHeaderText(i18n.getString("thesisgrid.confirm.change.emailstatus.header", "Submission"));
                        confirmAlert.setContentText(i18n.getString("thesisgrid.confirm.change.emailstatus.message", "submission", newValue ? i18n.getString("thesisgrid.emailstatus.sent") : i18n.getString("thesisgrid.emailstatus.notsent")));
                        
                        Optional<ButtonType> result = confirmAlert.showAndWait();
                        if (result.isPresent() && result.get() == ButtonType.OK) {
                            FieldEditCommand<Thesis, Boolean> command = new FieldEditCommand<>(
                                thesis, i18n.getString("column.subemail"), oldValue, newValue,
                                (t, v) -> t.setSubmissionEmailSent(v),
                                t -> t.getSubmissionEmailSent(),
                                () -> thesisService.save(thesis)
                            );
                            executeCommandWithHistoryUpdate(command);
                        } else {
                            // Revert checkbox
                            checkBox.setSelected(oldValue);
                        }
                    }
                });
            }
            
            @Override
            protected void updateItem(Boolean item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                } else {
                    checkBox.setSelected(item);
                    setGraphic(checkBox);
                }
            }
        });
        
        colDeadlineEmailSent.setCellValueFactory(new PropertyValueFactory<>("deadlineEmailSent"));
        colDeadlineEmailSent.setCellFactory(col -> new TableCell<Thesis, Boolean>() {
            private final CheckBox checkBox = new CheckBox();
            
            {
                checkBox.setOnAction(event -> {
                    Thesis thesis = getTableRow().getItem();
                    if (thesis != null) {
                        boolean newValue = checkBox.isSelected();
                        boolean oldValue = thesis.getDeadlineEmailSent();
                        
                        // Show confirmation dialog
                        Alert confirmAlert = new Alert(Alert.AlertType.CONFIRMATION);
                        confirmAlert.setTitle(i18n.getString("thesisgrid.confirm.change.title"));
                        confirmAlert.setHeaderText(i18n.getString("thesisgrid.confirm.change.emailstatus.header", "Deadline"));
                        confirmAlert.setContentText(i18n.getString("thesisgrid.confirm.change.emailstatus.message", "deadline", newValue ? i18n.getString("thesisgrid.emailstatus.sent") : i18n.getString("thesisgrid.emailstatus.notsent")));
                        
                        Optional<ButtonType> result = confirmAlert.showAndWait();
                        if (result.isPresent() && result.get() == ButtonType.OK) {
                            FieldEditCommand<Thesis, Boolean> command = new FieldEditCommand<>(
                                thesis, i18n.getString("column.deadlineemail"), oldValue, newValue,
                                (t, v) -> t.setDeadlineEmailSent(v),
                                t -> t.getDeadlineEmailSent(),
                                () -> thesisService.save(thesis)
                            );
                            executeCommandWithHistoryUpdate(command);
                        } else {
                            // Revert checkbox
                            checkBox.setSelected(oldValue);
                        }
                    }
                });
            }
            
            @Override
            protected void updateItem(Boolean item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                } else {
                    checkBox.setSelected(item);
                    setGraphic(checkBox);
                }
            }
        });
        
        // Language (editable ComboBox)
        colPreferredLang.setCellValueFactory(new PropertyValueFactory<>("preferredLang"));
        setupEditableComboBoxColumn(colPreferredLang, "language", (thesis, newValue) -> {
            String normalizedValue = I18nManager.normalizeLanguageCode(newValue);
            String oldValue = thesis.getPreferredLang();
            FieldEditCommand<Thesis, String> command = new FieldEditCommand<>(
                thesis, i18n.getString("column.lang"), oldValue, normalizedValue,
                Thesis::setPreferredLang, Thesis::getPreferredLang,
                () -> thesisService.save(thesis)
            );
            executeCommandWithHistoryUpdate(command);
        });
        
        // Boolean columns (editable checkboxes with confirmation)
        colAlumniPart.setCellValueFactory(new PropertyValueFactory<>("alumniParticipation"));
        colAlumniPart.setCellFactory(col -> new TableCell<Thesis, Boolean>() {
            private final CheckBox checkBox = new CheckBox();
            
            {
                checkBox.setOnAction(event -> {
                    Thesis thesis = getTableRow().getItem();
                    if (thesis != null) {
                        boolean newValue = checkBox.isSelected();
                        boolean oldValue = thesis.getAlumniParticipation() != null ? thesis.getAlumniParticipation() : false;
                        
                        // Show confirmation dialog
                        Alert confirmAlert = new Alert(Alert.AlertType.CONFIRMATION);
                        confirmAlert.setTitle(i18n.getString("thesisgrid.confirm.change.title"));
                        confirmAlert.setHeaderText(i18n.getString("thesisgrid.confirm.change.alumni.header"));
                        confirmAlert.setContentText(i18n.getString("thesisgrid.confirm.change.alumni.message", newValue ? i18n.getString("common.yes") : i18n.getString("common.no")));
                        
                        Optional<ButtonType> result = confirmAlert.showAndWait();
                        if (result.isPresent() && result.get() == ButtonType.OK) {
                            FieldEditCommand<Thesis, Boolean> command = new FieldEditCommand<>(
                                thesis, i18n.getString("column.alumni"), oldValue, newValue,
                                Thesis::setAlumniParticipation, Thesis::getAlumniParticipation,
                                () -> thesisService.save(thesis)
                            );
                            executeCommandWithHistoryUpdate(command);
                        } else {
                            // Revert checkbox
                            checkBox.setSelected(oldValue);
                        }
                    }
                });
            }
            
            @Override
            protected void updateItem(Boolean item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                } else {
                    checkBox.setSelected(item);
                    setGraphic(checkBox);
                }
            }
        });
        
        colRequirementMet.setCellValueFactory(new PropertyValueFactory<>("requirementMet"));
        colRequirementMet.setCellFactory(col -> new TableCell<Thesis, Boolean>() {
            private final CheckBox checkBox = new CheckBox();
            
            {
                checkBox.setOnAction(event -> {
                    Thesis thesis = getTableRow().getItem();
                    if (thesis != null) {
                        boolean newValue = checkBox.isSelected();
                        boolean oldValue = thesis.getRequirementMet() != null ? thesis.getRequirementMet() : false;
                        
                        // Show confirmation dialog
                        Alert confirmAlert = new Alert(Alert.AlertType.CONFIRMATION);
                        confirmAlert.setTitle(i18n.getString("thesisgrid.confirm.change.title"));
                        confirmAlert.setHeaderText(i18n.getString("thesisgrid.confirm.change.requirement.header"));
                        confirmAlert.setContentText(i18n.getString("thesisgrid.confirm.change.requirement.message", newValue ? i18n.getString("common.yes") : i18n.getString("common.no")));
                        
                        Optional<ButtonType> result = confirmAlert.showAndWait();
                        if (result.isPresent() && result.get() == ButtonType.OK) {
                            FieldEditCommand<Thesis, Boolean> command = new FieldEditCommand<>(
                                thesis, i18n.getString("column.reqmet"), oldValue, newValue,
                                Thesis::setRequirementMet, Thesis::getRequirementMet,
                                () -> thesisService.save(thesis)
                            );
                            executeCommandWithHistoryUpdate(command);
                        } else {
                            // Revert checkbox
                            checkBox.setSelected(oldValue);
                        }
                    }
                });
            }
            
            @Override
            protected void updateItem(Boolean item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                } else {
                    checkBox.setSelected(item);
                    setGraphic(checkBox);
                }
            }
        });
        
        // Comment (editable)
        colComment.setCellValueFactory(new PropertyValueFactory<>("comment"));
        setupEditableTextColumn(colComment, (thesis, newValue) -> {
            String oldValue = thesis.getComment();
            FieldEditCommand<Thesis, String> command = new FieldEditCommand<>(
                thesis, i18n.getString("column.comment"), oldValue, newValue,
                Thesis::setComment, Thesis::getComment,
                () -> thesisService.save(thesis)
            );
            executeCommandWithHistoryUpdate(command);
        });
        
        // Research Group (editable)
        colResearchGroup.setCellValueFactory(new PropertyValueFactory<>("researchGroup"));
        setupEditableTextColumn(colResearchGroup, (thesis, newValue) -> {
            String oldValue = thesis.getResearchGroup();
            FieldEditCommand<Thesis, String> command = new FieldEditCommand<>(
                thesis, i18n.getString("column.researchgroup"), oldValue, newValue,
                Thesis::setResearchGroup, Thesis::getResearchGroup,
                () -> thesisService.save(thesis)
            );
            executeCommandWithHistoryUpdate(command);
        });
        
        // Extension 1 (editable date)
        colExtension1.setCellValueFactory(new PropertyValueFactory<>("extension1"));
        setupEditableDateColumn(colExtension1, (thesis, newValue) -> {
            LocalDate oldValue = thesis.getExtension1();
            FieldEditCommand<Thesis, LocalDate> command = new FieldEditCommand<>(
                thesis, i18n.getString("column.extension1"), oldValue, newValue,
                Thesis::setExtension1, Thesis::getExtension1,
                () -> thesisService.save(thesis)
            );
            executeCommandWithHistoryUpdate(command);
        });
        
        // Extension 2 (editable date)
        colExtension2.setCellValueFactory(new PropertyValueFactory<>("extension2"));
        setupEditableDateColumn(colExtension2, (thesis, newValue) -> {
            LocalDate oldValue = thesis.getExtension2();
            FieldEditCommand<Thesis, LocalDate> command = new FieldEditCommand<>(
                thesis, i18n.getString("column.extension2"), oldValue, newValue,
                Thesis::setExtension2, Thesis::getExtension2,
                () -> thesisService.save(thesis)
            );
            executeCommandWithHistoryUpdate(command);
        });
        
        // First Review Deadline (editable date)
        colFirstReviewDeadline.setCellValueFactory(new PropertyValueFactory<>("firstReviewDeadline"));
        setupEditableDateColumnWithValidation(colFirstReviewDeadline, (thesis, newValue) -> {
            LocalDate oldValue = thesis.getFirstReviewDeadline();
            FieldEditCommand<Thesis, LocalDate> command = new FieldEditCommand<>(
                thesis, i18n.getString("column.firstreviewdeadline"), oldValue, newValue,
                Thesis::setFirstReviewDeadline, Thesis::getFirstReviewDeadline,
                () -> thesisService.save(thesis)
            );
            executeCommandWithHistoryUpdate(command);
        }, (thesis, newValue) -> {
            return ThesisValidation.validateFirstReviewDeadlineChronology(
                thesis.getStartDate(), thesis.getSubmittedDate(), newValue);
        });
        
        // First Review Received Date (editable date)
        colFirstReviewReceivedDate.setCellValueFactory(new PropertyValueFactory<>("firstReviewReceivedDate"));
        setupEditableDateColumnWithValidation(colFirstReviewReceivedDate, (thesis, newValue) -> {
            LocalDate oldValue = thesis.getFirstReviewReceivedDate();
            FieldEditCommand<Thesis, LocalDate> command = new FieldEditCommand<>(
                thesis, i18n.getString("column.firstreviewreceived"), oldValue, newValue,
                Thesis::setFirstReviewReceivedDate, Thesis::getFirstReviewReceivedDate,
                () -> thesisService.save(thesis)
            );
            executeCommandWithHistoryUpdate(command);
        }, (thesis, newValue) -> {
            return ThesisValidation.validateFirstReviewReceivedChronology(
                thesis.getStartDate(), thesis.getSubmittedDate(), newValue);
        });
        
        // Defense Date (editable date)
        colDefenseDate.setCellValueFactory(new PropertyValueFactory<>("defenseDate"));
        setupEditableDateColumnWithValidation(colDefenseDate, (thesis, newValue) -> {
            LocalDate oldValue = thesis.getDefenseDate();
            FieldEditCommand<Thesis, LocalDate> command = new FieldEditCommand<>(
                thesis, i18n.getString("column.defensedate"), oldValue, newValue,
                Thesis::setDefenseDate, Thesis::getDefenseDate,
                () -> thesisService.save(thesis)
            );
            executeCommandWithHistoryUpdate(command);
        }, (thesis, newValue) -> {
            return ThesisValidation.validateDefenseDateChronology(
                thesis.getStartDate(), thesis.getSubmittedDate(), 
                thesis.getFirstReviewReceivedDate(), newValue);
        });
        
        // Degree Completion Date (editable date)
        colDegreeCompletionDate.setCellValueFactory(new PropertyValueFactory<>("degreeCompletionDate"));
        setupEditableDateColumnWithValidation(colDegreeCompletionDate, (thesis, newValue) -> {
            LocalDate oldValue = thesis.getDegreeCompletionDate();
            FieldEditCommand<Thesis, LocalDate> command = new FieldEditCommand<>(
                thesis, i18n.getString("column.degreecompletiondate"), oldValue, newValue,
                Thesis::setDegreeCompletionDate, Thesis::getDegreeCompletionDate,
                () -> thesisService.save(thesis)
            );
            executeCommandWithHistoryUpdate(command);
        }, (thesis, newValue) -> {
            return ThesisValidation.validateDegreeCompletionDateChronology(
                thesis.getStartDate(), thesis.getSubmittedDate(), 
                thesis.getDefenseDate(), newValue);
        });
        
        // Certificate Issued (editable checkbox with confirmation)
        colCertificateIssued.setCellValueFactory(new PropertyValueFactory<>("certificateIssued"));
        colCertificateIssued.setCellFactory(col -> new TableCell<Thesis, Boolean>() {
            private final CheckBox checkBox = new CheckBox();
            
            {
                checkBox.setOnAction(event -> {
                    Thesis thesis = getTableRow().getItem();
                    if (thesis != null) {
                        boolean newValue = checkBox.isSelected();
                        boolean oldValue = thesis.getCertificateIssued() != null ? thesis.getCertificateIssued() : false;
                        
                        // Show confirmation dialog
                        Alert confirmAlert = new Alert(Alert.AlertType.CONFIRMATION);
                        confirmAlert.setTitle(i18n.getString("thesisgrid.confirm.change.title"));
                        confirmAlert.setHeaderText(i18n.getString("thesisgrid.confirm.change.certificate.header"));
                        confirmAlert.setContentText(i18n.getString("thesisgrid.confirm.change.certificate.message", newValue ? i18n.getString("common.yes") : i18n.getString("common.no")));
                        
                        Optional<ButtonType> result = confirmAlert.showAndWait();
                        if (result.isPresent() && result.get() == ButtonType.OK) {
                            FieldEditCommand<Thesis, Boolean> command = new FieldEditCommand<>(
                                thesis, i18n.getString("column.certificateissued"), oldValue, newValue,
                                Thesis::setCertificateIssued, Thesis::getCertificateIssued,
                                () -> thesisService.save(thesis)
                            );
                            executeCommandWithHistoryUpdate(command);
                        } else {
                            // Revert checkbox
                            checkBox.setSelected(oldValue);
                        }
                    }
                });
            }
            
            @Override
            protected void updateItem(Boolean item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                } else {
                    checkBox.setSelected(item);
                    setGraphic(checkBox);
                }
            }
        });
        
        // Certificate Issue Date (editable date)
        colCertificateIssueDate.setCellValueFactory(new PropertyValueFactory<>("certificateIssueDate"));
        setupEditableDateColumnWithValidation(colCertificateIssueDate, (thesis, newValue) -> {
            LocalDate oldValue = thesis.getCertificateIssueDate();
            FieldEditCommand<Thesis, LocalDate> command = new FieldEditCommand<>(
                thesis, i18n.getString("column.certificateissuedate"), oldValue, newValue,
                Thesis::setCertificateIssueDate, Thesis::getCertificateIssueDate,
                () -> thesisService.save(thesis)
            );
            executeCommandWithHistoryUpdate(command);
        }, (thesis, newValue) -> {
            return ThesisValidation.validateCertificateIssueDateChronology(
                thesis.getStartDate(), thesis.getSubmittedDate(), 
                thesis.getDegreeCompletionDate(), newValue);
        });
        
        // Form Version (editable)
        colFormVersion.setCellValueFactory(new PropertyValueFactory<>("formVersion"));
        setupEditableTextColumn(colFormVersion, (thesis, newValue) -> {
            String oldValue = thesis.getFormVersion();
            FieldEditCommand<Thesis, String> command = new FieldEditCommand<>(
                thesis, i18n.getString("column.formversion"), oldValue, newValue,
                Thesis::setFormVersion, Thesis::getFormVersion,
                () -> thesisService.save(thesis)
            );
            executeCommandWithHistoryUpdate(command);
        });
        
        // Is External Thesis (editable checkbox with confirmation)
        colIsExternalThesis.setCellValueFactory(new PropertyValueFactory<>("isExternalThesis"));
        colIsExternalThesis.setCellFactory(col -> new TableCell<Thesis, Boolean>() {
            private final CheckBox checkBox = new CheckBox();
            
            {
                checkBox.setOnAction(event -> {
                    Thesis thesis = getTableRow().getItem();
                    if (thesis != null) {
                        boolean newValue = checkBox.isSelected();
                        boolean oldValue = thesis.getIsExternalThesis() != null ? thesis.getIsExternalThesis() : false;
                        
                        // Show confirmation dialog
                        Alert confirmAlert = new Alert(Alert.AlertType.CONFIRMATION);
                        confirmAlert.setTitle(i18n.getString("thesisgrid.confirm.change.title"));
                        confirmAlert.setHeaderText(i18n.getString("thesisgrid.confirm.change.external.header"));
                        confirmAlert.setContentText(i18n.getString("thesisgrid.confirm.change.external.message", newValue ? i18n.getString("thesisgrid.status.external") : i18n.getString("thesisgrid.status.internal")));
                        
                        Optional<ButtonType> result = confirmAlert.showAndWait();
                        if (result.isPresent() && result.get() == ButtonType.OK) {
                            FieldEditCommand<Thesis, Boolean> command = new FieldEditCommand<>(
                                thesis, i18n.getString("column.externalthesis"), oldValue, newValue,
                                Thesis::setIsExternalThesis, Thesis::getIsExternalThesis,
                                () -> thesisService.save(thesis)
                            );
                            executeCommandWithHistoryUpdate(command);
                        } else {
                            // Revert checkbox
                            checkBox.setSelected(oldValue);
                        }
                    }
                });
            }
            
            @Override
            protected void updateItem(Boolean item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                } else {
                    checkBox.setSelected(item);
                    setGraphic(checkBox);
                }
            }
        });
        
        // Timestamp columns (non-editable)
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault());
        colCreatedAt.setCellValueFactory(cellData -> {
            Instant createdAt = cellData.getValue().getCreatedAt();
            return new javafx.beans.property.SimpleStringProperty(
                createdAt != null ? formatter.format(createdAt) : i18n.getString("common.na"));
        });
        colUpdatedAt.setCellValueFactory(cellData -> {
            Instant updatedAt = cellData.getValue().getUpdatedAt();
            return new javafx.beans.property.SimpleStringProperty(
                updatedAt != null ? formatter.format(updatedAt) : i18n.getString("common.na"));
        });
        
        // Setup actions column
        setupActionsColumn();
    }
    
    @FunctionalInterface
    private interface CellUpdateHandler<T> {
        void update(Thesis thesis, T newValue);
    }
    
    @FunctionalInterface
    private interface DateValidator {
        String validate(Thesis thesis, LocalDate value); // Returns error message or null if valid
    }
    
    private void setupEditableTextColumn(TableColumn<Thesis, String> column, CellUpdateHandler<String> updateHandler) {
        column.setEditable(false); // Disable default editing behavior
        column.setCellFactory(col -> new TableCell<Thesis, String>() {
            private TextField textField;
            private String originalValue;
            private Thesis editingThesis;
            
            {
                // Enable editing only on double-click
                setOnMouseClicked(event -> {
                    if (event.getClickCount() == 2 && !isEmpty()) {
                        // Temporarily enable column editing
                        column.setEditable(true);
                        getTableView().edit(getIndex(), getTableColumn());
                        column.setEditable(false);
                        event.consume();
                    }
                });
            }
            
            @Override
            public void startEdit() {
                super.startEdit();
                if (textField == null) {
                    createTextField();
                }
                editingThesis = getTableView().getItems().get(getIndex());
                originalValue = getItem();
                textField.setText(originalValue != null ? originalValue : "");
                setText(null);
                setGraphic(textField);
                textField.selectAll();
                textField.requestFocus();
            }
            
            @Override
            public void cancelEdit() {
                super.cancelEdit();
                setText(getItem());
                setGraphic(null);
            }
            
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setText(null);
                    setGraphic(null);
                } else {
                    if (isEditing()) {
                        if (textField != null) {
                            textField.setText(getItem());
                        }
                        setText(null);
                        setGraphic(textField);
                    } else {
                        setText(getItem());
                        setGraphic(null);
                    }
                }
            }
            
            private void createTextField() {
                textField = new TextField();
                textField.setOnKeyPressed(event -> {
                    switch (event.getCode()) {
                        case ENTER:
                            commitValue();
                            event.consume();
                            break;
                        case ESCAPE:
                            textField.setText(originalValue);
                            cancelEdit();
                            event.consume();
                            break;
                        default:
                            break;
                    }
                });
                textField.focusedProperty().addListener((obs, oldVal, newVal) -> {
                    if (!newVal) {
                        // Lost focus - cancel edit and restore original value
                        textField.setText(originalValue);
                        cancelEdit();
                    }
                });
            }
            
            private void commitValue() {
                if (editingThesis == null) {
                    return;
                }
                String newValue = ValidationUtils.sanitize(textField.getText());
                updateHandler.update(editingThesis, newValue);
                commitEdit(newValue);
                getTableView().refresh();
                editingThesis = null;
                getTableView().requestFocus();
            }
        });
    }
    
    private void setupEditableDateColumn(TableColumn<Thesis, LocalDate> column, CellUpdateHandler<LocalDate> updateHandler) {
        setupEditableDateColumnWithValidation(column, updateHandler, null);
    }
    
    private void setupEditableDateColumnWithValidation(TableColumn<Thesis, LocalDate> column, CellUpdateHandler<LocalDate> updateHandler, DateValidator validator) {
        column.setEditable(false); // Disable default editing behavior
        column.setCellFactory(col -> new TableCell<Thesis, LocalDate>() {
            private DatePicker datePicker;
            private LocalDate originalValue;
            private Thesis editingThesis;
            private final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd.MM.yyyy");
            
            {
                // Enable editing only on double-click
                setOnMouseClicked(event -> {
                    if (event.getClickCount() == 2 && !isEmpty()) {
                        // Temporarily enable column editing
                        column.setEditable(true);
                        getTableView().edit(getIndex(), getTableColumn());
                        column.setEditable(false);
                        event.consume();
                    }
                });
            }
            
            @Override
            public void startEdit() {
                super.startEdit();
                if (datePicker == null) {
                    createDatePicker();
                }
                editingThesis = getTableView().getItems().get(getIndex());
                originalValue = getItem();
                datePicker.setValue(originalValue);
                setText(null);
                setGraphic(datePicker);
                datePicker.requestFocus();
                datePicker.show();
            }
            
            @Override
            public void cancelEdit() {
                super.cancelEdit();
                setText(getItem() != null ? getItem().format(formatter) : null);
                setGraphic(null);
            }
            
            @Override
            protected void updateItem(LocalDate item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                } else {
                    if (isEditing()) {
                        if (datePicker != null) {
                            datePicker.setValue(getItem());
                        }
                        setText(null);
                        setGraphic(datePicker);
                    } else {
                        setText(item.format(formatter));
                        setGraphic(null);
                    }
                }
            }
            
            private void createDatePicker() {
                datePicker = new DatePicker();
                datePicker.setOnKeyPressed(event -> {
                    switch (event.getCode()) {
                        case ENTER:
                            commitValue();
                            event.consume();
                            break;
                        case ESCAPE:
                            datePicker.setValue(originalValue);
                            cancelEdit();
                            event.consume();
                            break;
                        default:
                            break;
                    }
                });
                datePicker.focusedProperty().addListener((obs, oldVal, newVal) -> {
                    if (!newVal && !datePicker.isShowing()) {
                        // Lost focus and popup is closed - cancel edit and restore original value
                        datePicker.setValue(originalValue);
                        cancelEdit();
                    }
                });
            }
            
            private void commitValue() {
                if (editingThesis == null) {
                    return;
                }
                LocalDate newValue = datePicker.getValue();
                
                // Validate if validator is provided
                if (validator != null) {
                    String errorMessage = validator.validate(editingThesis, newValue);
                    if (errorMessage != null) {
                        // Show error notification and keep editing
                        app.services.DesktopNotificationService.getInstance()
                            .notifyImportExport(i18n.getString("settings.validation.error.title"), "failed", errorMessage);
                        datePicker.requestFocus();
                        return; // Don't commit invalid value
                    }
                }
                
                updateHandler.update(editingThesis, newValue);
                commitEdit(newValue);
                getTableView().refresh();
                editingThesis = null;
                getTableView().requestFocus();
            }
        });
    }
    
    private void setupEditableComboBoxColumn(TableColumn<Thesis, String> column, String dropdownCategory, CellUpdateHandler<String> updateHandler) {
        column.setEditable(false); // Disable default editing behavior
        column.setCellFactory(col -> new TableCell<Thesis, String>() {
            private ComboBox<String> comboBox;
            private String originalValue;
            private Thesis editingThesis;
            
            {
                // Enable editing only on double-click
                setOnMouseClicked(event -> {
                    if (event.getClickCount() == 2 && !isEmpty()) {
                        // Temporarily enable column editing
                        column.setEditable(true);
                        getTableView().edit(getIndex(), getTableColumn());
                        column.setEditable(false);
                        event.consume();
                    }
                });
            }
            
            @Override
            public void startEdit() {
                super.startEdit();
                if (comboBox == null) {
                    createComboBox();
                }
                editingThesis = getTableView().getItems().get(getIndex());
                originalValue = getItem();
                comboBox.setValue(originalValue != null ? originalValue : "");
                setText(null);
                setGraphic(comboBox);
                comboBox.requestFocus();
                comboBox.show(); // Open dropdown automatically
            }
            
            @Override
            public void cancelEdit() {
                super.cancelEdit();
                setText(getItem());
                setGraphic(null);
            }
            
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setText(null);
                    setGraphic(null);
                } else {
                    if (isEditing()) {
                        if (comboBox != null) {
                            comboBox.setValue(getItem());
                        }
                        setText(null);
                        setGraphic(comboBox);
                    } else {
                        setText(getItem());
                        setGraphic(null);
                    }
                }
            }
            
            private void createComboBox() {
                comboBox = new ComboBox<>();
                comboBox.setEditable(true);
                comboBox.setPrefWidth(column.getWidth() - 10);
                
                // Load dropdown values from ConfigService
                comboBox.getItems().clear();
                List<String> values = configService.getDropdownValues(dropdownCategory);
                if ("language".equals(dropdownCategory)) {
                    LinkedHashSet<String> normalized = new LinkedHashSet<>();
                    for (String value : values) {
                        normalized.add(I18nManager.normalizeLanguageCode(value));
                    }
                    comboBox.getItems().addAll(normalized);
                } else {
                    comboBox.getItems().addAll(values);
                }
                
                comboBox.setOnKeyPressed(event -> {
                    switch (event.getCode()) {
                        case ENTER:
                            commitValue();
                            event.consume();
                            break;
                        case ESCAPE:
                            comboBox.setValue(originalValue);
                            cancelEdit();
                            event.consume();
                            break;
                        default:
                            break;
                    }
                });
                
                // Commit on selection change
                comboBox.setOnAction(event -> {
                    commitValue();
                });
                
                comboBox.focusedProperty().addListener((obs, oldVal, newVal) -> {
                    if (!newVal && isEditing()) {
                        // Lost focus - commit current value
                        commitValue();
                    }
                });
            }
            
            private void commitValue() {
                if (editingThesis == null) {
                    return;
                }
                String newValue = comboBox.getValue();
                if (newValue != null && !newValue.trim().isEmpty()) {
                    String valueToStore = newValue.trim();
                    if ("language".equals(dropdownCategory)) {
                        valueToStore = I18nManager.normalizeLanguageCode(valueToStore);
                    }
                    updateHandler.update(editingThesis, valueToStore);
                    commitEdit(valueToStore);
                } else {
                    // If empty, restore original
                    comboBox.setValue(originalValue);
                    cancelEdit();
                    return;
                }
                getTableView().refresh();
                editingThesis = null;
                getTableView().requestFocus();
            }
        });
    }
    
    private void setupBooleanColumn(TableColumn<Thesis, Boolean> column) {
        column.setCellFactory(col -> new TableCell<Thesis, Boolean>() {
            private final CheckBox checkBox = new CheckBox();
            
            {
                checkBox.setDisable(true);
                checkBox.setStyle("-fx-opacity: 1.0;");
                setStyle("-fx-alignment: center;");
            }
            
            @Override
            protected void updateItem(Boolean value, boolean empty) {
                super.updateItem(value, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    checkBox.setSelected(value != null && value);
                    setGraphic(checkBox);
                }
            }
        });
    }
    
    private void setupCheckboxColumn() {
        colCheckbox.setCellFactory(column -> new TableCell<Thesis, Void>() {
            private final CheckBox checkBox = new CheckBox();
            private Long recordId;
            
            {
                checkBox.getStyleClass().add("grid-checkbox");
                // Always initialize as unselected
                
                checkBox.selectedProperty().addListener((obs, oldVal, newVal) -> {
                    if (!isEmpty() && recordId != null) {
                        Thesis thesis = getTableView().getItems().get(getIndex());
                        if (newVal) {
                            rowCheckBoxes.put(thesis, checkBox);
                        } else {
                            rowCheckBoxes.remove(thesis);
                        }
                        updateLabels();
                        updateBulkActionsState();
                    }
                });
            }
            
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                    recordId = null;
                    checkBox.setSelected(false); // Ensure checkbox is deselected when cell is empty
                } else {
                    Thesis thesis = getTableView().getItems().get(getIndex());
                    recordId = thesis.getId();
                    checkBox.setUserData(recordId); // Store ID as user data
                    // Only select if this thesis is in the rowCheckBoxes map
                    boolean shouldBeSelected = rowCheckBoxes.containsKey(thesis);
                    checkBox.setSelected(shouldBeSelected);
                    setGraphic(checkBox);
                }
            }
        });
        
        // Setup select all checkbox in column header
        CheckBox headerCheckbox = new CheckBox();
        headerCheckbox.getStyleClass().add("grid-header-checkbox");
        headerCheckbox.setSelected(false); // Initialize as unselected
        colCheckbox.setGraphic(headerCheckbox);
        
        headerCheckbox.setOnAction(e -> {
            boolean selected = headerCheckbox.isSelected();
            rowCheckBoxes.clear();
            if (selected) {
                for (Thesis thesis : currentPageData) {
                    CheckBox cb = new CheckBox();
                    cb.setSelected(true);
                    cb.setUserData(thesis.getId());
                    rowCheckBoxes.put(thesis, cb);
                }
            }
            tableView.refresh();
            updateLabels();
            updateBulkActionsState();
        });
    }
    
    private void setupActionsColumn() {
        colActions.setCellFactory(column -> new TableCell<Thesis, Void>() {
            private final Button editBtn = new Button();
            private final Button emailBtn = new Button();
            private final Button deleteBtn = new Button();
            private final HBox buttons = new HBox(5, editBtn, emailBtn, deleteBtn);
            
            {
                // Set icons
                try {
                    ImageView editIcon = new ImageView(new Image(getClass().getResourceAsStream("/icons/edit-thesis.png")));
                    editIcon.setFitHeight(14);
                    editIcon.setFitWidth(14);
                    editIcon.setPreserveRatio(true);
                    editBtn.setGraphic(editIcon);
                    
                    ImageView emailIcon = new ImageView(new Image(getClass().getResourceAsStream("/icons/send-email.png")));
                    emailIcon.setFitHeight(14);
                    emailIcon.setFitWidth(14);
                    emailIcon.setPreserveRatio(true);
                    emailBtn.setGraphic(emailIcon);
                    
                    ImageView deleteIcon = new ImageView(new Image(getClass().getResourceAsStream("/icons/delete.png")));
                    deleteIcon.setFitHeight(14);
                    deleteIcon.setFitWidth(14);
                    deleteIcon.setPreserveRatio(true);
                    deleteBtn.setGraphic(deleteIcon);
                } catch (Exception e) {
                    editBtn.setText("Edit");
                    emailBtn.setText("Mail");
                    deleteBtn.setText("Del");
                }
                
                editBtn.setStyle("-fx-background-color: #007bff; -fx-text-fill: white; -fx-font-size: 10px; -fx-padding: 2 6 2 6;");
                emailBtn.setStyle("-fx-background-color: #28a745; -fx-text-fill: white; -fx-font-size: 10px; -fx-padding: 2 6 2 6;");
                deleteBtn.setStyle("-fx-background-color: #dc3545; -fx-text-fill: white; -fx-font-size: 10px; -fx-padding: 2 6 2 6;");
                
                // Add tooltips
                editBtn.setTooltip(new Tooltip(i18n.getString("thesisgrid.action.edit")));
                emailBtn.setTooltip(new Tooltip(i18n.getString("thesisgrid.action.email")));
                deleteBtn.setTooltip(new Tooltip(i18n.getString("thesisgrid.action.delete")));
                
                editBtn.setOnAction(e -> {
                    Thesis thesis = getTableView().getItems().get(getIndex());
                    editThesis(thesis);
                });
                
                emailBtn.setOnAction(e -> {
                    Thesis thesis = getTableView().getItems().get(getIndex());
                    showEmailOptionsDialog(thesis);
                });
                
                deleteBtn.setOnAction(e -> {
                    Thesis thesis = getTableView().getItems().get(getIndex());
                    deleteThesis(thesis);
                });
            }
            
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : buttons);
            }
        });
    }
    
    private void setupSearch() {
        searchField.textProperty().addListener((observable, oldValue, newValue) -> {
            // Require minimum 3 characters for search
            if (newValue != null && !newValue.trim().isEmpty() && newValue.trim().length() >= 3) {
                currentSearchKeyword = newValue.trim();
            } else {
                currentSearchKeyword = null;
            }
            currentPage = 0; // Reset to first page
            loadData();
            updateDisplay();
        });
    }
    
    private void setupPagination() {
        recordsPerPageCombo.getItems().addAll("10", "25", "50", "100");
        recordsPerPageCombo.setValue("25");
        recordsPerPageCombo.setOnAction(e -> {
            recordsPerPage = Integer.parseInt(recordsPerPageCombo.getValue());
            currentPage = 0;
            loadData(); // Reload from database with new page size
            updateDisplay();
        });
    }
    
    private void setupColumnVisibility() {
        for (TableColumn<Thesis, ?> column : tableView.getColumns()) {
            columnVisibility.put(column.getText(), new SimpleBooleanProperty(true));
            column.visibleProperty().bind(columnVisibility.get(column.getText()));
        }
    }
    
    /**
     * Handle sort changes from TableView column clicks
     * Converts JavaFX sort to database sort parameters
     */
    private void handleSortChange() {
        if (tableView.getSortOrder().isEmpty()) {
            // No sorting
            currentSortField = null;
            currentSortAscending = true;
        } else {
            TableColumn<Thesis, ?> sortColumn = tableView.getSortOrder().get(0);
            currentSortAscending = sortColumn.getSortType() == TableColumn.SortType.ASCENDING;
            
            // Map column to field name
            currentSortField = mapColumnToField(sortColumn);
        }
        
        // Reload data with new sort
        currentPage = 0; // Reset to first page when sorting changes
        loadData();
        updateDisplay();
    }
    
    /**
     * Map TableColumn to database field name
     */
    private String mapColumnToField(TableColumn<Thesis, ?> column) {
        if (column == colStudentId) return "studentId";
        if (column == colStudentName) return "name";
        if (column == colStudentSurname) return "surname";
        if (column == colStudentEmail) return "uniEmail";
        if (column == colPrivateEmail) return "privateEmail";
        if (column == colPhone) return "phone";
        if (column == colPostalAddress) return "postalAddress";
        if (column == colDob) return "dob";
        if (column == colBirthPlace) return "birthPlace";
        if (column == colDegree) return "degree";
        if (column == colFieldOfStudy) return "fieldOfStudy";
        if (column == colExamRegulations) return "examinationRegulations";
        if (column == colTitle) return "title";
        if (column == colExaminer) return "examiner";
        if (column == colReviewer) return "reviewer";
        if (column == colStartDate) return "startDate";
        if (column == colEndDate) return "endDate";
        if (column == colSubmittedDate) return "submittedDate";
        if (column == colPreferredLang) return "preferredLang";
        if (column == colAlumniPart) return "alumniPart";
        if (column == colRequirementMet) return "requirementMet";
        if (column == colComment) return "comment";
        if (column == colResearchGroup) return "researchGroup";
        if (column == colExtension1) return "extension1";
        if (column == colExtension2) return "extension2";
        if (column == colFirstReviewDeadline) return "firstReviewDeadline";
        if (column == colFirstReviewReceivedDate) return "firstReviewReceivedDate";
        if (column == colDefenseDate) return "defenseDate";
        if (column == colDegreeCompletionDate) return "degreeCompletionDate";
        if (column == colCertificateIssued) return "certificateIssued";
        if (column == colCertificateIssueDate) return "certificateIssueDate";
        if (column == colFormVersion) return "formVersion";
        if (column == colIsExternalThesis) return "isExternalThesis";
        return null; // Default (no sort)
    }
    
    private ScrollBar getTableViewScrollBar(TableView<?> tableView, String orientation) {
        Set<Node> scrollBars = tableView.lookupAll(".scroll-bar");
        for (Node node : scrollBars) {
            if (node instanceof ScrollBar scrollBar) {
                if (orientation.equals("vertical") && scrollBar.getOrientation() == javafx.geometry.Orientation.VERTICAL) {
                    return scrollBar;
                } else if (orientation.equals("horizontal") && scrollBar.getOrientation() == javafx.geometry.Orientation.HORIZONTAL) {
                    return scrollBar;
                }
            }
        }
        return null;
    }
    
    private void loadData() {
        // Query database for current page with filters
        List<Thesis> pageRecords = thesisService.getPage(
            currentPage, 
            recordsPerPage, 
            currentSearchKeyword,
            currentFilters,
            currentSortField,
            currentSortAscending
        );
        
        // Get total count for pagination with filters
        totalRecords = thesisService.count(currentSearchKeyword, currentFilters);
        
        // Update UI
        currentPageData.clear();
        currentPageData.addAll(pageRecords);
    }
    
    /**
     * Refresh thesis grid data - used when student data is updated
     */
    public void refreshData() {
        rowCheckBoxes.clear();
        loadData();
        updateDisplay();
    }
    
    /**
     * Refresh data from the database without clearing selections
     * Used by external controllers like StudentGridController
     */
    public void refreshDataWithoutClearingSelection() {
        loadData();
        updateDisplay();
    }
    
    /**
     * Refresh table view without reloading data from database
     * Used when student objects are updated externally
     */
    public void refreshTableView() {
        tableView.refresh();
    }

    

    
    private void updateDisplay() {
        updatePagination();
        updateBulkActionsState();
        updateLabels();
        updateActiveFiltersDisplay();
    }
    
    private void updatePagination() {
        totalPages = (int) Math.ceil((double) totalRecords / recordsPerPage);
        totalPages = Math.max(1, totalPages);
        
        // Adjust current page if necessary
        currentPage = Math.min(currentPage, totalPages - 1);
        currentPage = Math.max(0, currentPage);
        
        // Update pagination buttons
        updatePaginationButtons();
    }
    
    private void updatePaginationButtons() {
        firstPageBtn.setDisable(currentPage == 0);
        prevPageBtn.setDisable(currentPage == 0);
        nextPageBtn.setDisable(currentPage >= totalPages - 1);
        lastPageBtn.setDisable(currentPage >= totalPages - 1);
        
        pageInfoLabel.setText(i18n.getString("thesisgrid.page.info", (currentPage + 1), totalPages));
        
        // Update page numbers
        updatePageNumbers();
    }
    
    private void updatePageNumbers() {
        pageNumbersContainer.getChildren().clear();
        
        int maxVisiblePages = 5;
        int startPage = Math.max(0, currentPage - maxVisiblePages / 2);
        int endPage = Math.min(totalPages - 1, startPage + maxVisiblePages - 1);
        
        // Adjust start if we're near the end
        if (endPage - startPage < maxVisiblePages - 1) {
            startPage = Math.max(0, endPage - maxVisiblePages + 1);
        }
        
        for (int i = startPage; i <= endPage; i++) {
            Button pageBtn = new Button(String.valueOf(i + 1));
            pageBtn.getStyleClass().add(i == currentPage ? "pagination-btn-active" : "pagination-btn");
            final int pageIndex = i;
            pageBtn.setOnAction(e -> goToPage(pageIndex));
            pageNumbersContainer.getChildren().add(pageBtn);
        }
    }
    
    private void updateBulkActionsState() {
        boolean hasSelection = rowCheckBoxes.values().stream().anyMatch(CheckBox::isSelected);
        bulkActionsMenu.setDisable(!hasSelection);
    }
    
    private void updateLabels() {
        totalRecordsLabel.setText(i18n.getString("thesisgrid.records.count", totalRecords, totalRecords != 1 ? "s" : ""));
        
        long selectedCount = rowCheckBoxes.values().stream().mapToLong(cb -> cb.isSelected() ? 1 : 0).sum();
        selectedItemsLabel.setText(i18n.getString("thesisgrid.selected.count", selectedCount));
    }
    
    // Event Handlers
    @FXML private void performSearch() { /* Search is real-time via listener */ }
    @FXML private void clearSearch() { searchField.clear(); }
    
    /**
     * Extract current filter values for pre-filling the filter dialog
     */
    private Map<String, Object> extractCurrentFilterValues() {
        return new HashMap<>(filterValues);
    }
    
    @FXML private void clearAllFilters() {
        // Clear all filter state
        currentFilters = null;
        filterValues.clear();
        currentSearchKeyword = null;
        currentPage = 0;
        
        // Clear UI field (this will trigger the search listener, but currentSearchKeyword is already null)
        searchField.clear();
        
        // Reload data and update display
        loadData();
        updateDisplay();
    }
    
    /**
     * Apply email status filter programmatically (called from Dashboard)
     * @param emailType One of: "registration", "submission", "deadline"
     */
    public void applyEmailStatusFilter(String emailType) {
        // Clear existing filters first
        currentFilters = new FilterCriteria();
        filterValues.clear();
        currentSearchKeyword = null;
        searchField.clear();
        currentPage = 0;
        
        // Apply the appropriate email filter (filter for NOT sent = pending)
        switch (emailType.toLowerCase()) {
            case "registration":
                currentFilters.setRegistrationEmailSent(false);
                filterValues.put("registrationEmailSent", false);
                break;
            case "submission":
                currentFilters.setSubmissionEmailSent(false);
                filterValues.put("submissionEmailSent", false);
                break;
            case "deadline":
                currentFilters.setDeadlineEmailSent(false);
                filterValues.put("deadlineEmailSent", false);
                break;
            case "any_pending":
                // Show theses with ANY pending email (registration OR submission OR deadline not sent)
                currentFilters.setAnyPendingEmail(true);
                filterValues.put("anyPendingEmail", true);
                break;
            default:
                System.err.println("Unknown email type: " + emailType);
                return;
        }
        
        // Reload data and update display
        loadData();
        updateDisplay();
    }
    
    /**
     * Apply thesis status filter programmatically (called from Dashboard)
     * @param status One of: "completed", "in_progress", "in_review"
     */
    public void applyThesisStatusFilter(String status) {
        // Clear existing filters first
        currentFilters = new FilterCriteria();
        filterValues.clear();
        currentSearchKeyword = null;
        searchField.clear();
        currentPage = 0;
        
        // Apply the appropriate status filter
        // Status logic:
        // - completed: submittedDate IS NOT NULL
        // - in_progress: submittedDate IS NULL AND endDate IS NULL
        // - in_review: endDate IS NOT NULL AND submittedDate IS NULL
        switch (status.toLowerCase()) {
            case "completed":
                currentFilters.setThesisStatus("completed");
                filterValues.put("thesisStatus", "completed");
                break;
            case "in_progress":
                currentFilters.setThesisStatus("in_progress");
                filterValues.put("thesisStatus", "in_progress");
                break;
            case "in_review":
                currentFilters.setThesisStatus("in_review");
                filterValues.put("thesisStatus", "in_review");
                break;
            default:
                System.err.println("Unknown status type: " + status);
                return;
        }
        
        // Reload data and update display
        loadData();
        updateDisplay();
    }
    
    /**
     * Apply deadline filter programmatically (called from Dashboard)
     * @param deadlineType One of: "upcoming", "overdue"
     */
    public void applyDeadlineFilter(String deadlineType) {
        // Clear existing filters first
        currentFilters = new FilterCriteria();
        filterValues.clear();
        currentSearchKeyword = null;
        searchField.clear();
        currentPage = 0;
        
        // Apply the appropriate deadline filter
        switch (deadlineType.toLowerCase()) {
            case "upcoming":
                currentFilters.setDeadlineStatus("upcoming");
                filterValues.put("deadlineStatus", "upcoming");
                break;
            case "overdue":
                currentFilters.setDeadlineStatus("overdue");
                filterValues.put("deadlineStatus", "overdue");
                break;
            default:
                System.err.println("Unknown deadline type: " + deadlineType);
                return;
        }
        
        // Reload data and update display
        loadData();
        updateDisplay();
    }
    
    private void updateActiveFiltersDisplay() {
        // Show if search is active OR filters are active
        boolean hasSearch = currentSearchKeyword != null && !currentSearchKeyword.isEmpty();
        boolean hasFilters = currentFilters != null && currentFilters.hasFilters();
        
        if (hasSearch || hasFilters) {
            activeFiltersContainer.setVisible(true);
            activeFiltersContainer.setManaged(true);
            
            activeFiltersBox.getChildren().clear();
            
            // Add search tag with modern styling
            if (hasSearch) {
                Label searchTag = new Label(i18n.getString("thesisgrid.filter.tag.search") + truncateText(currentSearchKeyword, 30));
                searchTag.setStyle("-fx-background-color: #3498db; -fx-text-fill: white; -fx-padding: 6 12; -fx-background-radius: 15; -fx-font-size: 12px; -fx-font-weight: 500;");
                searchTag.setTooltip(new javafx.scene.control.Tooltip(i18n.getString("thesisgrid.filter.tag.search") + currentSearchKeyword));
                
                Button removeBtn = new Button("x");
                removeBtn.setStyle("-fx-background-color: transparent; -fx-text-fill: white; -fx-cursor: hand; -fx-padding: 0 6; -fx-font-size: 14px; -fx-font-weight: bold;");
                removeBtn.setOnMouseEntered(e -> removeBtn.setStyle("-fx-background-color: rgba(255,255,255,0.2); -fx-text-fill: white; -fx-cursor: hand; -fx-padding: 0 6; -fx-font-size: 14px; -fx-font-weight: bold; -fx-background-radius: 10;"));
                removeBtn.setOnMouseExited(e -> removeBtn.setStyle("-fx-background-color: transparent; -fx-text-fill: white; -fx-cursor: hand; -fx-padding: 0 6; -fx-font-size: 14px; -fx-font-weight: bold;"));
                removeBtn.setOnAction(e -> {
                    searchField.clear();
                });
                
                HBox filterItem = new HBox(8, searchTag, removeBtn);
                filterItem.setStyle("-fx-background-color: #3498db; -fx-background-radius: 15; -fx-padding: 2 4 2 2; -fx-alignment: center-left;");
                activeFiltersBox.getChildren().add(filterItem);
            }
            
            // Add individual filter tags
            if (hasFilters) {
                addFilterTags();
            }
        } else {
            activeFiltersContainer.setVisible(false);
            activeFiltersContainer.setManaged(false);
            activeFiltersBox.getChildren().clear();
        }
    }
    
    /**
     * Add individual filter tags to active filters display
     */
    private void addFilterTags() {
        if (currentFilters == null) return;
        
        // Modern color palette
        String studentColor = "#9b59b6"; // Purple for student filters
        String thesisColor = "#16a085";  // Teal for thesis filters
        String dateColor = "#e67e22";    // Orange for date filters
        String statusColor = "#34495e";  // Dark gray for status filters
        
        // Student filters
        if (currentFilters.getStudentIdFrom() != null && !currentFilters.getStudentIdFrom().trim().isEmpty()) {
            addFilterTag(i18n.getString("thesisgrid.filter.tag.idfrom") + currentFilters.getStudentIdFrom(), studentColor, "studentIdFrom");
        }
        if (currentFilters.getStudentIdTo() != null && !currentFilters.getStudentIdTo().trim().isEmpty()) {
            addFilterTag(i18n.getString("thesisgrid.filter.tag.idto") + currentFilters.getStudentIdTo(), studentColor, "studentIdTo");
        }
        if (currentFilters.getStudentName() != null && !currentFilters.getStudentName().trim().isEmpty()) {
            addFilterTag(i18n.getString("thesisgrid.filter.tag.name") + truncateText(currentFilters.getStudentName(), 20), studentColor, "studentName");
        }
        if (currentFilters.getStudentEmail() != null && !currentFilters.getStudentEmail().trim().isEmpty()) {
            addFilterTag(i18n.getString("thesisgrid.filter.tag.email") + truncateText(currentFilters.getStudentEmail(), 20), studentColor, "studentEmail");
        }
        if (currentFilters.getDegree() != null && !currentFilters.getDegree().trim().isEmpty()) {
            addFilterTag(i18n.getString("thesisgrid.filter.tag.degree") + truncateText(currentFilters.getDegree(), 20), studentColor, "degree");
        }
        if (currentFilters.getFieldOfStudy() != null && !currentFilters.getFieldOfStudy().trim().isEmpty()) {
            addFilterTag(i18n.getString("thesisgrid.filter.tag.field") + truncateText(currentFilters.getFieldOfStudy(), 20), studentColor, "fieldOfStudy");
        }
        if (currentFilters.getExamRegulations() != null && !currentFilters.getExamRegulations().trim().isEmpty()) {
            addFilterTag(i18n.getString("thesisgrid.filter.tag.examreg") + truncateText(currentFilters.getExamRegulations(), 20), studentColor, "examRegulations");
        }
        
        // Thesis filters
        if (currentFilters.getTitle() != null && !currentFilters.getTitle().trim().isEmpty()) {
            addFilterTag(i18n.getString("thesisgrid.filter.tag.title") + truncateText(currentFilters.getTitle(), 25), thesisColor, "title");
        }
        if (currentFilters.getExaminer() != null && !currentFilters.getExaminer().trim().isEmpty()) {
            addFilterTag(i18n.getString("thesisgrid.filter.tag.examiner") + truncateText(currentFilters.getExaminer(), 20), thesisColor, "examiner");
        }
        if (currentFilters.getReviewer() != null && !currentFilters.getReviewer().trim().isEmpty()) {
            addFilterTag(i18n.getString("thesisgrid.filter.tag.reviewer") + truncateText(currentFilters.getReviewer(), 20), thesisColor, "reviewer");
        }
        if (currentFilters.getPreferredLang() != null && !currentFilters.getPreferredLang().trim().isEmpty()) {
            addFilterTag(i18n.getString("thesisgrid.filter.tag.language") + currentFilters.getPreferredLang(), thesisColor, "preferredLang");
        }
        if (currentFilters.getComment() != null && !currentFilters.getComment().trim().isEmpty()) {
            addFilterTag(i18n.getString("thesisgrid.filter.tag.comment") + truncateText(currentFilters.getComment(), 20), thesisColor, "comment");
        }
        
        // Date filters
        if (currentFilters.getStartDateFrom() != null) {
            addFilterTag(i18n.getString("thesisgrid.filter.tag.startfrom") + currentFilters.getStartDateFrom(), dateColor, "startDateFrom");
        }
        if (currentFilters.getStartDateTo() != null) {
            addFilterTag(i18n.getString("thesisgrid.filter.tag.startto") + currentFilters.getStartDateTo(), dateColor, "startDateTo");
        }
        if (currentFilters.getEndDateFrom() != null) {
            addFilterTag(i18n.getString("thesisgrid.filter.tag.endfrom") + currentFilters.getEndDateFrom(), dateColor, "endDateFrom");
        }
        if (currentFilters.getEndDateTo() != null) {
            addFilterTag(i18n.getString("thesisgrid.filter.tag.endto") + currentFilters.getEndDateTo(), dateColor, "endDateTo");
        }
        if (currentFilters.getSubmittedDateFrom() != null) {
            addFilterTag(i18n.getString("thesisgrid.filter.tag.submittedfrom") + currentFilters.getSubmittedDateFrom(), dateColor, "submittedDateFrom");
        }
        if (currentFilters.getSubmittedDateTo() != null) {
            addFilterTag(i18n.getString("thesisgrid.filter.tag.submittedto") + currentFilters.getSubmittedDateTo(), dateColor, "submittedDateTo");
        }
        
        // Status filters
        if (currentFilters.getAlumniParticipation() != null) {
            addFilterTag(i18n.getString("thesisgrid.filter.tag.alumni") + (currentFilters.getAlumniParticipation() ? i18n.getString("common.yes") : i18n.getString("common.no")), statusColor, "alumniParticipation");
        }
        if (currentFilters.getRequirementMet() != null) {
            addFilterTag(i18n.getString("thesisgrid.filter.tag.requirement") + (currentFilters.getRequirementMet() ? i18n.getString("thesisgrid.status.met") : i18n.getString("thesisgrid.status.notmet")), statusColor, "requirementMet");
        }
        
        // Thesis status filters (from Dashboard) - show actual filter conditions
        if (currentFilters.getThesisStatus() != null && !currentFilters.getThesisStatus().trim().isEmpty()) {
            switch (currentFilters.getThesisStatus().toLowerCase()) {
                case "completed":
                    // completed: submittedDate IS NOT NULL
                    addFilterTag(i18n.getString("thesisgrid.filter.tag.submitted.hasvalue"), "#27ae60", "thesisStatus");
                    break;
                case "in_progress":
                    // in_progress: submittedDate IS NULL AND endDate IS NULL
                    addFilterTag(i18n.getString("thesisgrid.filter.tag.submitted.empty"), "#3498db", "thesisStatus");
                    addFilterTag(i18n.getString("thesisgrid.filter.tag.end.empty"), "#3498db", "thesisStatus");
                    break;
                case "in_review":
                    // in_review: endDate IS NOT NULL AND submittedDate IS NULL
                    addFilterTag(i18n.getString("thesisgrid.filter.tag.end.hasvalue"), "#9b59b6", "thesisStatus");
                    addFilterTag(i18n.getString("thesisgrid.filter.tag.submitted.empty"), "#9b59b6", "thesisStatus");
                    break;
            }
        }
        
        // Deadline status filters (from Dashboard) - show actual filter conditions
        if (currentFilters.getDeadlineStatus() != null && !currentFilters.getDeadlineStatus().trim().isEmpty()) {
            switch (currentFilters.getDeadlineStatus().toLowerCase()) {
                case "upcoming":
                    // upcoming: endDate IS NOT NULL AND submittedDate IS NULL AND endDate >= today AND endDate <= today+reminderDays
                    int reminderDays = 7;
                    try {
                        reminderDays = Integer.parseInt(configService.getValue("general", "deadline_reminder_days", "7"));
                    } catch (Exception e) { /* use default */ }
                    addFilterTag(i18n.getString("thesisgrid.filter.tag.end.todayplus", reminderDays), "#e67e22", "deadlineStatus");
                    addFilterTag(i18n.getString("thesisgrid.filter.tag.submitted.empty"), "#e67e22", "deadlineStatus");
                    break;
                case "overdue":
                    // overdue: endDate IS NOT NULL AND submittedDate IS NULL AND endDate < today
                    addFilterTag(i18n.getString("thesisgrid.filter.tag.end.beforetoday"), "#e74c3c", "deadlineStatus");
                    addFilterTag(i18n.getString("thesisgrid.filter.tag.submitted.empty"), "#e74c3c", "deadlineStatus");
                    break;
            }
        }
        
        // Email status filters
        if (currentFilters.getRegistrationEmailSent() != null) {
            addFilterTag(i18n.getString("thesisgrid.filter.tag.registration") + (currentFilters.getRegistrationEmailSent() ? i18n.getString("thesisgrid.status.sent") : i18n.getString("thesisgrid.status.notsent")), "#3498db", "registrationEmailSent");
        }
        if (currentFilters.getSubmissionEmailSent() != null) {
            addFilterTag(i18n.getString("thesisgrid.filter.tag.submission") + (currentFilters.getSubmissionEmailSent() ? i18n.getString("thesisgrid.status.sent") : i18n.getString("thesisgrid.status.notsent")), "#3498db", "submissionEmailSent");
        }
        if (currentFilters.getDeadlineEmailSent() != null) {
            addFilterTag(i18n.getString("thesisgrid.filter.tag.deadline") + (currentFilters.getDeadlineEmailSent() ? i18n.getString("thesisgrid.status.sent") : i18n.getString("thesisgrid.status.notsent")), "#3498db", "deadlineEmailSent");
        }
        
        // Any Pending Email filter (from Dashboard "View Any Pending")
        if (currentFilters.getAnyPendingEmail() != null && currentFilters.getAnyPendingEmail()) {
            addFilterTag(i18n.getString("thesisgrid.filter.tag.anypending"), "#e74c3c", "anyPendingEmail");
        }
    }
    
    /**
     * Add a single filter tag to the display
     */
    private void addFilterTag(String text, String color, String filterField) {
        Label tag = new Label(text);
        tag.setStyle("-fx-background-color: " + color + "; -fx-text-fill: white; -fx-padding: 6 12; -fx-background-radius: 15; -fx-font-size: 12px; -fx-font-weight: 500;");
        tag.setTooltip(new javafx.scene.control.Tooltip(text)); // Full text on hover
        
        Button removeBtn = new Button("x");
        removeBtn.setStyle("-fx-background-color: transparent; -fx-text-fill: white; -fx-cursor: hand; -fx-padding: 0 6; -fx-font-size: 14px; -fx-font-weight: bold;");
        removeBtn.setOnMouseEntered(e -> removeBtn.setStyle("-fx-background-color: rgba(255,255,255,0.2); -fx-text-fill: white; -fx-cursor: hand; -fx-padding: 0 6; -fx-font-size: 14px; -fx-font-weight: bold; -fx-background-radius: 10;"));
        removeBtn.setOnMouseExited(e -> removeBtn.setStyle("-fx-background-color: transparent; -fx-text-fill: white; -fx-cursor: hand; -fx-padding: 0 6; -fx-font-size: 14px; -fx-font-weight: bold;"));
        removeBtn.setOnAction(e -> {
            // Remove this specific filter
            removeFilter(filterField);
        });
        
        HBox filterItem = new HBox(8, tag, removeBtn);
        filterItem.setStyle("-fx-background-color: " + color + "; -fx-background-radius: 15; -fx-padding: 2 4 2 2; -fx-alignment: center-left;");
        activeFiltersBox.getChildren().add(filterItem);
    }
    
    /**
     * Remove a specific filter field
     */
    private void removeFilter(String filterField) {
        if (currentFilters == null) return;
        
        // Clear the specific filter field
        switch (filterField) {
            case "studentIdFrom": currentFilters.setStudentIdFrom(null); filterValues.remove("studentIdFrom"); break;
            case "studentIdTo": currentFilters.setStudentIdTo(null); filterValues.remove("studentIdTo"); break;
            case "studentName": currentFilters.setStudentName(null); filterValues.remove("studentName"); break;
            case "studentEmail": currentFilters.setStudentEmail(null); filterValues.remove("studentEmail"); break;
            case "degree": currentFilters.setDegree(null); filterValues.remove("degree"); break;
            case "fieldOfStudy": currentFilters.setFieldOfStudy(null); filterValues.remove("field"); break;
            case "examRegulations": currentFilters.setExamRegulations(null); filterValues.remove("examRegulations"); break;
            case "title": currentFilters.setTitle(null); filterValues.remove("title"); break;
            case "examiner": currentFilters.setExaminer(null); filterValues.remove("examiner"); break;
            case "reviewer": currentFilters.setReviewer(null); filterValues.remove("reviewer"); break;
            case "startDateFrom": currentFilters.setStartDateFrom(null); filterValues.remove("startDateFrom"); break;
            case "startDateTo": currentFilters.setStartDateTo(null); filterValues.remove("startDateTo"); break;
            case "endDateFrom": currentFilters.setEndDateFrom(null); filterValues.remove("endDateFrom"); break;
            case "endDateTo": currentFilters.setEndDateTo(null); filterValues.remove("endDateTo"); break;
            case "submittedDateFrom": currentFilters.setSubmittedDateFrom(null); filterValues.remove("submittedDateFrom"); break;
            case "submittedDateTo": currentFilters.setSubmittedDateTo(null); filterValues.remove("submittedDateTo"); break;
            case "preferredLang": currentFilters.setPreferredLang(null); filterValues.remove("language"); break;
            case "comment": currentFilters.setComment(null); filterValues.remove("comment"); break;
            case "alumniParticipation": currentFilters.setAlumniParticipation(null); filterValues.remove("alumni"); break;
            case "requirementMet": currentFilters.setRequirementMet(null); filterValues.remove("requirement"); break;
            // Dashboard status filters
            case "thesisStatus": currentFilters.setThesisStatus(null); filterValues.remove("thesisStatus"); break;
            case "deadlineStatus": currentFilters.setDeadlineStatus(null); filterValues.remove("deadlineStatus"); break;
            // Email status filters
            case "registrationEmailSent": currentFilters.setRegistrationEmailSent(null); filterValues.remove("registrationEmailSent"); break;
            case "submissionEmailSent": currentFilters.setSubmissionEmailSent(null); filterValues.remove("submissionEmailSent"); break;
            case "deadlineEmailSent": currentFilters.setDeadlineEmailSent(null); filterValues.remove("deadlineEmailSent"); break;
            case "anyPendingEmail": currentFilters.setAnyPendingEmail(null); filterValues.remove("anyPendingEmail"); break;
        }
        
        // Check if any filters remain, if not, clear currentFilters
        if (!currentFilters.hasFilters()) {
            currentFilters = null;
        }
        
        // Reload data and update display
        currentPage = 0;
        loadData();
        updateDisplay();
        tableView.refresh();
    }
    
    /**
     * Truncate text to max length with ellipsis
     */
    private String truncateText(String text, int maxLength) {
        if (text == null) return "";
        if (text.length() <= maxLength) return text;
        return text.substring(0, maxLength) + "...";
    }
    
    /**
     * Count how many filters are currently active
     */
    private int countActiveFilters() {
        if (currentFilters == null) return 0;
        
        int count = 0;
        if (currentFilters.getStudentIdFrom() != null && !currentFilters.getStudentIdFrom().trim().isEmpty()) count++;
        if (currentFilters.getStudentIdTo() != null && !currentFilters.getStudentIdTo().trim().isEmpty()) count++;
        if (currentFilters.getStudentName() != null && !currentFilters.getStudentName().trim().isEmpty()) count++;
        if (currentFilters.getStudentEmail() != null && !currentFilters.getStudentEmail().trim().isEmpty()) count++;
        if (currentFilters.getDegree() != null && !currentFilters.getDegree().trim().isEmpty()) count++;
        if (currentFilters.getFieldOfStudy() != null && !currentFilters.getFieldOfStudy().trim().isEmpty()) count++;
        if (currentFilters.getExamRegulations() != null && !currentFilters.getExamRegulations().trim().isEmpty()) count++;
        if (currentFilters.getTitle() != null && !currentFilters.getTitle().trim().isEmpty()) count++;
        if (currentFilters.getExaminer() != null && !currentFilters.getExaminer().trim().isEmpty()) count++;
        if (currentFilters.getReviewer() != null && !currentFilters.getReviewer().trim().isEmpty()) count++;
        if (currentFilters.getStartDateFrom() != null) count++;
        if (currentFilters.getStartDateTo() != null) count++;
        if (currentFilters.getEndDateFrom() != null) count++;
        if (currentFilters.getEndDateTo() != null) count++;
        if (currentFilters.getSubmittedDateFrom() != null) count++;
        if (currentFilters.getSubmittedDateTo() != null) count++;
        if (currentFilters.getPreferredLang() != null && !currentFilters.getPreferredLang().trim().isEmpty()) count++;
        if (currentFilters.getComment() != null && !currentFilters.getComment().trim().isEmpty()) count++;
        if (currentFilters.getAlumniParticipation() != null) count++;
        if (currentFilters.getRequirementMet() != null) count++;
        
        return count;
    }
    
    @FXML private void showFilters() {
        // Create dialog
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle(i18n.getString("thesisgrid.filters.dialog.title"));
        dialog.setHeaderText(null); // Remove header for cleaner look
        String anyOption = "ANY";
        String yesOption = "YES";
        String noOption = "NO";
        String fromOption = i18n.getString("thesisgrid.filter.from");
        String toOption = i18n.getString("thesisgrid.filter.to");
        
        // Store current filter values for pre-filling
        Map<String, Object> currentFilterValues = extractCurrentFilterValues();
        
        // Create TabPane for organized filter sections
        TabPane tabPane = new TabPane();
        tabPane.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabPane.setStyle("-fx-pref-width: 750px; -fx-pref-height: 550px;");
        
        // ========== TAB 1: STUDENT FILTERS ==========
        Tab studentTab = new Tab(i18n.getString("thesisgrid.filters.tab.student"));
        VBox studentContent = new VBox(15);
        studentContent.setPadding(new Insets(20));
        studentContent.setStyle("-fx-background-color: #fafafa;");
        
        // Student ID Range
        VBox studentIdBox = new VBox(8);
        Label studentIdLabel = new Label(i18n.getString("thesisgrid.filters.student.idrange"));
        studentIdLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #2c3e50;");
        HBox studentIdRangeBox = new HBox(10);
        TextField studentIdFromText = new TextField();
        studentIdFromText.setPromptText(i18n.getString("thesisgrid.filters.student.idfrom"));
        studentIdFromText.setPrefWidth(150);
        studentIdFromText.setStyle("-fx-background-radius: 5; -fx-border-radius: 5; -fx-border-color: #bdc3c7;");
        if (currentFilterValues.containsKey("studentIdFrom")) {
            studentIdFromText.setText((String) currentFilterValues.get("studentIdFrom"));
        }
        TextField studentIdToText = new TextField();
        studentIdToText.setPromptText(i18n.getString("thesisgrid.filters.student.idto"));
        studentIdToText.setPrefWidth(150);
        studentIdToText.setStyle("-fx-background-radius: 5; -fx-border-radius: 5; -fx-border-color: #bdc3c7;");
        if (currentFilterValues.containsKey("studentIdTo")) {
            studentIdToText.setText((String) currentFilterValues.get("studentIdTo"));
        }
        studentIdRangeBox.getChildren().addAll(studentIdFromText, new Label("—"), studentIdToText);
        studentIdBox.getChildren().addAll(studentIdLabel, studentIdRangeBox);
        
        // Student Name
        VBox studentNameBox = new VBox(8);
        Label studentNameLabel = new Label(i18n.getString("thesisgrid.filters.student.name"));
        studentNameLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #2c3e50;");
        TextField studentNameText = new TextField();
        studentNameText.setPromptText(i18n.getString("thesisgrid.filters.student.name.prompt"));
        studentNameText.setStyle("-fx-background-radius: 5; -fx-border-radius: 5; -fx-border-color: #bdc3c7;");
        if (currentFilterValues.containsKey("studentName")) {
            studentNameText.setText((String) currentFilterValues.get("studentName"));
        }
        studentNameBox.getChildren().addAll(studentNameLabel, studentNameText);
        
        // Student Email
        VBox studentEmailBox = new VBox(8);
        Label studentEmailLabel = new Label(i18n.getString("thesisgrid.filters.student.email"));
        studentEmailLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #2c3e50;");
        TextField studentEmailText = new TextField();
        studentEmailText.setPromptText(i18n.getString("thesisgrid.filters.student.email.prompt"));
        studentEmailText.setStyle("-fx-background-radius: 5; -fx-border-radius: 5; -fx-border-color: #bdc3c7;");
        if (currentFilterValues.containsKey("studentEmail")) {
            studentEmailText.setText((String) currentFilterValues.get("studentEmail"));
        }
        studentEmailBox.getChildren().addAll(studentEmailLabel, studentEmailText);
        
        // Degree
        VBox degreeBox = new VBox(8);
        Label degreeLabel = new Label(i18n.getString("thesisgrid.filters.student.degree"));
        degreeLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #2c3e50;");
        ComboBox<String> degreeText = new ComboBox<>();
        degreeText.setPromptText(i18n.getString("thesisgrid.filters.student.degree.prompt"));
        degreeText.setPrefWidth(350);
        degreeText.setStyle("-fx-background-radius: 5;");
        degreeText.getItems().add("");
        degreeText.getItems().addAll(configService.getDropdownValues("degree"));
        if (currentFilterValues.containsKey("degree")) {
            degreeText.setValue((String) currentFilterValues.get("degree"));
        }
        degreeBox.getChildren().addAll(degreeLabel, degreeText);
        
        // Field of Study
        VBox fieldBox = new VBox(8);
        Label fieldLabel = new Label(i18n.getString("thesisgrid.filters.student.field"));
        fieldLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #2c3e50;");
        ComboBox<String> fieldText = new ComboBox<>();
        fieldText.setPromptText(i18n.getString("thesisgrid.filters.student.field.prompt"));
        fieldText.setPrefWidth(350);
        fieldText.setStyle("-fx-background-radius: 5;");
        fieldText.getItems().add("");
        fieldText.getItems().addAll(configService.getDropdownValues("field_of_study"));
        if (currentFilterValues.containsKey("field")) {
            fieldText.setValue((String) currentFilterValues.get("field"));
        }
        fieldBox.getChildren().addAll(fieldLabel, fieldText);
        
        // Exam Regulations
        VBox examRegBox = new VBox(8);
        Label examRegLabel = new Label(i18n.getString("thesisgrid.filters.student.examreg"));
        examRegLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #2c3e50;");
        TextField examRegText = new TextField();
        examRegText.setPromptText(i18n.getString("thesisgrid.filters.student.examreg.prompt"));
        examRegText.setStyle("-fx-background-radius: 5; -fx-border-radius: 5; -fx-border-color: #bdc3c7;");
        if (currentFilterValues.containsKey("examRegulations")) {
            examRegText.setText((String) currentFilterValues.get("examRegulations"));
        }
        examRegBox.getChildren().addAll(examRegLabel, examRegText);
        
        studentContent.getChildren().addAll(
            studentIdBox,
            new Separator(),
            studentNameBox,
            studentEmailBox,
            new Separator(),
            degreeBox,
            fieldBox,
            examRegBox
        );
        
        ScrollPane studentScroll = new ScrollPane(studentContent);
        studentScroll.setFitToWidth(true);
        studentScroll.setStyle("-fx-background: #fafafa; -fx-background-color: transparent;");
        studentTab.setContent(studentScroll);
        
        // ========== TAB 2: THESIS DETAILS ==========
        Tab thesisTab = new Tab(i18n.getString("thesisgrid.filters.tab.thesis"));
        VBox thesisContent = new VBox(15);
        thesisContent.setPadding(new Insets(20));
        thesisContent.setStyle("-fx-background-color: #fafafa;");
        
        // Title
        VBox titleBox = new VBox(8);
        Label titleLabel = new Label(i18n.getString("thesisgrid.filters.thesis.title"));
        titleLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #2c3e50;");
        TextField titleText = new TextField();
        titleText.setPromptText(i18n.getString("thesisgrid.filters.thesis.title.prompt"));
        titleText.setStyle("-fx-background-radius: 5; -fx-border-radius: 5; -fx-border-color: #bdc3c7;");
        if (currentFilterValues.containsKey("title")) {
            titleText.setText((String) currentFilterValues.get("title"));
        }
        titleBox.getChildren().addAll(titleLabel, titleText);
        
        // Examiner
        VBox examinerBox = new VBox(8);
        Label examinerLabel = new Label(i18n.getString("column.examiner"));
        examinerLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #2c3e50;");
        ComboBox<String> examinerText = new ComboBox<>();
        examinerText.setPromptText(i18n.getString("thesisgrid.filters.thesis.examiner.prompt"));
        examinerText.setPrefWidth(350);
        examinerText.setStyle("-fx-background-radius: 5;");
        examinerText.getItems().add("");
        examinerText.getItems().addAll(configService.getDropdownValues("examiner"));
        if (currentFilterValues.containsKey("examiner")) {
            examinerText.setValue((String) currentFilterValues.get("examiner"));
        }
        examinerBox.getChildren().addAll(examinerLabel, examinerText);
        
        // Reviewer
        VBox reviewerBox = new VBox(8);
        Label reviewerLabel = new Label(i18n.getString("column.reviewer"));
        reviewerLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #2c3e50;");
        ComboBox<String> reviewerText = new ComboBox<>();
        reviewerText.setPromptText(i18n.getString("thesisgrid.filters.thesis.reviewer.prompt"));
        reviewerText.setPrefWidth(350);
        reviewerText.setStyle("-fx-background-radius: 5;");
        reviewerText.getItems().add("");
        reviewerText.getItems().addAll(configService.getDropdownValues("reviewer"));
        if (currentFilterValues.containsKey("reviewer")) {
            reviewerText.setValue((String) currentFilterValues.get("reviewer"));
        }
        reviewerBox.getChildren().addAll(reviewerLabel, reviewerText);
        
        // Language
        VBox langBox = new VBox(8);
        Label langLabel = new Label(i18n.getString("thesisgrid.filters.thesis.language"));
        langLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #2c3e50;");
        ComboBox<String> langText = new ComboBox<>();
        langText.setPromptText(i18n.getString("thesisgrid.filters.thesis.language.prompt"));
        langText.setPrefWidth(350);
        langText.setStyle("-fx-background-radius: 5;");
        langText.getItems().add("");
        LinkedHashSet<String> filterLanguages = new LinkedHashSet<>();
        for (String value : configService.getDropdownValues("language")) {
            filterLanguages.add(I18nManager.normalizeLanguageCode(value));
        }
        langText.getItems().addAll(filterLanguages);
        if (currentFilterValues.containsKey("language")) {
            langText.setValue(I18nManager.normalizeLanguageCode((String) currentFilterValues.get("language")));
        }
        langBox.getChildren().addAll(langLabel, langText);
        
        // Research Group
        VBox researchGroupBox = new VBox(8);
        Label researchGroupLabel = new Label(i18n.getString("column.researchgroup"));
        researchGroupLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #2c3e50;");
        TextField researchGroupText = new TextField();
        researchGroupText.setPromptText(i18n.getString("thesisgrid.filters.thesis.researchgroup.prompt"));
        researchGroupText.setStyle("-fx-background-radius: 5; -fx-border-radius: 5; -fx-border-color: #bdc3c7;");
        if (currentFilterValues.containsKey("researchGroup")) {
            researchGroupText.setText((String) currentFilterValues.get("researchGroup"));
        }
        researchGroupBox.getChildren().addAll(researchGroupLabel, researchGroupText);
        
        thesisContent.getChildren().addAll(
            titleBox,
            new Separator(),
            examinerBox,
            reviewerBox,
            new Separator(),
            langBox,
            researchGroupBox
        );
        
        ScrollPane thesisScroll = new ScrollPane(thesisContent);
        thesisScroll.setFitToWidth(true);
        thesisScroll.setStyle("-fx-background: #fafafa; -fx-background-color: transparent;");
        thesisTab.setContent(thesisScroll);
        
        // ========== TAB 3: DATE RANGES ==========
        Tab datesTab = new Tab(i18n.getString("thesisgrid.filters.tab.dates"));
        VBox datesContent = new VBox(15);
        datesContent.setPadding(new Insets(20));
        datesContent.setStyle("-fx-background-color: #fafafa;");
        
        // Start Date
        VBox startDateBox = new VBox(8);
        Label startDateLabel = new Label(i18n.getString("column.startdate"));
        startDateLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #2c3e50;");
        HBox startDateRangeBox = new HBox(10);
        DatePicker startDateFrom = new DatePicker();
        startDateFrom.setPromptText(fromOption);
        startDateFrom.setPrefWidth(170);
        startDateFrom.setStyle("-fx-background-radius: 5;");
        if (currentFilterValues.containsKey("startDateFrom")) {
            startDateFrom.setValue((LocalDate) currentFilterValues.get("startDateFrom"));
        }
        DatePicker startDateTo = new DatePicker();
        startDateTo.setPromptText(toOption);
        startDateTo.setPrefWidth(170);
        startDateTo.setStyle("-fx-background-radius: 5;");
        if (currentFilterValues.containsKey("startDateTo")) {
            startDateTo.setValue((LocalDate) currentFilterValues.get("startDateTo"));
        }
        startDateRangeBox.getChildren().addAll(startDateFrom, new Label("—"), startDateTo);
        startDateBox.getChildren().addAll(startDateLabel, startDateRangeBox);
        
        // End Date
        VBox endDateBox = new VBox(8);
        Label endDateLabel = new Label(i18n.getString("column.enddate"));
        endDateLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #2c3e50;");
        HBox endDateRangeBox = new HBox(10);
        DatePicker endDateFrom = new DatePicker();
        endDateFrom.setPromptText(fromOption);
        endDateFrom.setPrefWidth(170);
        endDateFrom.setStyle("-fx-background-radius: 5;");
        if (currentFilterValues.containsKey("endDateFrom")) {
            endDateFrom.setValue((LocalDate) currentFilterValues.get("endDateFrom"));
        }
        DatePicker endDateTo = new DatePicker();
        endDateTo.setPromptText(toOption);
        endDateTo.setPrefWidth(170);
        endDateTo.setStyle("-fx-background-radius: 5;");
        if (currentFilterValues.containsKey("endDateTo")) {
            endDateTo.setValue((LocalDate) currentFilterValues.get("endDateTo"));
        }
        endDateRangeBox.getChildren().addAll(endDateFrom, new Label("—"), endDateTo);
        endDateBox.getChildren().addAll(endDateLabel, endDateRangeBox);
        
        // Submitted Date
        VBox submittedDateBox = new VBox(8);
        Label submittedDateLabel = new Label(i18n.getString("column.submitted"));
        submittedDateLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #2c3e50;");
        HBox submittedDateRangeBox = new HBox(10);
        DatePicker submittedDateFrom = new DatePicker();
        submittedDateFrom.setPromptText(fromOption);
        submittedDateFrom.setPrefWidth(170);
        submittedDateFrom.setStyle("-fx-background-radius: 5;");
        if (currentFilterValues.containsKey("submittedDateFrom")) {
            submittedDateFrom.setValue((LocalDate) currentFilterValues.get("submittedDateFrom"));
        }
        DatePicker submittedDateTo = new DatePicker();
        submittedDateTo.setPromptText(toOption);
        submittedDateTo.setPrefWidth(170);
        submittedDateTo.setStyle("-fx-background-radius: 5;");
        if (currentFilterValues.containsKey("submittedDateTo")) {
            submittedDateTo.setValue((LocalDate) currentFilterValues.get("submittedDateTo"));
        }
        submittedDateRangeBox.getChildren().addAll(submittedDateFrom, new Label("—"), submittedDateTo);
        submittedDateBox.getChildren().addAll(submittedDateLabel, submittedDateRangeBox);
        
        // Created At
        VBox createdAtBox = new VBox(8);
        Label createdAtLabel = new Label(i18n.getString("column.createdat"));
        createdAtLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #2c3e50;");
        HBox createdAtRangeBox = new HBox(10);
        DatePicker createdAtFrom = new DatePicker();
        createdAtFrom.setPromptText(fromOption);
        createdAtFrom.setPrefWidth(170);
        createdAtFrom.setStyle("-fx-background-radius: 5;");
        if (currentFilterValues.containsKey("createdAtFrom")) {
            createdAtFrom.setValue((LocalDate) currentFilterValues.get("createdAtFrom"));
        }
        DatePicker createdAtTo = new DatePicker();
        createdAtTo.setPromptText(toOption);
        createdAtTo.setPrefWidth(170);
        createdAtTo.setStyle("-fx-background-radius: 5;");
        if (currentFilterValues.containsKey("createdAtTo")) {
            createdAtTo.setValue((LocalDate) currentFilterValues.get("createdAtTo"));
        }
        createdAtRangeBox.getChildren().addAll(createdAtFrom, new Label("—"), createdAtTo);
        createdAtBox.getChildren().addAll(createdAtLabel, createdAtRangeBox);
        
        // Updated At
        VBox updatedAtBox = new VBox(8);
        Label updatedAtLabel = new Label(i18n.getString("column.updatedat"));
        updatedAtLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #2c3e50;");
        HBox updatedAtRangeBox = new HBox(10);
        DatePicker updatedAtFrom = new DatePicker();
        updatedAtFrom.setPromptText(fromOption);
        updatedAtFrom.setPrefWidth(170);
        updatedAtFrom.setStyle("-fx-background-radius: 5;");
        if (currentFilterValues.containsKey("updatedAtFrom")) {
            updatedAtFrom.setValue((LocalDate) currentFilterValues.get("updatedAtFrom"));
        }
        DatePicker updatedAtTo = new DatePicker();
        updatedAtTo.setPromptText(toOption);
        updatedAtTo.setPrefWidth(170);
        updatedAtTo.setStyle("-fx-background-radius: 5;");
        if (currentFilterValues.containsKey("updatedAtTo")) {
            updatedAtTo.setValue((LocalDate) currentFilterValues.get("updatedAtTo"));
        }
        updatedAtRangeBox.getChildren().addAll(updatedAtFrom, new Label("—"), updatedAtTo);
        updatedAtBox.getChildren().addAll(updatedAtLabel, updatedAtRangeBox);
        
        // Extension 1
        VBox extension1Box = new VBox(8);
        Label extension1Label = new Label(i18n.getString("column.extension1"));
        extension1Label.setStyle("-fx-font-weight: bold; -fx-text-fill: #2c3e50;");
        HBox extension1RangeBox = new HBox(10);
        DatePicker extension1From = new DatePicker();
        extension1From.setPromptText(fromOption);
        extension1From.setPrefWidth(170);
        extension1From.setStyle("-fx-background-radius: 5;");
        if (currentFilterValues.containsKey("extension1From")) {
            extension1From.setValue((LocalDate) currentFilterValues.get("extension1From"));
        }
        DatePicker extension1To = new DatePicker();
        extension1To.setPromptText(toOption);
        extension1To.setPrefWidth(170);
        extension1To.setStyle("-fx-background-radius: 5;");
        if (currentFilterValues.containsKey("extension1To")) {
            extension1To.setValue((LocalDate) currentFilterValues.get("extension1To"));
        }
        extension1RangeBox.getChildren().addAll(extension1From, new Label("—"), extension1To);
        extension1Box.getChildren().addAll(extension1Label, extension1RangeBox);
        
        // Extension 2
        VBox extension2Box = new VBox(8);
        Label extension2Label = new Label(i18n.getString("column.extension2"));
        extension2Label.setStyle("-fx-font-weight: bold; -fx-text-fill: #2c3e50;");
        HBox extension2RangeBox = new HBox(10);
        DatePicker extension2From = new DatePicker();
        extension2From.setPromptText(fromOption);
        extension2From.setPrefWidth(170);
        extension2From.setStyle("-fx-background-radius: 5;");
        if (currentFilterValues.containsKey("extension2From")) {
            extension2From.setValue((LocalDate) currentFilterValues.get("extension2From"));
        }
        DatePicker extension2To = new DatePicker();
        extension2To.setPromptText(toOption);
        extension2To.setPrefWidth(170);
        extension2To.setStyle("-fx-background-radius: 5;");
        if (currentFilterValues.containsKey("extension2To")) {
            extension2To.setValue((LocalDate) currentFilterValues.get("extension2To"));
        }
        extension2RangeBox.getChildren().addAll(extension2From, new Label("—"), extension2To);
        extension2Box.getChildren().addAll(extension2Label, extension2RangeBox);
        
        // First Review Deadline
        VBox firstReviewDeadlineBox = new VBox(8);
        Label firstReviewDeadlineLabel = new Label(i18n.getString("column.firstreviewdeadline"));
        firstReviewDeadlineLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #2c3e50;");
        HBox firstReviewDeadlineRangeBox = new HBox(10);
        DatePicker firstReviewDeadlineFrom = new DatePicker();
        firstReviewDeadlineFrom.setPromptText(fromOption);
        firstReviewDeadlineFrom.setPrefWidth(170);
        firstReviewDeadlineFrom.setStyle("-fx-background-radius: 5;");
        if (currentFilterValues.containsKey("firstReviewDeadlineFrom")) {
            firstReviewDeadlineFrom.setValue((LocalDate) currentFilterValues.get("firstReviewDeadlineFrom"));
        }
        DatePicker firstReviewDeadlineTo = new DatePicker();
        firstReviewDeadlineTo.setPromptText(toOption);
        firstReviewDeadlineTo.setPrefWidth(170);
        firstReviewDeadlineTo.setStyle("-fx-background-radius: 5;");
        if (currentFilterValues.containsKey("firstReviewDeadlineTo")) {
            firstReviewDeadlineTo.setValue((LocalDate) currentFilterValues.get("firstReviewDeadlineTo"));
        }
        firstReviewDeadlineRangeBox.getChildren().addAll(firstReviewDeadlineFrom, new Label("—"), firstReviewDeadlineTo);
        firstReviewDeadlineBox.getChildren().addAll(firstReviewDeadlineLabel, firstReviewDeadlineRangeBox);
        
        // First Review Received Date
        VBox firstReviewReceivedBox = new VBox(8);
        Label firstReviewReceivedLabel = new Label(i18n.getString("column.firstreviewreceived"));
        firstReviewReceivedLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #2c3e50;");
        HBox firstReviewReceivedRangeBox = new HBox(10);
        DatePicker firstReviewReceivedFrom = new DatePicker();
        firstReviewReceivedFrom.setPromptText(fromOption);
        firstReviewReceivedFrom.setPrefWidth(170);
        firstReviewReceivedFrom.setStyle("-fx-background-radius: 5;");
        if (currentFilterValues.containsKey("firstReviewReceivedDateFrom")) {
            firstReviewReceivedFrom.setValue((LocalDate) currentFilterValues.get("firstReviewReceivedDateFrom"));
        }
        DatePicker firstReviewReceivedTo = new DatePicker();
        firstReviewReceivedTo.setPromptText(toOption);
        firstReviewReceivedTo.setPrefWidth(170);
        firstReviewReceivedTo.setStyle("-fx-background-radius: 5;");
        if (currentFilterValues.containsKey("firstReviewReceivedDateTo")) {
            firstReviewReceivedTo.setValue((LocalDate) currentFilterValues.get("firstReviewReceivedDateTo"));
        }
        firstReviewReceivedRangeBox.getChildren().addAll(firstReviewReceivedFrom, new Label("—"), firstReviewReceivedTo);
        firstReviewReceivedBox.getChildren().addAll(firstReviewReceivedLabel, firstReviewReceivedRangeBox);
        
        // Defense Date
        VBox defenseDateBox = new VBox(8);
        Label defenseDateLabel = new Label(i18n.getString("column.defensedate"));
        defenseDateLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #2c3e50;");
        HBox defenseDateRangeBox = new HBox(10);
        DatePicker defenseDateFrom = new DatePicker();
        defenseDateFrom.setPromptText(fromOption);
        defenseDateFrom.setPrefWidth(170);
        defenseDateFrom.setStyle("-fx-background-radius: 5;");
        if (currentFilterValues.containsKey("defenseDateFrom")) {
            defenseDateFrom.setValue((LocalDate) currentFilterValues.get("defenseDateFrom"));
        }
        DatePicker defenseDateTo = new DatePicker();
        defenseDateTo.setPromptText(toOption);
        defenseDateTo.setPrefWidth(170);
        defenseDateTo.setStyle("-fx-background-radius: 5;");
        if (currentFilterValues.containsKey("defenseDateTo")) {
            defenseDateTo.setValue((LocalDate) currentFilterValues.get("defenseDateTo"));
        }
        defenseDateRangeBox.getChildren().addAll(defenseDateFrom, new Label("—"), defenseDateTo);
        defenseDateBox.getChildren().addAll(defenseDateLabel, defenseDateRangeBox);
        
        // Degree Completion Date
        VBox degreeCompletionBox = new VBox(8);
        Label degreeCompletionLabel = new Label(i18n.getString("column.degreecompletiondate"));
        degreeCompletionLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #2c3e50;");
        HBox degreeCompletionRangeBox = new HBox(10);
        DatePicker degreeCompletionFrom = new DatePicker();
        degreeCompletionFrom.setPromptText(fromOption);
        degreeCompletionFrom.setPrefWidth(170);
        degreeCompletionFrom.setStyle("-fx-background-radius: 5;");
        if (currentFilterValues.containsKey("degreeCompletionDateFrom")) {
            degreeCompletionFrom.setValue((LocalDate) currentFilterValues.get("degreeCompletionDateFrom"));
        }
        DatePicker degreeCompletionTo = new DatePicker();
        degreeCompletionTo.setPromptText(toOption);
        degreeCompletionTo.setPrefWidth(170);
        degreeCompletionTo.setStyle("-fx-background-radius: 5;");
        if (currentFilterValues.containsKey("degreeCompletionDateTo")) {
            degreeCompletionTo.setValue((LocalDate) currentFilterValues.get("degreeCompletionDateTo"));
        }
        degreeCompletionRangeBox.getChildren().addAll(degreeCompletionFrom, new Label("—"), degreeCompletionTo);
        degreeCompletionBox.getChildren().addAll(degreeCompletionLabel, degreeCompletionRangeBox);
        
        // Certificate Issue Date
        VBox certificateIssueDateBox = new VBox(8);
        Label certificateIssueDateLabel = new Label(i18n.getString("column.certificateissuedate"));
        certificateIssueDateLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #2c3e50;");
        HBox certificateIssueDateRangeBox = new HBox(10);
        DatePicker certificateIssueDateFrom = new DatePicker();
        certificateIssueDateFrom.setPromptText(fromOption);
        certificateIssueDateFrom.setPrefWidth(170);
        certificateIssueDateFrom.setStyle("-fx-background-radius: 5;");
        if (currentFilterValues.containsKey("certificateIssueDateFrom")) {
            certificateIssueDateFrom.setValue((LocalDate) currentFilterValues.get("certificateIssueDateFrom"));
        }
        DatePicker certificateIssueDateTo = new DatePicker();
        certificateIssueDateTo.setPromptText(toOption);
        certificateIssueDateTo.setPrefWidth(170);
        certificateIssueDateTo.setStyle("-fx-background-radius: 5;");
        if (currentFilterValues.containsKey("certificateIssueDateTo")) {
            certificateIssueDateTo.setValue((LocalDate) currentFilterValues.get("certificateIssueDateTo"));
        }
        certificateIssueDateRangeBox.getChildren().addAll(certificateIssueDateFrom, new Label("—"), certificateIssueDateTo);
        certificateIssueDateBox.getChildren().addAll(certificateIssueDateLabel, certificateIssueDateRangeBox);
        
        datesContent.getChildren().addAll(
            startDateBox,
            endDateBox,
            submittedDateBox,
            new Separator(),
            createdAtBox,
            updatedAtBox,
            new Separator(),
            extension1Box,
            extension2Box,
            new Separator(),
            firstReviewDeadlineBox,
            firstReviewReceivedBox,
            new Separator(),
            defenseDateBox,
            degreeCompletionBox,
            new Separator(),
            certificateIssueDateBox
        );
        
        ScrollPane datesScroll = new ScrollPane(datesContent);
        datesScroll.setFitToWidth(true);
        datesScroll.setStyle("-fx-background: #fafafa; -fx-background-color: transparent;");
        datesTab.setContent(datesScroll);
        
        // ========== TAB 4: STATUS FLAGS ==========
        Tab statusTab = new Tab(i18n.getString("thesisgrid.filters.tab.status"));
        VBox statusContent = new VBox(15);
        statusContent.setPadding(new Insets(20));
        statusContent.setStyle("-fx-background-color: #fafafa;");
        
        // Alumni Participation
        VBox alumniBox = new VBox(8);
        Label alumniLabel = new Label(i18n.getString("column.alumni"));
        alumniLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #2c3e50;");
        ComboBox<String> alumniCombo = new ComboBox<>();
        alumniCombo.setPrefWidth(200);
        alumniCombo.setStyle("-fx-background-radius: 5;");
        alumniCombo.getItems().addAll(anyOption, yesOption, noOption);
        alumniCombo.setValue(anyOption);
        if (currentFilterValues.containsKey("alumni")) {
            Boolean value = (Boolean) currentFilterValues.get("alumni");
            alumniCombo.setValue(value ? yesOption : noOption);
        }
        alumniBox.getChildren().addAll(alumniLabel, alumniCombo);
        
        // Requirement Met
        VBox requirementBox = new VBox(8);
        Label requirementLabel = new Label(i18n.getString("column.reqmet"));
        requirementLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #2c3e50;");
        ComboBox<String> requirementCombo = new ComboBox<>();
        requirementCombo.setPrefWidth(200);
        requirementCombo.setStyle("-fx-background-radius: 5;");
        requirementCombo.getItems().addAll(anyOption, yesOption, noOption);
        requirementCombo.setValue(anyOption);
        if (currentFilterValues.containsKey("requirement")) {
            Boolean value = (Boolean) currentFilterValues.get("requirement");
            requirementCombo.setValue(value ? yesOption : noOption);
        }
        requirementBox.getChildren().addAll(requirementLabel, requirementCombo);
        
        // Email Status Filters Section
        Label emailHeader = new Label(i18n.getString("thesisgrid.filters.status.email"));
        emailHeader.setStyle("-fx-font-weight: bold; -fx-font-size: 14px; -fx-text-fill: #34495e;");
        
        // Registration Email Sent
        VBox regEmailBox = new VBox(8);
        Label regEmailLabel = new Label(i18n.getString("column.regemail"));
        regEmailLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #2c3e50;");
        ComboBox<String> regEmailCombo = new ComboBox<>();
        regEmailCombo.setPrefWidth(200);
        regEmailCombo.setStyle("-fx-background-radius: 5;");
        regEmailCombo.getItems().addAll(anyOption, yesOption, noOption);
        regEmailCombo.setValue(anyOption);
        if (currentFilterValues.containsKey("registrationEmailSent")) {
            Boolean value = (Boolean) currentFilterValues.get("registrationEmailSent");
            regEmailCombo.setValue(value ? yesOption : noOption);
        }
        regEmailBox.getChildren().addAll(regEmailLabel, regEmailCombo);
        
        // Submission Email Sent
        VBox subEmailBox = new VBox(8);
        Label subEmailLabel = new Label(i18n.getString("column.subemail"));
        subEmailLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #2c3e50;");
        ComboBox<String> subEmailCombo = new ComboBox<>();
        subEmailCombo.setPrefWidth(200);
        subEmailCombo.setStyle("-fx-background-radius: 5;");
        subEmailCombo.getItems().addAll(anyOption, yesOption, noOption);
        subEmailCombo.setValue(anyOption);
        if (currentFilterValues.containsKey("submissionEmailSent")) {
            Boolean value = (Boolean) currentFilterValues.get("submissionEmailSent");
            subEmailCombo.setValue(value ? yesOption : noOption);
        }
        subEmailBox.getChildren().addAll(subEmailLabel, subEmailCombo);
        
        // Deadline Email Sent
        VBox deadlineEmailBox = new VBox(8);
        Label deadlineEmailLabel = new Label(i18n.getString("column.deadlineemail"));
        deadlineEmailLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #2c3e50;");
        ComboBox<String> deadlineEmailCombo = new ComboBox<>();
        deadlineEmailCombo.setPrefWidth(200);
        deadlineEmailCombo.setStyle("-fx-background-radius: 5;");
        deadlineEmailCombo.getItems().addAll(anyOption, yesOption, noOption);
        deadlineEmailCombo.setValue(anyOption);
        if (currentFilterValues.containsKey("deadlineEmailSent")) {
            Boolean value = (Boolean) currentFilterValues.get("deadlineEmailSent");
            deadlineEmailCombo.setValue(value ? yesOption : noOption);
        }
        deadlineEmailBox.getChildren().addAll(deadlineEmailLabel, deadlineEmailCombo);
        
        // Certificate Issued
        VBox certificateIssuedBox = new VBox(8);
        Label certificateIssuedLabel = new Label(i18n.getString("column.certificateissued"));
        certificateIssuedLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #2c3e50;");
        ComboBox<String> certificateIssuedCombo = new ComboBox<>();
        certificateIssuedCombo.setPrefWidth(200);
        certificateIssuedCombo.setStyle("-fx-background-radius: 5;");
        certificateIssuedCombo.getItems().addAll(anyOption, yesOption, noOption);
        certificateIssuedCombo.setValue(anyOption);
        if (currentFilterValues.containsKey("certificateIssued")) {
            Boolean value = (Boolean) currentFilterValues.get("certificateIssued");
            certificateIssuedCombo.setValue(value ? yesOption : noOption);
        }
        certificateIssuedBox.getChildren().addAll(certificateIssuedLabel, certificateIssuedCombo);
        
        // Is External Thesis
        VBox isExternalThesisBox = new VBox(8);
        Label isExternalThesisLabel = new Label(i18n.getString("column.externalthesis"));
        isExternalThesisLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #2c3e50;");
        ComboBox<String> isExternalThesisCombo = new ComboBox<>();
        isExternalThesisCombo.setPrefWidth(200);
        isExternalThesisCombo.setStyle("-fx-background-radius: 5;");
        isExternalThesisCombo.getItems().addAll(anyOption, yesOption, noOption);
        isExternalThesisCombo.setValue(anyOption);
        if (currentFilterValues.containsKey("isExternalThesis")) {
            Boolean value = (Boolean) currentFilterValues.get("isExternalThesis");
            isExternalThesisCombo.setValue(value ? yesOption : noOption);
        }
        isExternalThesisBox.getChildren().addAll(isExternalThesisLabel, isExternalThesisCombo);
        
        statusContent.getChildren().addAll(
            alumniBox,
            requirementBox,
            new Separator(),
            emailHeader,
            regEmailBox,
            subEmailBox,
            deadlineEmailBox,
            new Separator(),
            certificateIssuedBox,
            isExternalThesisBox
        );
        
        ScrollPane statusScroll = new ScrollPane(statusContent);
        statusScroll.setFitToWidth(true);
        statusScroll.setStyle("-fx-background: #fafafa; -fx-background-color: transparent;");
        statusTab.setContent(statusScroll);
        
        // Add all tabs to TabPane
        tabPane.getTabs().addAll(studentTab, thesisTab, datesTab, statusTab);
        
        dialog.getDialogPane().setContent(tabPane);
        
        // Apply font size to dialog after content is set
        FontSizeManager.getInstance().applyToDialog(dialog);
        
        // Add buttons
        ButtonType applyButtonType = new ButtonType(i18n.getString("thesisgrid.filters.apply"), ButtonBar.ButtonData.OK_DONE);
        ButtonType clearButtonType = new ButtonType(i18n.getString("thesisgrid.filters.clearall"), ButtonBar.ButtonData.OTHER);
        ButtonType cancelButtonType = new ButtonType(i18n.getString("common.cancel"), ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().addAll(applyButtonType, clearButtonType, cancelButtonType);
        
        // Handle clear button
        Button clearButton = (Button) dialog.getDialogPane().lookupButton(clearButtonType);
        clearButton.setOnAction(e -> {
            // Clear student fields
            studentIdFromText.clear();
            studentIdToText.clear();
            studentNameText.clear();
            studentEmailText.clear();
            degreeText.setValue("");
            fieldText.setValue("");
            examRegText.clear();
            
            // Clear thesis fields
            titleText.clear();
            examinerText.setValue("");
            reviewerText.setValue("");
            startDateFrom.setValue(null);
            startDateTo.setValue(null);
            endDateFrom.setValue(null);
            endDateTo.setValue(null);
            submittedDateFrom.setValue(null);
            submittedDateTo.setValue(null);
            createdAtFrom.setValue(null);
            createdAtTo.setValue(null);
            updatedAtFrom.setValue(null);
            updatedAtTo.setValue(null);
            langText.setValue("");
            researchGroupText.clear();
            alumniCombo.setValue(anyOption);
            requirementCombo.setValue(anyOption);
            regEmailCombo.setValue(anyOption);
            subEmailCombo.setValue(anyOption);
            deadlineEmailCombo.setValue(anyOption);
            certificateIssuedCombo.setValue(anyOption);
            isExternalThesisCombo.setValue(anyOption);
            
            // Clear date fields
            extension1From.setValue(null);
            extension1To.setValue(null);
            extension2From.setValue(null);
            extension2To.setValue(null);
            firstReviewDeadlineFrom.setValue(null);
            firstReviewDeadlineTo.setValue(null);
            firstReviewReceivedFrom.setValue(null);
            firstReviewReceivedTo.setValue(null);
            defenseDateFrom.setValue(null);
            defenseDateTo.setValue(null);
            degreeCompletionFrom.setValue(null);
            degreeCompletionTo.setValue(null);
            certificateIssueDateFrom.setValue(null);
            certificateIssueDateTo.setValue(null);
            
            // Clear filter state and reload data
            currentFilters = null;
            filterValues.clear();
            currentPage = 0;
            loadData();
            updateDisplay();
            
            // Close dialog
            dialog.close();
            e.consume();
        });
        
        // Handle apply
        dialog.setResultConverter(buttonType -> {
            if (buttonType == applyButtonType) {
                // Clear existing filter values first
                filterValues.clear();
                
                // Create new filter criteria
                app.services.FilterCriteria filters = new app.services.FilterCriteria();
                boolean hasAnyFilter = false;
                
                // Student ID range
                if (!studentIdFromText.getText().trim().isEmpty()) {
                    filters.setStudentIdFrom(studentIdFromText.getText().trim());
                    filterValues.put("studentIdFrom", studentIdFromText.getText().trim());
                    hasAnyFilter = true;
                }
                if (!studentIdToText.getText().trim().isEmpty()) {
                    filters.setStudentIdTo(studentIdToText.getText().trim());
                    filterValues.put("studentIdTo", studentIdToText.getText().trim());
                    hasAnyFilter = true;
                }
                
                // Student name
                if (!studentNameText.getText().trim().isEmpty()) {
                    filters.setStudentName(studentNameText.getText().trim());
                    filterValues.put("studentName", studentNameText.getText().trim());
                    hasAnyFilter = true;
                }
                
                // Student email
                if (!studentEmailText.getText().trim().isEmpty()) {
                    filters.setStudentEmail(studentEmailText.getText().trim());
                    filterValues.put("studentEmail", studentEmailText.getText().trim());
                    hasAnyFilter = true;
                }
                
                // Degree
                if (degreeText.getValue() != null && !degreeText.getValue().trim().isEmpty()) {
                    filters.setDegree(degreeText.getValue().trim());
                    filterValues.put("degree", degreeText.getValue().trim());
                    hasAnyFilter = true;
                }
                
                // Field of study
                if (fieldText.getValue() != null && !fieldText.getValue().trim().isEmpty()) {
                    filters.setFieldOfStudy(fieldText.getValue().trim());
                    filterValues.put("field", fieldText.getValue().trim());
                    hasAnyFilter = true;
                }
                
                // Exam regulations
                if (!examRegText.getText().trim().isEmpty()) {
                    filters.setExamRegulations(examRegText.getText().trim());
                    filterValues.put("examRegulations", examRegText.getText().trim());
                    hasAnyFilter = true;
                }
                
                // Title
                if (!titleText.getText().trim().isEmpty()) {
                    filters.setTitle(titleText.getText().trim());
                    filterValues.put("title", titleText.getText().trim());
                    hasAnyFilter = true;
                }
                
                // Examiner
                if (examinerText.getValue() != null && !examinerText.getValue().trim().isEmpty()) {
                    filters.setExaminer(examinerText.getValue().trim());
                    filterValues.put("examiner", examinerText.getValue().trim());
                    hasAnyFilter = true;
                }
                
                // Reviewer
                if (reviewerText.getValue() != null && !reviewerText.getValue().trim().isEmpty()) {
                    filters.setReviewer(reviewerText.getValue().trim());
                    filterValues.put("reviewer", reviewerText.getValue().trim());
                    hasAnyFilter = true;
                }
                
                // Start date range
                if (startDateFrom.getValue() != null) {
                    filters.setStartDateFrom(startDateFrom.getValue());
                    filterValues.put("startDateFrom", startDateFrom.getValue());
                    hasAnyFilter = true;
                }
                if (startDateTo.getValue() != null) {
                    filters.setStartDateTo(startDateTo.getValue());
                    filterValues.put("startDateTo", startDateTo.getValue());
                    hasAnyFilter = true;
                }
                
                // End date range
                if (endDateFrom.getValue() != null) {
                    filters.setEndDateFrom(endDateFrom.getValue());
                    filterValues.put("endDateFrom", endDateFrom.getValue());
                    hasAnyFilter = true;
                }
                if (endDateTo.getValue() != null) {
                    filters.setEndDateTo(endDateTo.getValue());
                    filterValues.put("endDateTo", endDateTo.getValue());
                    hasAnyFilter = true;
                }
                
                // Submitted date range
                if (submittedDateFrom.getValue() != null) {
                    filters.setSubmittedDateFrom(submittedDateFrom.getValue());
                    filterValues.put("submittedDateFrom", submittedDateFrom.getValue());
                    hasAnyFilter = true;
                }
                if (submittedDateTo.getValue() != null) {
                    filters.setSubmittedDateTo(submittedDateTo.getValue());
                    filterValues.put("submittedDateTo", submittedDateTo.getValue());
                    hasAnyFilter = true;
                }
                
                // Created At date range
                if (createdAtFrom.getValue() != null) {
                    filters.setCreatedAtFrom(createdAtFrom.getValue());
                    filterValues.put("createdAtFrom", createdAtFrom.getValue());
                    hasAnyFilter = true;
                }
                if (createdAtTo.getValue() != null) {
                    filters.setCreatedAtTo(createdAtTo.getValue());
                    filterValues.put("createdAtTo", createdAtTo.getValue());
                    hasAnyFilter = true;
                }
                
                // Updated At date range
                if (updatedAtFrom.getValue() != null) {
                    filters.setUpdatedAtFrom(updatedAtFrom.getValue());
                    filterValues.put("updatedAtFrom", updatedAtFrom.getValue());
                    hasAnyFilter = true;
                }
                if (updatedAtTo.getValue() != null) {
                    filters.setUpdatedAtTo(updatedAtTo.getValue());
                    filterValues.put("updatedAtTo", updatedAtTo.getValue());
                    hasAnyFilter = true;
                }
                
                // Language
                if (langText.getValue() != null && !langText.getValue().trim().isEmpty()) {
                    String normalizedLang = I18nManager.normalizeLanguageCode(langText.getValue().trim());
                    filters.setPreferredLang(normalizedLang);
                    filterValues.put("language", normalizedLang);
                    hasAnyFilter = true;
                }
                
                // Research Group
                if (!researchGroupText.getText().trim().isEmpty()) {
                    filters.setResearchGroup(researchGroupText.getText().trim());
                    filterValues.put("researchGroup", researchGroupText.getText().trim());
                    hasAnyFilter = true;
                }
                
                // Alumni participation
                if (alumniCombo.getValue() != null && !alumniCombo.getValue().equals(anyOption)) {
                    boolean value = alumniCombo.getValue().equals(yesOption);
                    filters.setAlumniParticipation(value);
                    filterValues.put("alumni", value);
                    hasAnyFilter = true;
                }
                
                // Requirement met
                if (requirementCombo.getValue() != null && !requirementCombo.getValue().equals(anyOption)) {
                    boolean value = requirementCombo.getValue().equals(yesOption);
                    filters.setRequirementMet(value);
                    filterValues.put("requirement", value);
                    hasAnyFilter = true;
                }
                
                // Registration Email Sent
                if (regEmailCombo.getValue() != null && !regEmailCombo.getValue().equals(anyOption)) {
                    boolean value = regEmailCombo.getValue().equals(yesOption);
                    filters.setRegistrationEmailSent(value);
                    filterValues.put("registrationEmailSent", value);
                    hasAnyFilter = true;
                }
                
                // Submission Email Sent
                if (subEmailCombo.getValue() != null && !subEmailCombo.getValue().equals(anyOption)) {
                    boolean value = subEmailCombo.getValue().equals(yesOption);
                    filters.setSubmissionEmailSent(value);
                    filterValues.put("submissionEmailSent", value);
                    hasAnyFilter = true;
                }
                
                // Deadline Email Sent
                if (deadlineEmailCombo.getValue() != null && !deadlineEmailCombo.getValue().equals(anyOption)) {
                    boolean value = deadlineEmailCombo.getValue().equals(yesOption);
                    filters.setDeadlineEmailSent(value);
                    filterValues.put("deadlineEmailSent", value);
                    hasAnyFilter = true;
                }
                
                // Certificate Issued
                if (certificateIssuedCombo.getValue() != null && !certificateIssuedCombo.getValue().equals(anyOption)) {
                    boolean value = certificateIssuedCombo.getValue().equals(yesOption);
                    filters.setCertificateIssued(value);
                    filterValues.put("certificateIssued", value);
                    hasAnyFilter = true;
                }
                
                // Extension 1 range
                if (extension1From.getValue() != null) {
                    filters.setExtension1From(extension1From.getValue());
                    filterValues.put("extension1From", extension1From.getValue());
                    hasAnyFilter = true;
                }
                if (extension1To.getValue() != null) {
                    filters.setExtension1To(extension1To.getValue());
                    filterValues.put("extension1To", extension1To.getValue());
                    hasAnyFilter = true;
                }
                
                // Extension 2 range
                if (extension2From.getValue() != null) {
                    filters.setExtension2From(extension2From.getValue());
                    filterValues.put("extension2From", extension2From.getValue());
                    hasAnyFilter = true;
                }
                if (extension2To.getValue() != null) {
                    filters.setExtension2To(extension2To.getValue());
                    filterValues.put("extension2To", extension2To.getValue());
                    hasAnyFilter = true;
                }
                
                // First Review Deadline range
                if (firstReviewDeadlineFrom.getValue() != null) {
                    filters.setFirstReviewDeadlineFrom(firstReviewDeadlineFrom.getValue());
                    filterValues.put("firstReviewDeadlineFrom", firstReviewDeadlineFrom.getValue());
                    hasAnyFilter = true;
                }
                if (firstReviewDeadlineTo.getValue() != null) {
                    filters.setFirstReviewDeadlineTo(firstReviewDeadlineTo.getValue());
                    filterValues.put("firstReviewDeadlineTo", firstReviewDeadlineTo.getValue());
                    hasAnyFilter = true;
                }
                
                // First Review Received Date range
                if (firstReviewReceivedFrom.getValue() != null) {
                    filters.setFirstReviewReceivedDateFrom(firstReviewReceivedFrom.getValue());
                    filterValues.put("firstReviewReceivedDateFrom", firstReviewReceivedFrom.getValue());
                    hasAnyFilter = true;
                }
                if (firstReviewReceivedTo.getValue() != null) {
                    filters.setFirstReviewReceivedDateTo(firstReviewReceivedTo.getValue());
                    filterValues.put("firstReviewReceivedDateTo", firstReviewReceivedTo.getValue());
                    hasAnyFilter = true;
                }
                
                // Defense Date range
                if (defenseDateFrom.getValue() != null) {
                    filters.setDefenseDateFrom(defenseDateFrom.getValue());
                    filterValues.put("defenseDateFrom", defenseDateFrom.getValue());
                    hasAnyFilter = true;
                }
                if (defenseDateTo.getValue() != null) {
                    filters.setDefenseDateTo(defenseDateTo.getValue());
                    filterValues.put("defenseDateTo", defenseDateTo.getValue());
                    hasAnyFilter = true;
                }
                
                // Degree Completion Date range
                if (degreeCompletionFrom.getValue() != null) {
                    filters.setDegreeCompletionDateFrom(degreeCompletionFrom.getValue());
                    filterValues.put("degreeCompletionDateFrom", degreeCompletionFrom.getValue());
                    hasAnyFilter = true;
                }
                if (degreeCompletionTo.getValue() != null) {
                    filters.setDegreeCompletionDateTo(degreeCompletionTo.getValue());
                    filterValues.put("degreeCompletionDateTo", degreeCompletionTo.getValue());
                    hasAnyFilter = true;
                }
                
                // Certificate Issued
                if (certificateIssuedCombo.getValue() != null && !certificateIssuedCombo.getValue().equals(anyOption)) {
                    boolean value = certificateIssuedCombo.getValue().equals(yesOption);
                    filters.setCertificateIssued(value);
                    filterValues.put("certificateIssued", value);
                    hasAnyFilter = true;
                }
                
                // Certificate Issue Date range
                if (certificateIssueDateFrom.getValue() != null) {
                    filters.setCertificateIssueDateFrom(certificateIssueDateFrom.getValue());
                    filterValues.put("certificateIssueDateFrom", certificateIssueDateFrom.getValue());
                    hasAnyFilter = true;
                }
                if (certificateIssueDateTo.getValue() != null) {
                    filters.setCertificateIssueDateTo(certificateIssueDateTo.getValue());
                    filterValues.put("certificateIssueDateTo", certificateIssueDateTo.getValue());
                    hasAnyFilter = true;
                }
                
                // Is External Thesis
                if (isExternalThesisCombo.getValue() != null && !isExternalThesisCombo.getValue().equals(anyOption)) {
                    boolean value = isExternalThesisCombo.getValue().equals(yesOption);
                    filters.setIsExternalThesis(value);
                    filterValues.put("isExternalThesis", value);
                    hasAnyFilter = true;
                }
                
                // Apply filters
                currentFilters = hasAnyFilter ? filters : null;
                currentPage = 0; // Reset to first page
                loadData();
                updateDisplay();
            }
            return null;
        });
        
        dialog.showAndWait();
    }
    
    @FXML private void showViewOptions() {
        // Create dialog
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle(i18n.getString("thesisgrid.view.title"));
        dialog.setHeaderText(i18n.getString("thesisgrid.view.header"));
        
        // Create content
        VBox content = new VBox(10);
        content.setPadding(new Insets(20));
        content.setStyle("-fx-pref-width: 600px;");
        
        // Add "Select All" / "Deselect All" buttons
        HBox selectButtons = new HBox(10);
        Button selectAllBtn = new Button(i18n.getString("thesisgrid.view.selectall"));
        Button deselectAllBtn = new Button(i18n.getString("thesisgrid.view.deselectall"));
        selectButtons.getChildren().addAll(selectAllBtn, deselectAllBtn);
        selectButtons.setStyle("-fx-padding: 0 0 10 0;");
        
        // Create checkboxes for each column
        Map<String, CheckBox> columnCheckboxes = new HashMap<>();
        javafx.scene.layout.GridPane columnsBox = new javafx.scene.layout.GridPane();
        columnsBox.setHgap(15);
        columnsBox.setVgap(8);
        
        int row = 0;
        int col = 0;
        int maxCols = 3;
        
        for (TableColumn<Thesis, ?> column : tableView.getColumns()) {
            // Skip checkbox and actions columns
            if (column == colCheckbox || column == colActions) {
                continue;
            }
            
            CheckBox cb = new CheckBox(column.getText());
            BooleanProperty visibilityProperty = columnVisibility.get(column.getText());
            if (visibilityProperty != null) {
                cb.setSelected(visibilityProperty.get());
                columnCheckboxes.put(column.getText(), cb);
            }
            columnsBox.add(cb, col, row);
            
            col++;
            if (col >= maxCols) {
                col = 0;
                row++;
            }
        }
        
        // Select/Deselect All button actions
        selectAllBtn.setOnAction(e -> columnCheckboxes.values().forEach(cb -> cb.setSelected(true)));
        deselectAllBtn.setOnAction(e -> columnCheckboxes.values().forEach(cb -> cb.setSelected(false)));
        
        // Add to content
        content.getChildren().addAll(
            new Label(i18n.getString("thesisgrid.view.toggle")),
            selectButtons,
            new Separator(),
            columnsBox
        );
        
        dialog.getDialogPane().setContent(content);
        
        // Apply font size
        FontSizeManager.getInstance().applyFontSizes(content);
        
        // Add buttons
        ButtonType applyButtonType = new ButtonType(i18n.getString("common.apply"), ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelButtonType = new ButtonType(i18n.getString("common.cancel"), ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().addAll(applyButtonType, cancelButtonType);
        
        // Handle apply
        dialog.setResultConverter(buttonType -> {
            if (buttonType == applyButtonType) {
                // Apply visibility changes
                columnCheckboxes.forEach((columnName, checkbox) -> {
                    BooleanProperty visibilityProperty = columnVisibility.get(columnName);
                    if (visibilityProperty != null) {
                        visibilityProperty.set(checkbox.isSelected());
                    }
                });
            }
            return null;
        });
        
        dialog.showAndWait();
    }
    
    @FXML private void addNewThesis() {
        Optional<Thesis> result = AddEditThesisDialog.showAddDialog();
        result.ifPresent(thesis -> {
            // Reload current page from database
            loadData();
            updateDisplay();
            
            // Student grid no longer exists - all student data is in thesis grid
        });
    }
    
    // Pagination Events
    @FXML private void goToFirstPage() { goToPage(0); }
    @FXML private void goToPreviousPage() { goToPage(Math.max(0, currentPage - 1)); }
    @FXML private void goToNextPage() { goToPage(Math.min(totalPages - 1, currentPage + 1)); }
    @FXML private void goToLastPage() { goToPage(totalPages - 1); }
    
    private void goToPage(int page) {
        if (page >= 0 && page < totalPages) {
            currentPage = page;
            loadData(); // Reload from database for new page
            updateDisplay();
        }
    }
    
    // Bulk Actions
    @FXML private void deleteSelected() {
        List<Thesis> selectedItems = getSelectedItems();
        if (!selectedItems.isEmpty()) {
            Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
            alert.setTitle(i18n.getString("thesisgrid.delete.selected.title"));
            alert.setHeaderText(i18n.getString("thesisgrid.delete.selected.header", selectedItems.size()));
            alert.setContentText(i18n.getString("thesisgrid.delete.confirm.undo"));
            FontSizeManager.getInstance().applyToAlert(alert);
            
            alert.showAndWait().ifPresent(response -> {
                if (response == ButtonType.OK) {
                    // Delete from database
                    ThesisService service = new ThesisService();
                    selectedItems.forEach(service::delete);
                    
                    // Reload current page
                    rowCheckBoxes.clear();
                    loadData();
                    updateDisplay();
                }
            });
        }
    }
    
    @FXML private void exportSelected() {
        List<Thesis> selectedItems = getSelectedItems();
        
        if (selectedItems.isEmpty()) {
            app.services.DesktopNotificationService.getInstance()
                .notifyImportExport(i18n.getString("thesisgrid.export.warning.title"), "warning", i18n.getString("thesisgrid.export.warning.message"));
            return;
        }
        
        // Show file chooser
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle(i18n.getString("thesisgrid.export.chooser.title"));
        fileChooser.setInitialFileName(i18n.getString("thesisgrid.export.chooser.filename"));
        fileChooser.getExtensionFilters().add(
            new FileChooser.ExtensionFilter(i18n.getString("thesisgrid.export.chooser.csv"), "*.csv")
        );
        
        File file = fileChooser.showSaveDialog(tableView.getScene().getWindow());
        
        if (file != null) {
            try {
                CsvImportExportService exportService = new CsvImportExportService();
                exportService.exportSelectedToCSV(file, selectedItems);
                
                // Show success notification
                app.services.DesktopNotificationService.getInstance()
                    .notifyImportExport(i18n.getString("thesisgrid.export.title"), "success", 
                        i18n.getString("thesisgrid.export.success", selectedItems.size(), file.getName()));
                
            } catch (IOException e) {
                app.services.DesktopNotificationService.getInstance()
                    .notifyImportExport(i18n.getString("thesisgrid.export.title"), "failed", i18n.getString("thesisgrid.export.failed", e.getMessage()));
            }
        }
    }
    
    private List<Thesis> getSelectedItems() {
        return rowCheckBoxes.entrySet().stream()
            .filter(entry -> entry.getValue().isSelected())
            .map(Map.Entry::getKey)
            .collect(Collectors.toList());
    }
    
    @FXML private void markRegistrationEmailSent() {
        bulkUpdateEmailStatus("registration", true);
    }
    
    @FXML private void markRegistrationEmailNotSent() {
        bulkUpdateEmailStatus("registration", false);
    }
    
    @FXML private void markSubmissionEmailSent() {
        bulkUpdateEmailStatus("submission", true);
    }
    
    @FXML private void markSubmissionEmailNotSent() {
        bulkUpdateEmailStatus("submission", false);
    }
    
    @FXML private void markDeadlineEmailSent() {
        bulkUpdateEmailStatus("deadline", true);
    }
    
    @FXML private void markDeadlineEmailNotSent() {
        bulkUpdateEmailStatus("deadline", false);
    }
    
    @FXML private void markCertificateIssued() {
        bulkUpdateCertificateStatus(true);
    }
    
    @FXML private void markCertificateNotIssued() {
        bulkUpdateCertificateStatus(false);
    }
    
    private void bulkUpdateCertificateStatus(boolean issued) {
        List<Thesis> selectedItems = getSelectedItems();
        
        if (selectedItems.isEmpty()) {
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle(i18n.getString("thesisgrid.selection.none.title"));
            alert.setHeaderText(i18n.getString("thesisgrid.selection.none.header"));
            alert.setContentText(i18n.getString("thesisgrid.selection.none.message"));
            FontSizeManager.getInstance().applyToAlert(alert);
            alert.showAndWait();
            return;
        }
        
        // Confirmation dialog
        String action = issued ? "issued" : "not issued";
        
        Alert confirmAlert = new Alert(Alert.AlertType.CONFIRMATION);
        confirmAlert.setTitle(i18n.getString("thesisgrid.bulk.certificate.title"));
        confirmAlert.setHeaderText(i18n.getString("thesisgrid.bulk.certificate.header", action.toUpperCase()));
        confirmAlert.setContentText(i18n.getString("thesisgrid.bulk.certificate.message", selectedItems.size(), action));
        FontSizeManager.getInstance().applyToAlert(confirmAlert);
        
        confirmAlert.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                // Update certificate status
                for (Thesis thesis : selectedItems) {
                    thesis.setCertificateIssued(issued);
                    thesisService.save(thesis);
                }
                
                // Refresh table view
                tableView.refresh();
                
                // Show success notification
                app.services.DesktopNotificationService.getInstance()
                    .notifyImportExport(i18n.getString("thesisgrid.bulk.certificate.updated"), "success", 
                        i18n.getString("thesisgrid.bulk.certificate.updated.message", selectedItems.size(), action));
            }
        });
    }
    
    private void bulkUpdateEmailStatus(String emailType, boolean sent) {
        List<Thesis> selectedItems = getSelectedItems();
        
        if (selectedItems.isEmpty()) {
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle(i18n.getString("thesisgrid.selection.none.title"));
            alert.setHeaderText(i18n.getString("thesisgrid.selection.none.header"));
            alert.setContentText(i18n.getString("thesisgrid.selection.none.message"));
            FontSizeManager.getInstance().applyToAlert(alert);
            alert.showAndWait();
            return;
        }
        
        // Confirmation dialog
        String action = sent ? "sent" : "not sent";
        String emailTypeName = emailType.substring(0, 1).toUpperCase() + emailType.substring(1);
        
        Alert confirmAlert = new Alert(Alert.AlertType.CONFIRMATION);
        confirmAlert.setTitle(i18n.getString("thesisgrid.bulk.email.title"));
        confirmAlert.setHeaderText(i18n.getString("thesisgrid.bulk.email.header", emailTypeName, action.toUpperCase()));
        confirmAlert.setContentText(i18n.getString("thesisgrid.bulk.email.message", selectedItems.size(), emailTypeName.toLowerCase(), action));
        FontSizeManager.getInstance().applyToAlert(confirmAlert);
        
        confirmAlert.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                // Update email status based on type
                switch (emailType) {
                    case "registration":
                        thesisService.bulkUpdateRegistrationEmailSent(selectedItems, sent);
                        // Update local objects
                        selectedItems.forEach(thesis -> thesis.setRegistrationEmailSent(sent));
                        break;
                    case "submission":
                        thesisService.bulkUpdateSubmissionEmailSent(selectedItems, sent);
                        // Update local objects
                        selectedItems.forEach(thesis -> thesis.setSubmissionEmailSent(sent));
                        break;
                    case "deadline":
                        thesisService.bulkUpdateDeadlineEmailSent(selectedItems, sent);
                        // Update local objects
                        selectedItems.forEach(thesis -> thesis.setDeadlineEmailSent(sent));
                        break;
                }
                
                // Refresh table view
                tableView.refresh();
                
                // Show success notification
                app.services.DesktopNotificationService.getInstance()
                    .notify(i18n.getString("thesisgrid.bulk.complete"), "success", 
                        i18n.getString("thesisgrid.bulk.complete.message", selectedItems.size(), emailTypeName, action));
            }
        });
    }
    
    private void editThesis(Thesis thesis) {
        Optional<Thesis> result = AddEditThesisDialog.showEditDialog(thesis);
        result.ifPresent(updatedThesis -> {
            // Refresh table view
            tableView.refresh();
            updateDisplay();
            
            // Update in database (when enabled)
            ThesisService service = new ThesisService();
            service.save(updatedThesis);
        });
    }
    
    private void deleteThesis(Thesis thesis) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle(i18n.getString("thesisgrid.delete.title"));
        alert.setHeaderText(i18n.getString("thesisgrid.delete.header"));
        alert.setContentText(i18n.getString("thesisgrid.delete.message", thesis.getTitle()));
        FontSizeManager.getInstance().applyToAlert(alert);
        
        alert.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                // Delete from database
                ThesisService service = new ThesisService();
                service.delete(thesis);
                
                // Reload current page
                loadData();
                updateDisplay();
            }
        });
    }
    
    private void showEmailOptionsDialog(Thesis thesis) {
        Alert dialog = new Alert(Alert.AlertType.CONFIRMATION);
        dialog.setTitle(i18n.getString("thesisgrid.email.actions.title"));
        dialog.setHeaderText(i18n.getString("thesisgrid.email.actions.header", thesis.getTitle()));
        dialog.setContentText(i18n.getString("thesisgrid.email.actions.message"));
        
        ButtonType deadlineBtn = new ButtonType(i18n.getString("thesisgrid.email.deadline"));
        ButtonType registrationBtn = new ButtonType(i18n.getString("thesisgrid.email.registration"));
        ButtonType submissionBtn = new ButtonType(i18n.getString("thesisgrid.email.submission"));
        ButtonType cancelBtn = new ButtonType(i18n.getString("common.cancel"), ButtonBar.ButtonData.CANCEL_CLOSE);
        
        dialog.getButtonTypes().setAll(deadlineBtn, registrationBtn, submissionBtn, cancelBtn);
        FontSizeManager.getInstance().applyToAlert(dialog);
        
        dialog.showAndWait().ifPresent(response -> {
            MailtoLinkService mailtoService = MailtoLinkService.getInstance();
            
            if (response == deadlineBtn) {
                // Open deadline reminder email (runs in background thread with its own notifications)
                mailtoService.openDeadlineReminderEmail(thesis);
                
                // Mark as sent and update UI
                javafx.application.Platform.runLater(() -> {
                    thesis.setDeadlineEmailSent(true);
                    thesisService.save(thesis);
                    tableView.refresh();
                });
                
            } else if (response == registrationBtn) {
                // Open registration confirmation email (runs in background thread with its own notifications)
                mailtoService.openRegistrationConfirmationEmail(thesis);
                
                // Mark as sent and update UI
                javafx.application.Platform.runLater(() -> {
                    thesis.setRegistrationEmailSent(true);
                    thesisService.save(thesis);
                    tableView.refresh();
                });
                
            } else if (response == submissionBtn) {
                // Open submission received email (runs in background thread with its own notifications)
                mailtoService.openSubmissionConfirmationEmail(thesis);
                
                // Mark as sent and update UI
                javafx.application.Platform.runLater(() -> {
                    thesis.setSubmissionEmailSent(true);
                    thesisService.save(thesis);
                    tableView.refresh();
                });
            }
        });
    }
    
    
    private void showAlert(Alert.AlertType type, String title, String message) {
        String status = type == Alert.AlertType.INFORMATION ? "success" : 
                       type == Alert.AlertType.WARNING ? "warning" : "failed";
        app.services.DesktopNotificationService.getInstance()
            .notifyImportExport(title, status, message);
    }
}