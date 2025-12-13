package app.ui.controllers;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.KeyEvent;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import app.utils.ValidationUtils;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

import app.entities.Student;
import app.services.StudentService;
import app.services.ConfigService;
import app.ui.dialogs.AddEditStudentDialog;
import app.ui.history.EditHistoryManager;
import app.ui.history.FieldEditCommand;
import app.ui.FontSizeManager;

public class StudentGridController {

    // Search and Filter Components
    @FXML private TextField searchField;
    @FXML private Button searchBtn;
    @FXML private Button clearSearchBtn;
    
    // Table
    @FXML private TableView<Student> tableView;
    @FXML private TableColumn<Student, Long> colId;
    @FXML private TableColumn<Student, String> colStudentId;
    @FXML private TableColumn<Student, String> colName;
    @FXML private TableColumn<Student, String> colSurname;
    @FXML private TableColumn<Student, String> colUniEmail;
    @FXML private TableColumn<Student, String> colPrivateEmail;
    @FXML private TableColumn<Student, String> colPhone;
    @FXML private TableColumn<Student, String> colPostalAddress;
    @FXML private TableColumn<Student, LocalDate> colDob;
    @FXML private TableColumn<Student, String> colBirthPlace;
    @FXML private TableColumn<Student, String> colDegree;
    @FXML private TableColumn<Student, String> colFieldOfStudy;
    @FXML private TableColumn<Student, String> colExamRegulations;
    @FXML private TableColumn<Student, String> colCreatedAt;
    @FXML private TableColumn<Student, String> colUpdatedAt;
    @FXML private TableColumn<Student, Void> colActions;
    
    // Pagination
    @FXML private ComboBox<String> recordsPerPageCombo;
    @FXML private Label pageInfoLabel;
    @FXML private Label totalRecordsLabel;
    @FXML private Button firstPageBtn;
    @FXML private Button prevPageBtn;
    @FXML private Button nextPageBtn;
    @FXML private Button lastPageBtn;
    @FXML private HBox pageNumbersContainer;
    
    // History Pane
    @FXML private VBox historyPane;
    @FXML private ListView<String> historyListView;
    @FXML private Button clearHistoryBtn;
    @FXML private Button closeHistoryBtn;
    
    // Data and State (Database-level pagination - no client-side collections)
    private ObservableList<Student> currentPageData;
    private ObservableList<String> historyItems;
    
    // Pagination State
    private int currentPage = 0;
    private int recordsPerPage = 25;
    private int totalPages = 0;
    private long totalRecords = 0;
    
    // Search and Sort State
    private String currentSearchKeyword = null;
    private String currentSortField = "";
    private boolean currentSortAscending = true;
    
    private StudentService studentService;
    private ConfigService configService;
    private EditHistoryManager historyManager;
    
    // Keyboard shortcuts for undo/redo
    private final KeyCodeCombination undoShortcut = new KeyCodeCombination(KeyCode.Z, KeyCombination.CONTROL_DOWN);
    private final KeyCodeCombination redoShortcut = new KeyCodeCombination(KeyCode.Y, KeyCombination.CONTROL_DOWN);
    private final KeyCodeCombination historyShortcut = new KeyCodeCombination(KeyCode.H, KeyCombination.CONTROL_DOWN);
    
    // Static instance for cross-controller communication
    private static StudentGridController instance;
    
    public StudentGridController() {
        instance = this;
    }
    
    public static StudentGridController getInstance() {
        return instance;
    }
    
    public void initialize() {
        studentService = new StudentService();
        configService = new ConfigService();
        historyManager = new EditHistoryManager();
        initializeData();
        setupTable();
        setupSearch();
        setupPagination();
        setupKeyboardShortcuts();
        setupHistoryPane();
        loadData();
        
        // Apply font sizes
        javafx.application.Platform.runLater(() -> {
            FontSizeManager.getInstance().applyToTableView(tableView);
        });
    }
    
    private void initializeData() {
        currentPageData = FXCollections.observableArrayList();
        tableView.setItems(currentPageData);
        tableView.setEditable(true);
    }
    
    private void setupKeyboardShortcuts() {
        tableView.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (undoShortcut.match(event)) {
                handleUndo();
                event.consume();
            } else if (redoShortcut.match(event)) {
                handleRedo();
                event.consume();
            } else if (historyShortcut.match(event)) {
                toggleHistoryPane();
                event.consume();
            }
        });
    }
    
    private void handleUndo() {
        if (historyManager.undo()) {
            tableView.refresh();
            String description = historyManager.getUndoDescription();
            System.out.println("Undone: " + (description != null ? description : "Last edit"));
            updateHistoryView();
        }
    }
    
    private void handleRedo() {
        if (historyManager.redo()) {
            tableView.refresh();
            String description = historyManager.getRedoDescription();
            System.out.println("Redone: " + (description != null ? description : "Last edit"));
            updateHistoryView();
        }
    }
    
    private void executeCommandWithHistoryUpdate(app.ui.history.EditCommand command) {
        historyManager.executeCommand(command);
        updateHistoryView();
    }
    
    private void setupHistoryPane() {
        historyItems = FXCollections.observableArrayList();
        if (historyListView != null) {
            historyListView.setItems(historyItems);
            
            // Add double-click to undo to that point
            historyListView.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2) {
                    int selectedIndex = historyListView.getSelectionModel().getSelectedIndex();
                    if (selectedIndex >= 0) {
                        // Undo to selected point
                        int undosNeeded = historyManager.getUndoSize() - selectedIndex - 1;
                        for (int i = 0; i < undosNeeded; i++) {
                            historyManager.undo();
                        }
                        tableView.refresh();
                        updateHistoryView();
                    }
                }
            });
        }
    }
    
    private void updateHistoryView() {
        if (historyItems == null) return;
        
        historyItems.clear();
        // Get undo history (most recent first)
        for (int i = historyManager.getUndoSize() - 1; i >= 0; i--) {
            historyItems.add("↩️  Undo #" + (historyManager.getUndoSize() - i));
        }
    }
    
    @FXML
    private void toggleHistoryPane() {
        if (historyPane != null) {
            boolean isVisible = historyPane.isVisible();
            historyPane.setVisible(!isVisible);
            historyPane.setManaged(!isVisible);
            if (!isVisible) {
                updateHistoryView();
            }
        }
    }
    
    @FXML
    private void clearHistory() {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Clear History");
        confirm.setHeaderText("Clear Edit History");
        confirm.setContentText("Are you sure you want to clear all edit history? This cannot be undone.");
        FontSizeManager.getInstance().applyToAlert(confirm);
        
        confirm.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                historyManager.clear();
                updateHistoryView();
            }
        });
    }
    
    private void setupTable() {
        // Configure columns based on database schema
        
        // Regular ID column (non-editable)
        colId.setCellValueFactory(cellData -> 
            new javafx.beans.property.SimpleLongProperty(cellData.getValue().getId()).asObject());
        
        // Editable columns
        colStudentId.setCellValueFactory(new PropertyValueFactory<>("studentId"));
        setupEditableTextColumn(colStudentId, (student, newValue) -> {
            String oldValue = student.getStudentId();
            FieldEditCommand<Student, String> command = new FieldEditCommand<>(
                student, "Student ID", oldValue, newValue,
                Student::setStudentId, Student::getStudentId,
                () -> {
                    studentService.save(student);
                    refreshStudentInAllRecords(student);
                }
            );
            executeCommandWithHistoryUpdate(command);
        });
        
        colName.setCellValueFactory(new PropertyValueFactory<>("name"));
        setupEditableTextColumn(colName, (student, newValue) -> {
            String oldValue = student.getName();
            FieldEditCommand<Student, String> command = new FieldEditCommand<>(
                student, "Name", oldValue, newValue,
                Student::setName, Student::getName,
                () -> {
                    studentService.save(student);
                    refreshStudentInAllRecords(student);
                }
            );
            executeCommandWithHistoryUpdate(command);
        });
        
        colSurname.setCellValueFactory(new PropertyValueFactory<>("surname"));
        setupEditableTextColumn(colSurname, (student, newValue) -> {
            String oldValue = student.getSurname();
            FieldEditCommand<Student, String> command = new FieldEditCommand<>(
                student, "Surname", oldValue, newValue,
                Student::setSurname, Student::getSurname,
                () -> {
                    studentService.save(student);
                    refreshStudentInAllRecords(student);
                }
            );
            executeCommandWithHistoryUpdate(command);
        });
        
        colUniEmail.setCellValueFactory(new PropertyValueFactory<>("uniEmail"));
        setupEditableTextColumnWithValidation(colUniEmail, (student, newValue) -> {
            String oldValue = student.getUniEmail();
            FieldEditCommand<Student, String> command = new FieldEditCommand<>(
                student, "University Email", oldValue, newValue,
                Student::setUniEmail, Student::getUniEmail,
                () -> {
                    studentService.save(student);
                    refreshStudentInAllRecords(student);
                }
            );
            executeCommandWithHistoryUpdate(command);
        }, value -> {
            if (value == null || value.trim().isEmpty()) {
                return null; // Allow empty
            }
            if (!ValidationUtils.isValidEmail(value)) {
                return "Invalid email format";
            }
            return null;
        });
        
        colPrivateEmail.setCellValueFactory(new PropertyValueFactory<>("privateEmail"));
        setupEditableTextColumnWithValidation(colPrivateEmail, (student, newValue) -> {
            String oldValue = student.getPrivateEmail();
            FieldEditCommand<Student, String> command = new FieldEditCommand<>(
                student, "Private Email", oldValue, newValue,
                Student::setPrivateEmail, Student::getPrivateEmail,
                () -> {
                    studentService.save(student);
                    refreshStudentInAllRecords(student);
                }
            );
            executeCommandWithHistoryUpdate(command);
        }, value -> {
            if (value == null || value.trim().isEmpty()) {
                return null; // Allow empty
            }
            if (!ValidationUtils.isValidEmail(value)) {
                return "Invalid email format";
            }
            return null;
        });
        
        colPhone.setCellValueFactory(new PropertyValueFactory<>("phone"));
        setupEditableTextColumnWithValidation(colPhone, (student, newValue) -> {
            String oldValue = student.getPhone();
            FieldEditCommand<Student, String> command = new FieldEditCommand<>(
                student, "Phone", oldValue, newValue,
                Student::setPhone, Student::getPhone,
                () -> {
                    studentService.save(student);
                    refreshStudentInAllRecords(student);
                }
            );
            executeCommandWithHistoryUpdate(command);
        }, value -> {
            if (value == null || value.trim().isEmpty()) {
                return null; // Allow empty
            }
            if (!ValidationUtils.isValidPhone(value)) {
                return "Invalid phone format (use + and digits only)";
            }
            return null;
        });
        
        colPostalAddress.setCellValueFactory(new PropertyValueFactory<>("postalAddress"));
        setupEditableTextColumn(colPostalAddress, (student, newValue) -> {
            String oldValue = student.getPostalAddress();
            FieldEditCommand<Student, String> command = new FieldEditCommand<>(
                student, "Postal Address", oldValue, newValue,
                Student::setPostalAddress, Student::getPostalAddress,
                () -> {
                    studentService.save(student);
                    refreshStudentInAllRecords(student);
                }
            );
            executeCommandWithHistoryUpdate(command);
        });
        
        colDob.setCellValueFactory(new PropertyValueFactory<>("dob"));
        setupEditableDateColumn(colDob, (student, newValue) -> {
            LocalDate oldValue = student.getDob();
            FieldEditCommand<Student, LocalDate> command = new FieldEditCommand<>(
                student, "Date of Birth", oldValue, newValue,
                Student::setDob, Student::getDob,
                () -> {
                    studentService.save(student);
                    refreshStudentInAllRecords(student);
                }
            );
            executeCommandWithHistoryUpdate(command);
        });
        
        colBirthPlace.setCellValueFactory(new PropertyValueFactory<>("birthPlace"));
        setupEditableTextColumn(colBirthPlace, (student, newValue) -> {
            String oldValue = student.getBirthPlace();
            FieldEditCommand<Student, String> command = new FieldEditCommand<>(
                student, "Birth Place", oldValue, newValue,
                Student::setBirthPlace, Student::getBirthPlace,
                () -> {
                    studentService.save(student);
                    refreshStudentInAllRecords(student);
                }
            );
            executeCommandWithHistoryUpdate(command);
        });
        
        colDegree.setCellValueFactory(new PropertyValueFactory<>("degree"));
        setupEditableComboBoxColumn(colDegree, "degree", (student, newValue) -> {
            String oldValue = student.getDegree();
            FieldEditCommand<Student, String> command = new FieldEditCommand<>(
                student, "Degree", oldValue, newValue,
                Student::setDegree, Student::getDegree,
                () -> {
                    studentService.save(student);
                    refreshStudentInAllRecords(student);
                }
            );
            executeCommandWithHistoryUpdate(command);
        });
        
        colFieldOfStudy.setCellValueFactory(new PropertyValueFactory<>("fieldOfStudy"));
        setupEditableComboBoxColumn(colFieldOfStudy, "field_of_study", (student, newValue) -> {
            String oldValue = student.getFieldOfStudy();
            FieldEditCommand<Student, String> command = new FieldEditCommand<>(
                student, "Field of Study", oldValue, newValue,
                Student::setFieldOfStudy, Student::getFieldOfStudy,
                () -> {
                    studentService.save(student);
                    refreshStudentInAllRecords(student);
                }
            );
            executeCommandWithHistoryUpdate(command);
        });
        
        colExamRegulations.setCellValueFactory(new PropertyValueFactory<>("examinationRegulations"));
        setupEditableTextColumn(colExamRegulations, (student, newValue) -> {
            String oldValue = student.getExaminationRegulations();
            FieldEditCommand<Student, String> command = new FieldEditCommand<>(
                student, "Examination Regulations", oldValue, newValue,
                Student::setExaminationRegulations, Student::getExaminationRegulations,
                () -> {
                    studentService.save(student);
                    refreshStudentInAllRecords(student);
                }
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
        
        // Setup actions column
        setupActionsColumn();
    }
    
    @FunctionalInterface
    private interface CellUpdateHandler<T> {
        void update(Student student, T newValue);
    }
    
    @FunctionalInterface
    private interface CellValidator {
        String validate(String value); // Returns error message or null if valid
    }
    
    private void setupEditableTextColumn(TableColumn<Student, String> column, CellUpdateHandler<String> updateHandler) {
        setupEditableTextColumnWithValidation(column, updateHandler, null);
    }
    
    private void setupEditableTextColumnWithValidation(TableColumn<Student, String> column, CellUpdateHandler<String> updateHandler, CellValidator validator) {
        column.setEditable(false); // Disable default editing behavior
        column.setCellFactory(col -> new TableCell<Student, String>() {
            private TextField textField;
            private String originalValue;
            private Student editingStudent;
            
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
                editingStudent = getTableView().getItems().get(getIndex());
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
                if (editingStudent == null) {
                    return;
                }
                String newValue = ValidationUtils.sanitize(textField.getText());
                
                // Validate if validator is provided
                if (validator != null) {
                    String errorMessage = validator.validate(newValue);
                    if (errorMessage != null) {
                        // Show error notification and keep editing
                        app.services.DesktopNotificationService.getInstance()
                            .notifyImportExport("Validation Error", "failed", errorMessage);
                        textField.requestFocus();
                        textField.selectAll();
                        return; // Don't commit invalid value
                    }
                }
                
                updateHandler.update(editingStudent, newValue);
                commitEdit(newValue);
                getTableView().refresh();
                editingStudent = null;
                getTableView().requestFocus();
                
                // Refresh thesis grid UI only (no DB reload needed)
                refreshThesisGridUI();
            }
        });
    }
    
    private void setupEditableDateColumn(TableColumn<Student, LocalDate> column, CellUpdateHandler<LocalDate> updateHandler) {
        column.setEditable(false); // Disable default editing behavior
        column.setCellFactory(col -> new TableCell<Student, LocalDate>() {
            private DatePicker datePicker;
            private LocalDate originalValue;
            private Student editingStudent;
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
                editingStudent = getTableView().getItems().get(getIndex());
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
                if (editingStudent == null) {
                    return;
                }
                LocalDate newValue = datePicker.getValue();
                updateHandler.update(editingStudent, newValue);
                commitEdit(newValue);
                getTableView().refresh();
                editingStudent = null;
                getTableView().requestFocus();
                
                // Refresh thesis grid UI only (no DB reload needed)
                refreshThesisGridUI();
            }
        });
    }
    
    private void setupEditableComboBoxColumn(TableColumn<Student, String> column, String dropdownCategory, CellUpdateHandler<String> updateHandler) {
        column.setEditable(false); // Disable default editing behavior
        column.setCellFactory(col -> new TableCell<Student, String>() {
            private ComboBox<String> comboBox;
            private String originalValue;
            private Student editingStudent;
            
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
                editingStudent = getTableView().getItems().get(getIndex());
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
                if (editingStudent == null) {
                    return;
                }
                String newValue = comboBox.getValue();
                if (newValue != null && !newValue.trim().isEmpty()) {
                    updateHandler.update(editingStudent, newValue.trim());
                    commitEdit(newValue.trim());
                } else {
                    // If empty, restore original
                    comboBox.setValue(originalValue);
                    cancelEdit();
                    return;
                }
                getTableView().refresh();
                editingStudent = null;
                getTableView().requestFocus();
                
                // Refresh thesis grid UI only (no DB reload needed)
                refreshThesisGridUI();
            }
        });
    }
    
    private void setupActionsColumn() {
        colActions.setCellFactory(column -> new TableCell<Student, Void>() {
            private final Button editBtn = new Button();
            
            {
                // Set edit icon
                try {
                    ImageView editIcon = new ImageView(new Image(getClass().getResourceAsStream("/icons/edit-student.png")));
                    editIcon.setFitHeight(14);
                    editIcon.setFitWidth(14);
                    editIcon.setPreserveRatio(true);
                    editBtn.setGraphic(editIcon);
                } catch (Exception e) {
                    editBtn.setText("✏");
                }
                
                editBtn.setStyle("-fx-background-color: #007bff; -fx-text-fill: white; -fx-font-size: 10px; -fx-padding: 2 6 2 6;");
                
                // Add tooltip
                editBtn.setTooltip(new Tooltip("Edit student"));
                
                editBtn.setOnAction(e -> {
                    Student student = getTableView().getItems().get(getIndex());
                    editStudent(student);
                });
            }
            
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    setGraphic(editBtn);
                }
            }
        });
    }
    
    private void setupSearch() {
        searchField.textProperty().addListener((observable, oldValue, newValue) -> {
            // Require minimum 3 characters for H2 Full-Text Search
            if (newValue != null && !newValue.trim().isEmpty() && newValue.trim().length() >= 3) {
                currentSearchKeyword = newValue.trim();
            } else {
                currentSearchKeyword = null;
            }
            
            currentPage = 0;
            loadData();
        });
    }
    
    /**
     * Creates optimized search predicate for student fields
     * Searches: student ID, name, surname, uni email
     */
    private void setupPagination() {
        recordsPerPageCombo.setItems(FXCollections.observableArrayList("10", "25", "50", "100", "All"));
        recordsPerPageCombo.setValue("25");
        
        recordsPerPageCombo.valueProperty().addListener((obs, oldVal, newVal) -> {
            if ("All".equals(newVal)) {
                recordsPerPage = Integer.MAX_VALUE;
            } else {
                recordsPerPage = Integer.parseInt(newVal);
            }
            currentPage = 0;
            loadData();
        });
    }
    
    private void loadData() {
        // Database-level pagination with H2 Full-Text Search
        int offset = currentPage * recordsPerPage;
        
        List<Student> students = studentService.getPage(
            offset, 
            recordsPerPage, 
            currentSearchKeyword,
            currentSortField,
            currentSortAscending
        );
        
        currentPageData.setAll(students);
        
        // Get total count for pagination
        totalRecords = studentService.count(currentSearchKeyword);
        totalPages = (int) Math.ceil((double) totalRecords / recordsPerPage);
        
        if (totalPages == 0) {
            totalPages = 1;
        }
        
        updateDisplay();
    }
    
    /**
     * Refresh student grid data - used when student data is updated from other views
     */
    public void refreshData() {
        currentPage = 0;
        loadData();
    }
    
    private void updateDisplay() {
        // Update labels
        totalRecordsLabel.setText(totalRecords + " record" + (totalRecords != 1 ? "s" : ""));
        pageInfoLabel.setText("Page " + (currentPage + 1) + " of " + totalPages);
        
        // Update pagination buttons
        firstPageBtn.setDisable(currentPage == 0);
        prevPageBtn.setDisable(currentPage == 0);
        nextPageBtn.setDisable(currentPage >= totalPages - 1);
        lastPageBtn.setDisable(currentPage >= totalPages - 1);
    }
    
    @FXML
    private void performSearch() {
        // Trigger search through text property listener
        searchField.setText(searchField.getText());
    }
    
    @FXML
    private void clearSearch() {
        searchField.clear();
    }
    
    private void editStudent(Student student) {
        Optional<Student> result = AddEditStudentDialog.showEditDialog(student);
        result.ifPresent(updatedStudent -> {
            loadData();
            updateDisplay();
        });
    }
    
    private void deleteStudent(Student student) {
        Alert confirmDialog = new Alert(Alert.AlertType.CONFIRMATION);
        confirmDialog.setTitle("Delete Student");
        confirmDialog.setHeaderText("Delete " + student.getFullName() + "?");
        confirmDialog.setContentText("This action cannot be undone. Are you sure?");
        FontSizeManager.getInstance().applyToAlert(confirmDialog);
        
        Optional<ButtonType> result = confirmDialog.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            studentService.delete(student);
            loadData();
        }
    }
    
    @FXML
    private void goToFirstPage() {
        currentPage = 0;
        loadData();
    }
    
    @FXML
    private void goToPreviousPage() {
        if (currentPage > 0) {
            currentPage--;
            loadData();
        }
    }
    
    @FXML
    private void goToNextPage() {
        if (currentPage < totalPages - 1) {
            currentPage++;
            loadData();
        }
    }
    
    @FXML
    private void goToLastPage() {
        currentPage = totalPages - 1;
        loadData();
    }
    
    /**
     * Refreshes a student record across all data structures and UI components.
     * This ensures that when a student is edited, the changes are reflected everywhere,
     * including in any thesis records that reference this student.
     */
    private void refreshStudentInAllRecords(Student student) {
        // Reload data from database
        loadData();
        
        // Refresh thesis grid UI to show updated student info
        refreshThesisGridUI();
    }
    
    /**
     * Refresh thesis grid UI only (no database reload)
     * Student objects are shared via EAGER fetch, so UI refresh is sufficient
     */
    private void refreshThesisGridUI() {
        ThesisGridController thesisController = ThesisGridController.getInstance();
        if (thesisController != null) {
            thesisController.refreshTableView();
        }
    }
    
    /**
     * Full refresh of thesis grid with database reload
     * Used when student is added or deleted
     */
    private void refreshThesisGrid() {
        ThesisGridController thesisController = ThesisGridController.getInstance();
        if (thesisController != null) {
            thesisController.refreshData();
        }
    }
}
