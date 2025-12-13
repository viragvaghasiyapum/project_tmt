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

import java.io.File;
import java.io.IOException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;
import java.util.Optional;

import app.entities.Thesis;
import app.entities.Student;
import app.services.ThesisService;
import app.services.CsvImportExportService;
import app.services.ConfigService;
import app.services.EmailService;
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
    
    // Sticky Column
    @FXML private VBox checkboxColumn;
    @FXML private CheckBox selectAllCheckbox;
    @FXML private ScrollPane stickyScrollPane;
    
    // Table
    @FXML private TableView<Thesis> tableView;
    @FXML private TableColumn<Thesis, Void> colCheckbox;
    @FXML private TableColumn<Thesis, String> colThesisId;
    @FXML private TableColumn<Thesis, String> colStudentId;
    @FXML private TableColumn<Thesis, String> colStudentName;
    @FXML private TableColumn<Thesis, String> colStudentEmail;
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
        initializeData();
        setupTable();
        setupSearch();
        setupPagination();
        setupColumnVisibility();
        setupStickyColumn();
        setupKeyboardShortcuts();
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
            String description = historyManager.getUndoDescription();
            System.out.println("Undone: " + (description != null ? description : "Last edit"));
        }
    }
    
    private void handleRedo() {
        if (historyManager.redo()) {
            tableView.refresh();
            String description = historyManager.getRedoDescription();
            System.out.println("Redone: " + (description != null ? description : "Last edit"));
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
        
        // Student ID (from Student record, not database ID)
        colStudentId.setCellValueFactory(cellData -> {
            Student student = cellData.getValue().getStudent();
            return new javafx.beans.property.SimpleStringProperty(
                student != null ? student.getStudentId() : "N/A");
        });
        
        // Student details
        colStudentName.setCellValueFactory(cellData -> {
            Student student = cellData.getValue().getStudent();
            return new javafx.beans.property.SimpleStringProperty(
                student != null ? student.getFullName() : "N/A");
        });
        
        colStudentEmail.setCellValueFactory(cellData -> {
            Student student = cellData.getValue().getStudent();
            return new javafx.beans.property.SimpleStringProperty(
                student != null ? student.getUniEmail() : "N/A");
        });
        
        colDegree.setCellValueFactory(cellData -> {
            Student student = cellData.getValue().getStudent();
            return new javafx.beans.property.SimpleStringProperty(
                student != null && student.getDegree() != null ? student.getDegree() : "N/A");
        });
        
        colFieldOfStudy.setCellValueFactory(cellData -> {
            Student student = cellData.getValue().getStudent();
            return new javafx.beans.property.SimpleStringProperty(
                student != null && student.getFieldOfStudy() != null ? student.getFieldOfStudy() : "N/A");
        });
        
        colExamRegulations.setCellValueFactory(cellData -> {
            Student student = cellData.getValue().getStudent();
            return new javafx.beans.property.SimpleStringProperty(
                student != null && student.getExaminationRegulations() != null ? student.getExaminationRegulations() : "N/A");
        });
        
        // Thesis details (editable)
        colTitle.setCellValueFactory(new PropertyValueFactory<>("title"));
        setupEditableTextColumn(colTitle, (thesis, newValue) -> {
            String oldValue = thesis.getTitle();
            FieldEditCommand<Thesis, String> command = new FieldEditCommand<>(
                thesis, "Title", oldValue, newValue,
                Thesis::setTitle, Thesis::getTitle,
                () -> thesisService.save(thesis)
            );
            executeCommandWithHistoryUpdate(command);
        });
        
        colExaminer.setCellValueFactory(new PropertyValueFactory<>("examiner"));
        setupEditableComboBoxColumn(colExaminer, "examiner", (thesis, newValue) -> {
            String oldValue = thesis.getExaminer();
            FieldEditCommand<Thesis, String> command = new FieldEditCommand<>(
                thesis, "Examiner", oldValue, newValue,
                Thesis::setExaminer, Thesis::getExaminer,
                () -> thesisService.save(thesis)
            );
            executeCommandWithHistoryUpdate(command);
        });
        
        colReviewer.setCellValueFactory(new PropertyValueFactory<>("reviewer"));
        setupEditableComboBoxColumn(colReviewer, "reviewer", (thesis, newValue) -> {
            String oldValue = thesis.getReviewer();
            FieldEditCommand<Thesis, String> command = new FieldEditCommand<>(
                thesis, "Reviewer", oldValue, newValue,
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
                thesis, "Start Date", oldValue, newValue,
                Thesis::setStartDate, Thesis::getStartDate,
                () -> thesisService.save(thesis)
            );
            executeCommandWithHistoryUpdate(command);
        }, (thesis, newValue) -> {
            if (newValue != null && !ValidationUtils.isValidPastDate(newValue)) {
                return "Start date cannot be in the future";
            }
            if (newValue != null && thesis.getEndDate() != null && !ValidationUtils.isValidDateRange(newValue, thesis.getEndDate())) {
                return "Start date must be before end date";
            }
            return null;
        });
        
        colEndDate.setCellValueFactory(new PropertyValueFactory<>("endDate"));
        setupEditableDateColumnWithValidation(colEndDate, (thesis, newValue) -> {
            LocalDate oldValue = thesis.getEndDate();
            FieldEditCommand<Thesis, LocalDate> command = new FieldEditCommand<>(
                thesis, "End Date", oldValue, newValue,
                Thesis::setEndDate, Thesis::getEndDate,
                () -> thesisService.save(thesis)
            );
            executeCommandWithHistoryUpdate(command);
        }, (thesis, newValue) -> {
            if (newValue != null && !ValidationUtils.isValidPastDate(newValue)) {
                return "End date cannot be in the future";
            }
            if (newValue != null && thesis.getStartDate() != null && !ValidationUtils.isValidDateRange(thesis.getStartDate(), newValue)) {
                return "End date must be after start date";
            }
            return null;
        });
        
        colSubmittedDate.setCellValueFactory(new PropertyValueFactory<>("submittedDate"));
        setupEditableDateColumnWithValidation(colSubmittedDate, (thesis, newValue) -> {
            LocalDate oldValue = thesis.getSubmittedDate();
            FieldEditCommand<Thesis, LocalDate> command = new FieldEditCommand<>(
                thesis, "Submitted Date", oldValue, newValue,
                Thesis::setSubmittedDate, Thesis::getSubmittedDate,
                () -> thesisService.save(thesis)
            );
            executeCommandWithHistoryUpdate(command);
        }, (thesis, newValue) -> {
            if (newValue != null && !ValidationUtils.isValidPastDate(newValue)) {
                return "Submitted date cannot be in the future";
            }
            if (newValue != null && thesis.getStartDate() != null && newValue.isBefore(thesis.getStartDate())) {
                return "Submitted date cannot be before start date";
            }
            return null;
        });
        
        // Email sent status columns (read-only checkboxes)
        colRegistrationEmailSent.setCellValueFactory(new PropertyValueFactory<>("registrationEmailSent"));
        colRegistrationEmailSent.setCellFactory(col -> new TableCell<Thesis, Boolean>() {
            @Override
            protected void updateItem(Boolean item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                } else {
                    CheckBox checkBox = new CheckBox();
                    checkBox.setSelected(item);
                    checkBox.setDisable(true);
                    setGraphic(checkBox);
                }
            }
        });
        
        colSubmissionEmailSent.setCellValueFactory(new PropertyValueFactory<>("submissionEmailSent"));
        colSubmissionEmailSent.setCellFactory(col -> new TableCell<Thesis, Boolean>() {
            @Override
            protected void updateItem(Boolean item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                } else {
                    CheckBox checkBox = new CheckBox();
                    checkBox.setSelected(item);
                    checkBox.setDisable(true);
                    setGraphic(checkBox);
                }
            }
        });
        
        colDeadlineEmailSent.setCellValueFactory(new PropertyValueFactory<>("deadlineEmailSent"));
        colDeadlineEmailSent.setCellFactory(col -> new TableCell<Thesis, Boolean>() {
            @Override
            protected void updateItem(Boolean item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                } else {
                    CheckBox checkBox = new CheckBox();
                    checkBox.setSelected(item);
                    checkBox.setDisable(true);
                    setGraphic(checkBox);
                }
            }
        });
        
        // Language (editable ComboBox)
        colPreferredLang.setCellValueFactory(new PropertyValueFactory<>("preferredLang"));
        setupEditableComboBoxColumn(colPreferredLang, "language", (thesis, newValue) -> {
            String oldValue = thesis.getPreferredLang();
            FieldEditCommand<Thesis, String> command = new FieldEditCommand<>(
                thesis, "Preferred Language", oldValue, newValue,
                Thesis::setPreferredLang, Thesis::getPreferredLang,
                () -> thesisService.save(thesis)
            );
            executeCommandWithHistoryUpdate(command);
        });
        
        // Boolean columns (checkboxes)
        colAlumniPart.setCellValueFactory(new PropertyValueFactory<>("alumniParticipation"));
        colRequirementMet.setCellValueFactory(new PropertyValueFactory<>("requirementMet"));
        
        // Comment (editable)
        colComment.setCellValueFactory(new PropertyValueFactory<>("comment"));
        setupEditableTextColumn(colComment, (thesis, newValue) -> {
            String oldValue = thesis.getComment();
            FieldEditCommand<Thesis, String> command = new FieldEditCommand<>(
                thesis, "Comment", oldValue, newValue,
                Thesis::setComment, Thesis::getComment,
                () -> thesisService.save(thesis)
            );
            executeCommandWithHistoryUpdate(command);
        });
        
        // Timestamp columns (non-editable)
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault());
        colCreatedAt.setCellValueFactory(cellData -> {
            Instant createdAt = cellData.getValue().getCreatedAt();
            return new javafx.beans.property.SimpleStringProperty(
                createdAt != null ? formatter.format(createdAt) : "N/A");
        });
        colUpdatedAt.setCellValueFactory(cellData -> {
            Instant updatedAt = cellData.getValue().getUpdatedAt();
            return new javafx.beans.property.SimpleStringProperty(
                updatedAt != null ? formatter.format(updatedAt) : "N/A");
        });
        
        // Format boolean columns
        setupBooleanColumn(colAlumniPart);
        setupBooleanColumn(colRequirementMet);
        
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
                            .notifyImportExport("Validation Error", "failed", errorMessage);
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
                comboBox.getItems().addAll(configService.getDropdownValues(dropdownCategory));
                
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
                    updateHandler.update(editingThesis, newValue.trim());
                    commitEdit(newValue.trim());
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
            @Override
            protected void updateItem(Boolean value, boolean empty) {
                super.updateItem(value, empty);
                if (empty || value == null) {
                    setText(null);
                    setStyle("");
                } else {
                    if (value) {
                        setText("Yes");
                        setStyle("-fx-text-fill: #28a745; -fx-font-weight: bold; -fx-alignment: center;");
                    } else {
                        setText("No");
                        setStyle("-fx-text-fill: #6c757d; -fx-alignment: center;");
                    }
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
                    editBtn.setText("✏");
                    emailBtn.setText("✉");
                    deleteBtn.setText("🗑");
                }
                
                editBtn.setStyle("-fx-background-color: #007bff; -fx-text-fill: white; -fx-font-size: 10px; -fx-padding: 2 6 2 6;");
                emailBtn.setStyle("-fx-background-color: #28a745; -fx-text-fill: white; -fx-font-size: 10px; -fx-padding: 2 6 2 6;");
                deleteBtn.setStyle("-fx-background-color: #dc3545; -fx-text-fill: white; -fx-font-size: 10px; -fx-padding: 2 6 2 6;");
                
                // Add tooltips
                editBtn.setTooltip(new Tooltip("Edit thesis"));
                emailBtn.setTooltip(new Tooltip("Send email"));
                deleteBtn.setTooltip(new Tooltip("Delete thesis"));
                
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
        if (column == colStudentName) return "studentName";
        if (column == colStudentEmail) return "studentEmail";
        if (column == colDegree) return "degree";
        if (column == colFieldOfStudy) return "fieldOfStudy";
        if (column == colExamRegulations) return "examRegulations";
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
        return null; // Default (no sort)
    }
    
    private void setupStickyColumn() {
        // Hide the old sticky column since we're using table column checkboxes
        checkboxColumn.setVisible(false);
        checkboxColumn.setManaged(false);
        selectAllCheckbox.setVisible(false);
        selectAllCheckbox.setManaged(false);
        stickyScrollPane.setVisible(false);
        stickyScrollPane.setManaged(false);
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
        updateStickyColumn();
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
        
        pageInfoLabel.setText("Page " + (currentPage + 1) + " of " + totalPages);
        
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
    
    private void updateStickyColumn() {
        checkboxColumn.getChildren().clear();
        rowCheckBoxes.clear();
        
        for (Thesis record : currentPageData) {
            CheckBox checkBox = new CheckBox();
            checkBox.getStyleClass().add("grid-checkbox");
            checkBox.setPadding(new Insets(12, 0, 12, 0));
            checkBox.setOnAction(e -> updateSelectionState());
            
            rowCheckBoxes.put(record, checkBox);
            checkboxColumn.getChildren().add(checkBox);
        }
        
        updateSelectAllState();
    }
    
    private void updateBulkActionsState() {
        boolean hasSelection = rowCheckBoxes.values().stream().anyMatch(CheckBox::isSelected);
        bulkActionsMenu.setDisable(!hasSelection);
    }
    
    private void updateLabels() {
        totalRecordsLabel.setText(totalRecords + " record" + (totalRecords != 1 ? "s" : ""));
        
        long selectedCount = rowCheckBoxes.values().stream().mapToLong(cb -> cb.isSelected() ? 1 : 0).sum();
        selectedItemsLabel.setText(selectedCount + " selected");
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
                Label searchTag = new Label("🔍 " + truncateText(currentSearchKeyword, 30));
                searchTag.setStyle("-fx-background-color: #3498db; -fx-text-fill: white; -fx-padding: 6 12; -fx-background-radius: 15; -fx-font-size: 12px; -fx-font-weight: 500;");
                searchTag.setTooltip(new javafx.scene.control.Tooltip("Search: " + currentSearchKeyword));
                
                Button removeBtn = new Button("✕");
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
            addFilterTag("👤 ID From: " + currentFilters.getStudentIdFrom(), studentColor, "studentIdFrom");
        }
        if (currentFilters.getStudentIdTo() != null && !currentFilters.getStudentIdTo().trim().isEmpty()) {
            addFilterTag("👤 ID To: " + currentFilters.getStudentIdTo(), studentColor, "studentIdTo");
        }
        if (currentFilters.getStudentName() != null && !currentFilters.getStudentName().trim().isEmpty()) {
            addFilterTag("👤 " + truncateText(currentFilters.getStudentName(), 20), studentColor, "studentName");
        }
        if (currentFilters.getStudentEmail() != null && !currentFilters.getStudentEmail().trim().isEmpty()) {
            addFilterTag("✉ " + truncateText(currentFilters.getStudentEmail(), 20), studentColor, "studentEmail");
        }
        if (currentFilters.getDegree() != null && !currentFilters.getDegree().trim().isEmpty()) {
            addFilterTag("🎓 " + truncateText(currentFilters.getDegree(), 20), studentColor, "degree");
        }
        if (currentFilters.getFieldOfStudy() != null && !currentFilters.getFieldOfStudy().trim().isEmpty()) {
            addFilterTag("📚 " + truncateText(currentFilters.getFieldOfStudy(), 20), studentColor, "fieldOfStudy");
        }
        if (currentFilters.getExamRegulations() != null && !currentFilters.getExamRegulations().trim().isEmpty()) {
            addFilterTag("📋 " + truncateText(currentFilters.getExamRegulations(), 20), studentColor, "examRegulations");
        }
        
        // Thesis filters
        if (currentFilters.getTitle() != null && !currentFilters.getTitle().trim().isEmpty()) {
            addFilterTag("📄 " + truncateText(currentFilters.getTitle(), 25), thesisColor, "title");
        }
        if (currentFilters.getExaminer() != null && !currentFilters.getExaminer().trim().isEmpty()) {
            addFilterTag("👨‍🏫 " + truncateText(currentFilters.getExaminer(), 20), thesisColor, "examiner");
        }
        if (currentFilters.getReviewer() != null && !currentFilters.getReviewer().trim().isEmpty()) {
            addFilterTag("👩‍🏫 " + truncateText(currentFilters.getReviewer(), 20), thesisColor, "reviewer");
        }
        if (currentFilters.getPreferredLang() != null && !currentFilters.getPreferredLang().trim().isEmpty()) {
            addFilterTag("🌐 " + currentFilters.getPreferredLang(), thesisColor, "preferredLang");
        }
        if (currentFilters.getComment() != null && !currentFilters.getComment().trim().isEmpty()) {
            addFilterTag("💬 " + truncateText(currentFilters.getComment(), 20), thesisColor, "comment");
        }
        
        // Date filters
        if (currentFilters.getStartDateFrom() != null) {
            addFilterTag("📅 Start ≥ " + currentFilters.getStartDateFrom(), dateColor, "startDateFrom");
        }
        if (currentFilters.getStartDateTo() != null) {
            addFilterTag("📅 Start ≤ " + currentFilters.getStartDateTo(), dateColor, "startDateTo");
        }
        if (currentFilters.getEndDateFrom() != null) {
            addFilterTag("📅 End ≥ " + currentFilters.getEndDateFrom(), dateColor, "endDateFrom");
        }
        if (currentFilters.getEndDateTo() != null) {
            addFilterTag("📅 End ≤ " + currentFilters.getEndDateTo(), dateColor, "endDateTo");
        }
        if (currentFilters.getSubmittedDateFrom() != null) {
            addFilterTag("📅 Submitted ≥ " + currentFilters.getSubmittedDateFrom(), dateColor, "submittedDateFrom");
        }
        if (currentFilters.getSubmittedDateTo() != null) {
            addFilterTag("📅 Submitted ≤ " + currentFilters.getSubmittedDateTo(), dateColor, "submittedDateTo");
        }
        
        // Status filters
        if (currentFilters.getAlumniParticipation() != null) {
            addFilterTag("🎯 Alumni: " + (currentFilters.getAlumniParticipation() ? "Yes" : "No"), statusColor, "alumniParticipation");
        }
        if (currentFilters.getRequirementMet() != null) {
            addFilterTag("✓ Requirement: " + (currentFilters.getRequirementMet() ? "Met" : "Not Met"), statusColor, "requirementMet");
        }
    }
    
    /**
     * Add a single filter tag to the display
     */
    private void addFilterTag(String text, String color, String filterField) {
        Label tag = new Label(text);
        tag.setStyle("-fx-background-color: " + color + "; -fx-text-fill: white; -fx-padding: 6 12; -fx-background-radius: 15; -fx-font-size: 12px; -fx-font-weight: 500;");
        tag.setTooltip(new javafx.scene.control.Tooltip(text)); // Full text on hover
        
        Button removeBtn = new Button("✕");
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
        }
        
        // Check if any filters remain, if not, clear currentFilters
        if (!currentFilters.hasFilters()) {
            currentFilters = null;
        }
        
        // Reload data and update display
        currentPage = 0;
        loadData();
        updateDisplay();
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
        dialog.setTitle("Filter Thesis Records");
        dialog.setHeaderText(null); // Remove header for cleaner look
        
        // Store current filter values for pre-filling
        Map<String, Object> currentFilterValues = extractCurrentFilterValues();
        
        // Create TabPane for organized filter sections
        TabPane tabPane = new TabPane();
        tabPane.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabPane.setStyle("-fx-pref-width: 750px; -fx-pref-height: 550px;");
        
        // ========== TAB 1: STUDENT FILTERS ==========
        Tab studentTab = new Tab("  Student Info  ");
        VBox studentContent = new VBox(15);
        studentContent.setPadding(new Insets(20));
        studentContent.setStyle("-fx-background-color: #fafafa;");
        
        // Student ID Range
        VBox studentIdBox = new VBox(8);
        Label studentIdLabel = new Label("Student ID Range");
        studentIdLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #2c3e50;");
        HBox studentIdRangeBox = new HBox(10);
        TextField studentIdFromText = new TextField();
        studentIdFromText.setPromptText("From ID");
        studentIdFromText.setPrefWidth(150);
        studentIdFromText.setStyle("-fx-background-radius: 5; -fx-border-radius: 5; -fx-border-color: #bdc3c7;");
        if (currentFilterValues.containsKey("studentIdFrom")) {
            studentIdFromText.setText((String) currentFilterValues.get("studentIdFrom"));
        }
        TextField studentIdToText = new TextField();
        studentIdToText.setPromptText("To ID");
        studentIdToText.setPrefWidth(150);
        studentIdToText.setStyle("-fx-background-radius: 5; -fx-border-radius: 5; -fx-border-color: #bdc3c7;");
        if (currentFilterValues.containsKey("studentIdTo")) {
            studentIdToText.setText((String) currentFilterValues.get("studentIdTo"));
        }
        studentIdRangeBox.getChildren().addAll(studentIdFromText, new Label("—"), studentIdToText);
        studentIdBox.getChildren().addAll(studentIdLabel, studentIdRangeBox);
        
        // Student Name
        VBox studentNameBox = new VBox(8);
        Label studentNameLabel = new Label("Student Name");
        studentNameLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #2c3e50;");
        TextField studentNameText = new TextField();
        studentNameText.setPromptText("Search by name (partial match)");
        studentNameText.setStyle("-fx-background-radius: 5; -fx-border-radius: 5; -fx-border-color: #bdc3c7;");
        if (currentFilterValues.containsKey("studentName")) {
            studentNameText.setText((String) currentFilterValues.get("studentName"));
        }
        studentNameBox.getChildren().addAll(studentNameLabel, studentNameText);
        
        // Student Email
        VBox studentEmailBox = new VBox(8);
        Label studentEmailLabel = new Label("Student Email");
        studentEmailLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #2c3e50;");
        TextField studentEmailText = new TextField();
        studentEmailText.setPromptText("Search by email (partial match)");
        studentEmailText.setStyle("-fx-background-radius: 5; -fx-border-radius: 5; -fx-border-color: #bdc3c7;");
        if (currentFilterValues.containsKey("studentEmail")) {
            studentEmailText.setText((String) currentFilterValues.get("studentEmail"));
        }
        studentEmailBox.getChildren().addAll(studentEmailLabel, studentEmailText);
        
        // Degree
        VBox degreeBox = new VBox(8);
        Label degreeLabel = new Label("Degree Program");
        degreeLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #2c3e50;");
        ComboBox<String> degreeText = new ComboBox<>();
        degreeText.setEditable(true);
        degreeText.setPromptText("Select or type degree");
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
        Label fieldLabel = new Label("Field of Study");
        fieldLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #2c3e50;");
        ComboBox<String> fieldText = new ComboBox<>();
        fieldText.setEditable(true);
        fieldText.setPromptText("Select or type field");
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
        Label examRegLabel = new Label("Exam Regulations");
        examRegLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #2c3e50;");
        TextField examRegText = new TextField();
        examRegText.setPromptText("Search exam regulations (partial match)");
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
        Tab thesisTab = new Tab("  Thesis Details  ");
        VBox thesisContent = new VBox(15);
        thesisContent.setPadding(new Insets(20));
        thesisContent.setStyle("-fx-background-color: #fafafa;");
        
        // Title
        VBox titleBox = new VBox(8);
        Label titleLabel = new Label("Thesis Title");
        titleLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #2c3e50;");
        TextField titleText = new TextField();
        titleText.setPromptText("Search title (partial match)");
        titleText.setStyle("-fx-background-radius: 5; -fx-border-radius: 5; -fx-border-color: #bdc3c7;");
        if (currentFilterValues.containsKey("title")) {
            titleText.setText((String) currentFilterValues.get("title"));
        }
        titleBox.getChildren().addAll(titleLabel, titleText);
        
        // Examiner
        VBox examinerBox = new VBox(8);
        Label examinerLabel = new Label("Examiner");
        examinerLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #2c3e50;");
        ComboBox<String> examinerText = new ComboBox<>();
        examinerText.setEditable(true);
        examinerText.setPromptText("Select or type examiner");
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
        Label reviewerLabel = new Label("Reviewer");
        reviewerLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #2c3e50;");
        ComboBox<String> reviewerText = new ComboBox<>();
        reviewerText.setEditable(true);
        reviewerText.setPromptText("Select or type reviewer");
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
        Label langLabel = new Label("Preferred Language");
        langLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #2c3e50;");
        ComboBox<String> langText = new ComboBox<>();
        langText.setEditable(true);
        langText.setPromptText("Select or type language");
        langText.setPrefWidth(350);
        langText.setStyle("-fx-background-radius: 5;");
        langText.getItems().add("");
        langText.getItems().addAll(configService.getDropdownValues("language"));
        if (currentFilterValues.containsKey("language")) {
            langText.setValue((String) currentFilterValues.get("language"));
        }
        langBox.getChildren().addAll(langLabel, langText);
        
        // Comment
        VBox commentBox = new VBox(8);
        Label commentLabel = new Label("Comment");
        commentLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #2c3e50;");
        TextField commentText = new TextField();
        commentText.setPromptText("Search comment (partial match)");
        commentText.setStyle("-fx-background-radius: 5; -fx-border-radius: 5; -fx-border-color: #bdc3c7;");
        if (currentFilterValues.containsKey("comment")) {
            commentText.setText((String) currentFilterValues.get("comment"));
        }
        commentBox.getChildren().addAll(commentLabel, commentText);
        
        thesisContent.getChildren().addAll(
            titleBox,
            new Separator(),
            examinerBox,
            reviewerBox,
            new Separator(),
            langBox,
            commentBox
        );
        
        ScrollPane thesisScroll = new ScrollPane(thesisContent);
        thesisScroll.setFitToWidth(true);
        thesisScroll.setStyle("-fx-background: #fafafa; -fx-background-color: transparent;");
        thesisTab.setContent(thesisScroll);
        
        // ========== TAB 3: DATE RANGES ==========
        Tab datesTab = new Tab("  Date Ranges  ");
        VBox datesContent = new VBox(15);
        datesContent.setPadding(new Insets(20));
        datesContent.setStyle("-fx-background-color: #fafafa;");
        
        // Start Date
        VBox startDateBox = new VBox(8);
        Label startDateLabel = new Label("Start Date");
        startDateLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #2c3e50;");
        HBox startDateRangeBox = new HBox(10);
        DatePicker startDateFrom = new DatePicker();
        startDateFrom.setPromptText("From");
        startDateFrom.setPrefWidth(170);
        startDateFrom.setStyle("-fx-background-radius: 5;");
        if (currentFilterValues.containsKey("startDateFrom")) {
            startDateFrom.setValue((LocalDate) currentFilterValues.get("startDateFrom"));
        }
        DatePicker startDateTo = new DatePicker();
        startDateTo.setPromptText("To");
        startDateTo.setPrefWidth(170);
        startDateTo.setStyle("-fx-background-radius: 5;");
        if (currentFilterValues.containsKey("startDateTo")) {
            startDateTo.setValue((LocalDate) currentFilterValues.get("startDateTo"));
        }
        startDateRangeBox.getChildren().addAll(startDateFrom, new Label("—"), startDateTo);
        startDateBox.getChildren().addAll(startDateLabel, startDateRangeBox);
        
        // End Date
        VBox endDateBox = new VBox(8);
        Label endDateLabel = new Label("End Date");
        endDateLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #2c3e50;");
        HBox endDateRangeBox = new HBox(10);
        DatePicker endDateFrom = new DatePicker();
        endDateFrom.setPromptText("From");
        endDateFrom.setPrefWidth(170);
        endDateFrom.setStyle("-fx-background-radius: 5;");
        if (currentFilterValues.containsKey("endDateFrom")) {
            endDateFrom.setValue((LocalDate) currentFilterValues.get("endDateFrom"));
        }
        DatePicker endDateTo = new DatePicker();
        endDateTo.setPromptText("To");
        endDateTo.setPrefWidth(170);
        endDateTo.setStyle("-fx-background-radius: 5;");
        if (currentFilterValues.containsKey("endDateTo")) {
            endDateTo.setValue((LocalDate) currentFilterValues.get("endDateTo"));
        }
        endDateRangeBox.getChildren().addAll(endDateFrom, new Label("—"), endDateTo);
        endDateBox.getChildren().addAll(endDateLabel, endDateRangeBox);
        
        // Submitted Date
        VBox submittedDateBox = new VBox(8);
        Label submittedDateLabel = new Label("Submitted Date");
        submittedDateLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #2c3e50;");
        HBox submittedDateRangeBox = new HBox(10);
        DatePicker submittedDateFrom = new DatePicker();
        submittedDateFrom.setPromptText("From");
        submittedDateFrom.setPrefWidth(170);
        submittedDateFrom.setStyle("-fx-background-radius: 5;");
        if (currentFilterValues.containsKey("submittedDateFrom")) {
            submittedDateFrom.setValue((LocalDate) currentFilterValues.get("submittedDateFrom"));
        }
        DatePicker submittedDateTo = new DatePicker();
        submittedDateTo.setPromptText("To");
        submittedDateTo.setPrefWidth(170);
        submittedDateTo.setStyle("-fx-background-radius: 5;");
        if (currentFilterValues.containsKey("submittedDateTo")) {
            submittedDateTo.setValue((LocalDate) currentFilterValues.get("submittedDateTo"));
        }
        submittedDateRangeBox.getChildren().addAll(submittedDateFrom, new Label("—"), submittedDateTo);
        submittedDateBox.getChildren().addAll(submittedDateLabel, submittedDateRangeBox);
        
        // Created At
        VBox createdAtBox = new VBox(8);
        Label createdAtLabel = new Label("Created At");
        createdAtLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #2c3e50;");
        HBox createdAtRangeBox = new HBox(10);
        DatePicker createdAtFrom = new DatePicker();
        createdAtFrom.setPromptText("From");
        createdAtFrom.setPrefWidth(170);
        createdAtFrom.setStyle("-fx-background-radius: 5;");
        if (currentFilterValues.containsKey("createdAtFrom")) {
            createdAtFrom.setValue((LocalDate) currentFilterValues.get("createdAtFrom"));
        }
        DatePicker createdAtTo = new DatePicker();
        createdAtTo.setPromptText("To");
        createdAtTo.setPrefWidth(170);
        createdAtTo.setStyle("-fx-background-radius: 5;");
        if (currentFilterValues.containsKey("createdAtTo")) {
            createdAtTo.setValue((LocalDate) currentFilterValues.get("createdAtTo"));
        }
        createdAtRangeBox.getChildren().addAll(createdAtFrom, new Label("—"), createdAtTo);
        createdAtBox.getChildren().addAll(createdAtLabel, createdAtRangeBox);
        
        // Updated At
        VBox updatedAtBox = new VBox(8);
        Label updatedAtLabel = new Label("Updated At");
        updatedAtLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #2c3e50;");
        HBox updatedAtRangeBox = new HBox(10);
        DatePicker updatedAtFrom = new DatePicker();
        updatedAtFrom.setPromptText("From");
        updatedAtFrom.setPrefWidth(170);
        updatedAtFrom.setStyle("-fx-background-radius: 5;");
        if (currentFilterValues.containsKey("updatedAtFrom")) {
            updatedAtFrom.setValue((LocalDate) currentFilterValues.get("updatedAtFrom"));
        }
        DatePicker updatedAtTo = new DatePicker();
        updatedAtTo.setPromptText("To");
        updatedAtTo.setPrefWidth(170);
        updatedAtTo.setStyle("-fx-background-radius: 5;");
        if (currentFilterValues.containsKey("updatedAtTo")) {
            updatedAtTo.setValue((LocalDate) currentFilterValues.get("updatedAtTo"));
        }
        updatedAtRangeBox.getChildren().addAll(updatedAtFrom, new Label("—"), updatedAtTo);
        updatedAtBox.getChildren().addAll(updatedAtLabel, updatedAtRangeBox);
        
        datesContent.getChildren().addAll(
            startDateBox,
            endDateBox,
            submittedDateBox,
            new Separator(),
            createdAtBox,
            updatedAtBox
        );
        
        ScrollPane datesScroll = new ScrollPane(datesContent);
        datesScroll.setFitToWidth(true);
        datesScroll.setStyle("-fx-background: #fafafa; -fx-background-color: transparent;");
        datesTab.setContent(datesScroll);
        
        // ========== TAB 4: STATUS FLAGS ==========
        Tab statusTab = new Tab("  Status Flags  ");
        VBox statusContent = new VBox(15);
        statusContent.setPadding(new Insets(20));
        statusContent.setStyle("-fx-background-color: #fafafa;");
        
        // Alumni Participation
        VBox alumniBox = new VBox(8);
        Label alumniLabel = new Label("Alumni Participation");
        alumniLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #2c3e50;");
        ComboBox<String> alumniCombo = new ComboBox<>();
        alumniCombo.setPrefWidth(200);
        alumniCombo.setStyle("-fx-background-radius: 5;");
        alumniCombo.getItems().addAll("Any", "Yes", "No");
        alumniCombo.setValue("Any");
        if (currentFilterValues.containsKey("alumni")) {
            Boolean value = (Boolean) currentFilterValues.get("alumni");
            alumniCombo.setValue(value ? "Yes" : "No");
        }
        alumniBox.getChildren().addAll(alumniLabel, alumniCombo);
        
        // Requirement Met
        VBox requirementBox = new VBox(8);
        Label requirementLabel = new Label("Requirement Met");
        requirementLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #2c3e50;");
        ComboBox<String> requirementCombo = new ComboBox<>();
        requirementCombo.setPrefWidth(200);
        requirementCombo.setStyle("-fx-background-radius: 5;");
        requirementCombo.getItems().addAll("Any", "Yes", "No");
        requirementCombo.setValue("Any");
        if (currentFilterValues.containsKey("requirement")) {
            Boolean value = (Boolean) currentFilterValues.get("requirement");
            requirementCombo.setValue(value ? "Yes" : "No");
        }
        requirementBox.getChildren().addAll(requirementLabel, requirementCombo);
        
        // Email Status Filters Section
        Label emailHeader = new Label("Email Status");
        emailHeader.setStyle("-fx-font-weight: bold; -fx-font-size: 14px; -fx-text-fill: #34495e;");
        
        // Registration Email Sent
        VBox regEmailBox = new VBox(8);
        Label regEmailLabel = new Label("Registration Email Sent");
        regEmailLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #2c3e50;");
        ComboBox<String> regEmailCombo = new ComboBox<>();
        regEmailCombo.setPrefWidth(200);
        regEmailCombo.setStyle("-fx-background-radius: 5;");
        regEmailCombo.getItems().addAll("Any", "Yes", "No");
        regEmailCombo.setValue("Any");
        if (currentFilterValues.containsKey("registrationEmailSent")) {
            Boolean value = (Boolean) currentFilterValues.get("registrationEmailSent");
            regEmailCombo.setValue(value ? "Yes" : "No");
        }
        regEmailBox.getChildren().addAll(regEmailLabel, regEmailCombo);
        
        // Submission Email Sent
        VBox subEmailBox = new VBox(8);
        Label subEmailLabel = new Label("Submission Email Sent");
        subEmailLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #2c3e50;");
        ComboBox<String> subEmailCombo = new ComboBox<>();
        subEmailCombo.setPrefWidth(200);
        subEmailCombo.setStyle("-fx-background-radius: 5;");
        subEmailCombo.getItems().addAll("Any", "Yes", "No");
        subEmailCombo.setValue("Any");
        if (currentFilterValues.containsKey("submissionEmailSent")) {
            Boolean value = (Boolean) currentFilterValues.get("submissionEmailSent");
            subEmailCombo.setValue(value ? "Yes" : "No");
        }
        subEmailBox.getChildren().addAll(subEmailLabel, subEmailCombo);
        
        // Deadline Email Sent
        VBox deadlineEmailBox = new VBox(8);
        Label deadlineEmailLabel = new Label("Deadline Email Sent");
        deadlineEmailLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #2c3e50;");
        ComboBox<String> deadlineEmailCombo = new ComboBox<>();
        deadlineEmailCombo.setPrefWidth(200);
        deadlineEmailCombo.setStyle("-fx-background-radius: 5;");
        deadlineEmailCombo.getItems().addAll("Any", "Yes", "No");
        deadlineEmailCombo.setValue("Any");
        if (currentFilterValues.containsKey("deadlineEmailSent")) {
            Boolean value = (Boolean) currentFilterValues.get("deadlineEmailSent");
            deadlineEmailCombo.setValue(value ? "Yes" : "No");
        }
        deadlineEmailBox.getChildren().addAll(deadlineEmailLabel, deadlineEmailCombo);
        
        statusContent.getChildren().addAll(
            alumniBox,
            requirementBox,
            new Separator(),
            emailHeader,
            regEmailBox,
            subEmailBox,
            deadlineEmailBox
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
        ButtonType applyButtonType = new ButtonType("Apply Filters", ButtonBar.ButtonData.OK_DONE);
        ButtonType clearButtonType = new ButtonType("Clear All", ButtonBar.ButtonData.OTHER);
        ButtonType cancelButtonType = new ButtonType("Cancel", ButtonBar.ButtonData.CANCEL_CLOSE);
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
            commentText.clear();
            alumniCombo.setValue("Any");
            requirementCombo.setValue("Any");
            regEmailCombo.setValue("Any");
            subEmailCombo.setValue("Any");
            deadlineEmailCombo.setValue("Any");
            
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
                    filters.setPreferredLang(langText.getValue().trim());
                    filterValues.put("language", langText.getValue().trim());
                    hasAnyFilter = true;
                }
                
                // Comment
                if (!commentText.getText().trim().isEmpty()) {
                    filters.setComment(commentText.getText().trim());
                    filterValues.put("comment", commentText.getText().trim());
                    hasAnyFilter = true;
                }
                
                // Alumni participation
                if (alumniCombo.getValue() != null && !alumniCombo.getValue().equals("Any")) {
                    boolean value = alumniCombo.getValue().equals("Yes");
                    filters.setAlumniParticipation(value);
                    filterValues.put("alumni", value);
                    hasAnyFilter = true;
                }
                
                // Requirement met
                if (requirementCombo.getValue() != null && !requirementCombo.getValue().equals("Any")) {
                    boolean value = requirementCombo.getValue().equals("Yes");
                    filters.setRequirementMet(value);
                    filterValues.put("requirement", value);
                    hasAnyFilter = true;
                }
                
                // Registration Email Sent
                if (regEmailCombo.getValue() != null && !regEmailCombo.getValue().equals("Any")) {
                    boolean value = regEmailCombo.getValue().equals("Yes");
                    filters.setRegistrationEmailSent(value);
                    filterValues.put("registrationEmailSent", value);
                    hasAnyFilter = true;
                }
                
                // Submission Email Sent
                if (subEmailCombo.getValue() != null && !subEmailCombo.getValue().equals("Any")) {
                    boolean value = subEmailCombo.getValue().equals("Yes");
                    filters.setSubmissionEmailSent(value);
                    filterValues.put("submissionEmailSent", value);
                    hasAnyFilter = true;
                }
                
                // Deadline Email Sent
                if (deadlineEmailCombo.getValue() != null && !deadlineEmailCombo.getValue().equals("Any")) {
                    boolean value = deadlineEmailCombo.getValue().equals("Yes");
                    filters.setDeadlineEmailSent(value);
                    filterValues.put("deadlineEmailSent", value);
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
        dialog.setTitle("Column Visibility");
        dialog.setHeaderText("Select which columns to display");
        
        // Create content
        VBox content = new VBox(10);
        content.setPadding(new Insets(20));
        content.setStyle("-fx-pref-width: 600px;");
        
        // Add "Select All" / "Deselect All" buttons
        HBox selectButtons = new HBox(10);
        Button selectAllBtn = new Button("Select All");
        Button deselectAllBtn = new Button("Deselect All");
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
            new Label("Toggle column visibility:"),
            selectButtons,
            new Separator(),
            columnsBox
        );
        
        dialog.getDialogPane().setContent(content);
        
        // Apply font size
        FontSizeManager.getInstance().applyFontSizes(content);
        
        // Add buttons
        ButtonType applyButtonType = new ButtonType("Apply", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelButtonType = new ButtonType("Cancel", ButtonBar.ButtonData.CANCEL_CLOSE);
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
            
            // Refresh student grid if it exists (in case a new student was added)
            if (StudentGridController.getInstance() != null) {
                StudentGridController.getInstance().refreshData();
            }
        });
    }
    
    @FXML private void toggleSelectAll() {
        boolean selectAll = selectAllCheckbox.isSelected();
        rowCheckBoxes.values().forEach(cb -> cb.setSelected(selectAll));
        updateSelectionState();
    }
    
    private void updateSelectAllState() {
        if (rowCheckBoxes.isEmpty()) {
            selectAllCheckbox.setSelected(false);
            selectAllCheckbox.setIndeterminate(false);
            return;
        }
        
        long selectedCount = rowCheckBoxes.values().stream().mapToLong(cb -> cb.isSelected() ? 1 : 0).sum();
        
        if (selectedCount == 0) {
            selectAllCheckbox.setSelected(false);
            selectAllCheckbox.setIndeterminate(false);
        } else if (selectedCount == rowCheckBoxes.size()) {
            selectAllCheckbox.setSelected(true);
            selectAllCheckbox.setIndeterminate(false);
        } else {
            selectAllCheckbox.setSelected(false);
            selectAllCheckbox.setIndeterminate(true);
        }
    }
    
    private void updateSelectionState() {
        updateSelectAllState();
        updateBulkActionsState();
        updateLabels();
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
            alert.setTitle("Delete Selected");
            alert.setHeaderText("Delete " + selectedItems.size() + " thesis record(s)?");
            alert.setContentText("This action cannot be undone.");
            FontSizeManager.getInstance().applyToAlert(alert);
            
            alert.showAndWait().ifPresent(response -> {
                if (response == ButtonType.OK) {
                    // Delete from database
                    ThesisService service = new ThesisService();
                    selectedItems.forEach(service::delete);
                    
                    // Reload current page
                    rowCheckBoxes.clear();
                    selectAllCheckbox.setSelected(false);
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
                .notifyImportExport("Export Warning", "warning", "Please select at least one thesis record to export.");
            return;
        }
        
        // Show file chooser
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Export Selected Thesis Records");
        fileChooser.setInitialFileName("thesis_selected_export.csv");
        fileChooser.getExtensionFilters().add(
            new FileChooser.ExtensionFilter("CSV Files", "*.csv")
        );
        
        File file = fileChooser.showSaveDialog(tableView.getScene().getWindow());
        
        if (file != null) {
            try {
                CsvImportExportService exportService = new CsvImportExportService();
                exportService.exportSelectedToCSV(file, selectedItems);
                
                // Show success notification
                app.services.DesktopNotificationService.getInstance()
                    .notifyImportExport("Export", "success", 
                        "Successfully exported " + selectedItems.size() + " thesis record(s) to: " + file.getName());
                
            } catch (IOException e) {
                app.services.DesktopNotificationService.getInstance()
                    .notifyImportExport("Export", "failed", "Failed to export records: " + e.getMessage());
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
    
    private void bulkUpdateEmailStatus(String emailType, boolean sent) {
        List<Thesis> selectedItems = getSelectedItems();
        
        if (selectedItems.isEmpty()) {
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("No Selection");
            alert.setHeaderText("No thesis records selected");
            alert.setContentText("Please select at least one thesis record to update.");
            FontSizeManager.getInstance().applyToAlert(alert);
            alert.showAndWait();
            return;
        }
        
        // Confirmation dialog
        String action = sent ? "sent" : "not sent";
        String emailTypeName = emailType.substring(0, 1).toUpperCase() + emailType.substring(1);
        
        Alert confirmAlert = new Alert(Alert.AlertType.CONFIRMATION);
        confirmAlert.setTitle("Bulk Update Email Status");
        confirmAlert.setHeaderText("Mark " + emailTypeName + " Email as " + action.toUpperCase());
        confirmAlert.setContentText("Update " + selectedItems.size() + " thesis record(s) to mark " + 
                                    emailTypeName.toLowerCase() + " email as " + action + "?");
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
                    .notify("Bulk Update Complete", "success", 
                        "Successfully updated " + selectedItems.size() + " thesis record(s): " + 
                        emailTypeName + " email marked as " + action);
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
        alert.setTitle("Delete Thesis");
        alert.setHeaderText("Delete thesis record?");
        alert.setContentText("Are you sure you want to delete '" + thesis.getTitle() + "'?");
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
        dialog.setTitle("Send Email");
        dialog.setHeaderText("Send email for: " + thesis.getTitle());
        dialog.setContentText("Choose email type to send:");
        
        ButtonType deadlineBtn = new ButtonType("Deadline Reminder");
        ButtonType registrationBtn = new ButtonType("Registration Confirmation");
        ButtonType submissionBtn = new ButtonType("Submission Received");
        ButtonType cancelBtn = new ButtonType("Cancel", ButtonBar.ButtonData.CANCEL_CLOSE);
        
        dialog.getButtonTypes().setAll(deadlineBtn, registrationBtn, submissionBtn, cancelBtn);
        FontSizeManager.getInstance().applyToAlert(dialog);
        
        dialog.showAndWait().ifPresent(response -> {
            EmailService emailService = new EmailService();
            app.services.DesktopNotificationService notifyService = 
                app.services.DesktopNotificationService.getInstance();
            
            if (response == deadlineBtn) {
                // Send deadline reminder
                sendDeadlineReminderEmail(thesis, emailService, notifyService);
                
            } else if (response == registrationBtn) {
                // Send registration confirmation
                sendRegistrationConfirmationEmail(thesis, emailService, notifyService);
                
            } else if (response == submissionBtn) {
                // Send submission received
                sendSubmissionReceivedEmail(thesis, emailService, notifyService);
            }
        });
    }
    
    private void sendDeadlineReminderEmail(Thesis thesis, EmailService emailService, 
                                           app.services.DesktopNotificationService notifyService) {
        try {
            Student student = thesis.getStudent();
            String studentEmail = student.getUniEmail();
            String studentName = student.getName() + " " + student.getSurname();
            String thesisTitle = thesis.getTitle();
            String deadline = thesis.getEndDate() != null ? 
                thesis.getEndDate().format(java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy")) : "N/A";
            
            emailService.sendDeadlineReminderDirect(studentEmail, studentName, thesisTitle, deadline);
            
            // Update database field on successful send
            thesis.setDeadlineEmailSent(true);
            thesisService.save(thesis);
            tableView.refresh();
            
            notifyService.notifyEmailActivity(1, 0, "Deadline Reminder (Manual)");
            
            showAlert(Alert.AlertType.INFORMATION, "Email Sent", 
                "Deadline reminder email sent successfully to " + studentEmail);
        } catch (Exception e) {
            showAlert(Alert.AlertType.ERROR, "Email Failed", 
                "Failed to send deadline reminder: " + e.getMessage());
        }
    }
    
    private void sendRegistrationConfirmationEmail(Thesis thesis, EmailService emailService,
                                                   app.services.DesktopNotificationService notifyService) {
        try {
            boolean success = emailService.sendThesisRegistrationConfirmationDirect(thesis);
            if (success) {
                // Refresh table to show updated email status
                tableView.refresh();
                notifyService.notifyEmailActivity(1, 0, "Registration Confirmation (Manual)");
                showAlert(Alert.AlertType.INFORMATION, "Email Sent", 
                    "Registration confirmation email sent successfully to " + thesis.getStudent().getUniEmail());
            } else {
                notifyService.notifyEmailActivity(0, 1, "Registration Confirmation (Manual)");
                showAlert(Alert.AlertType.WARNING, "Email Failed", 
                    "Failed to send registration confirmation email. Check SMTP settings.");
            }
        } catch (Exception e) {
            showAlert(Alert.AlertType.ERROR, "Email Failed", 
                "Failed to send registration confirmation: " + e.getMessage());
        }
    }
    
    private void sendSubmissionReceivedEmail(Thesis thesis, EmailService emailService,
                                            app.services.DesktopNotificationService notifyService) {
        try {
            boolean success = emailService.sendThesisSubmissionConfirmationDirect(thesis);
            if (success) {
                // Refresh table to show updated email status
                tableView.refresh();
                notifyService.notifyEmailActivity(1, 0, "Submission Received (Manual)");
                showAlert(Alert.AlertType.INFORMATION, "Email Sent", 
                    "Submission received email sent successfully to " + thesis.getStudent().getUniEmail());
            } else {
                notifyService.notifyEmailActivity(0, 1, "Submission Received (Manual)");
                showAlert(Alert.AlertType.WARNING, "Email Failed", 
                    "Failed to send submission received email. Check SMTP settings.");
            }
        } catch (Exception e) {
            showAlert(Alert.AlertType.ERROR, "Email Failed", 
                "Failed to send submission received: " + e.getMessage());
        }
    }
    
    private void showAlert(Alert.AlertType type, String title, String message) {
        String status = type == Alert.AlertType.INFORMATION ? "success" : 
                       type == Alert.AlertType.WARNING ? "warning" : "failed";
        app.services.DesktopNotificationService.getInstance()
            .notifyImportExport(title, status, message);
    }
}