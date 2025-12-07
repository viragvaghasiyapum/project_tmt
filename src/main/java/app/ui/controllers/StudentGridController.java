package app.ui.controllers;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.Node;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.geometry.Insets;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

import app.entities.Student;
import app.services.StudentService;
import app.services.ConfigService;
import app.ui.dialogs.AddEditStudentDialog;

public class StudentGridController {

    // Search and Filter Components
    @FXML private TextField searchField;
    @FXML private Button searchBtn;
    @FXML private Button clearSearchBtn;
    @FXML private Button addBtn;
    
    // Bulk Actions
    @FXML private MenuButton bulkActionsMenu;
    @FXML private MenuItem deleteSelectedMenuItem;
    @FXML private MenuItem exportSelectedMenuItem;
    
    // Sticky Column
    @FXML private VBox checkboxColumn;
    @FXML private CheckBox selectAllCheckbox;
    @FXML private ScrollPane stickyScrollPane;
    
    // Table
    @FXML private TableView<Student> tableView;
    @FXML private TableColumn<Student, Void> colCheckbox;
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
    @FXML private TableColumn<Student, Void> colActions;
    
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
    
    // Data and State (Database-level pagination - no client-side collections)
    private ObservableList<Student> currentPageData;
    
    private Map<Student, CheckBox> rowCheckBoxes = new HashMap<>();
    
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
        initializeData();
        setupTable();
        setupSearch();
        setupPagination();
        setupStickyColumn();
        loadData();
    }
    
    private void initializeData() {
        currentPageData = FXCollections.observableArrayList();
        tableView.setItems(currentPageData);
        tableView.setEditable(true);
    }
    
    private void setupTable() {
        // Configure columns based on database schema
        
        // Setup checkbox column as first column
        setupCheckboxColumn();
        
        // Regular ID column (non-editable)
        colId.setCellValueFactory(cellData -> 
            new javafx.beans.property.SimpleLongProperty(cellData.getValue().getId()).asObject());
        
        // Editable columns
        colStudentId.setCellValueFactory(new PropertyValueFactory<>("studentId"));
        setupEditableTextColumn(colStudentId, (student, newValue) -> {
            student.setStudentId(newValue);
            studentService.save(student);
            refreshStudentInAllRecords(student);
        });
        
        colName.setCellValueFactory(new PropertyValueFactory<>("name"));
        setupEditableTextColumn(colName, (student, newValue) -> {
            student.setName(newValue);
            studentService.save(student);
            refreshStudentInAllRecords(student);
        });
        
        colSurname.setCellValueFactory(new PropertyValueFactory<>("surname"));
        setupEditableTextColumn(colSurname, (student, newValue) -> {
            student.setSurname(newValue);
            studentService.save(student);
            refreshStudentInAllRecords(student);
        });
        
        colUniEmail.setCellValueFactory(new PropertyValueFactory<>("uniEmail"));
        setupEditableTextColumn(colUniEmail, (student, newValue) -> {
            student.setUniEmail(newValue);
            studentService.save(student);
            refreshStudentInAllRecords(student);
        });
        
        colPrivateEmail.setCellValueFactory(new PropertyValueFactory<>("privateEmail"));
        setupEditableTextColumn(colPrivateEmail, (student, newValue) -> {
            student.setPrivateEmail(newValue);
            studentService.save(student);
            refreshStudentInAllRecords(student);
        });
        
        colPhone.setCellValueFactory(new PropertyValueFactory<>("phone"));
        setupEditableTextColumn(colPhone, (student, newValue) -> {
            student.setPhone(newValue);
            studentService.save(student);
            refreshStudentInAllRecords(student);
        });
        
        colPostalAddress.setCellValueFactory(new PropertyValueFactory<>("postalAddress"));
        setupEditableTextColumn(colPostalAddress, (student, newValue) -> {
            student.setPostalAddress(newValue);
            studentService.save(student);
            refreshStudentInAllRecords(student);
        });
        
        colDob.setCellValueFactory(new PropertyValueFactory<>("dob"));
        setupEditableDateColumn(colDob, (student, newValue) -> {
            student.setDob(newValue);
            studentService.save(student);
            refreshStudentInAllRecords(student);
        });
        
        colBirthPlace.setCellValueFactory(new PropertyValueFactory<>("birthPlace"));
        setupEditableTextColumn(colBirthPlace, (student, newValue) -> {
            student.setBirthPlace(newValue);
            studentService.save(student);
            refreshStudentInAllRecords(student);
        });
        
        colDegree.setCellValueFactory(new PropertyValueFactory<>("degree"));
        setupEditableComboBoxColumn(colDegree, "degree", (student, newValue) -> {
            student.setDegree(newValue);
            studentService.save(student);
            refreshStudentInAllRecords(student);
        });
        
        colFieldOfStudy.setCellValueFactory(new PropertyValueFactory<>("fieldOfStudy"));
        setupEditableComboBoxColumn(colFieldOfStudy, "field_of_study", (student, newValue) -> {
            student.setFieldOfStudy(newValue);
            studentService.save(student);
            refreshStudentInAllRecords(student);
        });
        
        colExamRegulations.setCellValueFactory(new PropertyValueFactory<>("examinationRegulations"));
        setupEditableTextColumn(colExamRegulations, (student, newValue) -> {
            student.setExaminationRegulations(newValue);
            studentService.save(student);
            refreshStudentInAllRecords(student);
        });
        
        // Setup actions column
        setupActionsColumn();
    }
    
    @FunctionalInterface
    private interface CellUpdateHandler<T> {
        void update(Student student, T newValue);
    }
    
    private void setupEditableTextColumn(TableColumn<Student, String> column, CellUpdateHandler<String> updateHandler) {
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
                String newValue = textField.getText();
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
    
    private void setupCheckboxColumn() {
        colCheckbox.setCellFactory(column -> new TableCell<Student, Void>() {
            private final CheckBox checkBox = new CheckBox();
            private Long recordId;
            
            {
                checkBox.getStyleClass().add("grid-checkbox");
                checkBox.setSelected(false); // Initialize as unselected
                
                checkBox.selectedProperty().addListener((obs, oldVal, newVal) -> {
                    if (!isEmpty() && recordId != null) {
                        Student student = getTableView().getItems().get(getIndex());
                        if (newVal) {
                            rowCheckBoxes.put(student, checkBox);
                        } else {
                            rowCheckBoxes.remove(student);
                        }
                        updateSelectedLabel();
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
                } else {
                    Student student = getTableView().getItems().get(getIndex());
                    recordId = student.getId();
                    checkBox.setUserData(recordId); // Store ID as user data
                    checkBox.setSelected(rowCheckBoxes.containsKey(student));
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
                for (Student student : currentPageData) {
                    CheckBox cb = new CheckBox();
                    cb.setSelected(true);
                    cb.setUserData(student.getId());
                    rowCheckBoxes.put(student, cb);
                }
            }
            tableView.refresh();
            updateSelectedLabel();
            updateBulkActionsState();
        });
    }
    
    private void setupActionsColumn() {
        colActions.setCellFactory(column -> new TableCell<Student, Void>() {
            private final Button editBtn = new Button("✏️");
            private final Button deleteBtn = new Button("🗑️");
            private final HBox buttons = new HBox(5, editBtn, deleteBtn);
            
            {
                editBtn.setStyle("-fx-background-color: #007bff; -fx-text-fill: white; -fx-font-size: 10px; -fx-padding: 2 6 2 6;");
                deleteBtn.setStyle("-fx-background-color: #dc3545; -fx-text-fill: white; -fx-font-size: 10px; -fx-padding: 2 6 2 6;");
                
                editBtn.setOnAction(e -> {
                    Student student = getTableView().getItems().get(getIndex());
                    editStudent(student);
                });
                
                deleteBtn.setOnAction(e -> {
                    Student student = getTableView().getItems().get(getIndex());
                    deleteStudent(student);
                });
            }
            
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    setGraphic(buttons);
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
    
    private void setupStickyColumn() {
        // Hide the old sticky column since we're using table column checkboxes
        checkboxColumn.setVisible(false);
        checkboxColumn.setManaged(false);
        selectAllCheckbox.setVisible(false);
        selectAllCheckbox.setManaged(false);
        stickyScrollPane.setVisible(false);
        stickyScrollPane.setManaged(false);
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
        rowCheckBoxes.clear();
        currentPage = 0;
        loadData();
    }
    
    private void updateDisplay() {
        // Update checkboxes
        updateCheckboxColumn();
        
        // Update labels
        totalRecordsLabel.setText(totalRecords + " record" + (totalRecords != 1 ? "s" : ""));
        pageInfoLabel.setText("Page " + (currentPage + 1) + " of " + totalPages);
        updateSelectedLabel();
        
        // Update pagination buttons
        firstPageBtn.setDisable(currentPage == 0);
        prevPageBtn.setDisable(currentPage == 0);
        nextPageBtn.setDisable(currentPage >= totalPages - 1);
        lastPageBtn.setDisable(currentPage >= totalPages - 1);
        
        updateBulkActionsState();
    }
    
    private void updateCheckboxColumn() {
        checkboxColumn.getChildren().clear();
        rowCheckBoxes.clear();
        
        for (Student student : currentPageData) {
            CheckBox checkBox = new CheckBox();
            checkBox.getStyleClass().add("grid-checkbox");
            checkBox.setPrefHeight(40);
            checkBox.setMaxHeight(40);
            checkBox.setMinHeight(40);
            
            VBox.setMargin(checkBox, new Insets(0, 0, 0, 15));
            
            checkBox.selectedProperty().addListener((obs, oldVal, newVal) -> {
                updateSelectedLabel();
                updateBulkActionsState();
            });
            
            rowCheckBoxes.put(student, checkBox);
            checkboxColumn.getChildren().add(checkBox);
        }
    }
    
    private void updateSelectedLabel() {
        long selectedCount = rowCheckBoxes.values().stream()
            .filter(CheckBox::isSelected)
            .count();
        selectedItemsLabel.setText(selectedCount + " selected");
    }
    
    private void updateBulkActionsState() {
        boolean hasSelection = rowCheckBoxes.values().stream().anyMatch(CheckBox::isSelected);
        bulkActionsMenu.setDisable(!hasSelection);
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
    
    @FXML
    private void addNewStudent() {
        Optional<Student> result = AddEditStudentDialog.showAddDialog();
        result.ifPresent(student -> {
            loadData();
            updateDisplay();
        });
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
        
        Optional<ButtonType> result = confirmDialog.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            studentService.delete(student);
            loadData();
        }
    }
    
    @FXML
    private void toggleSelectAll() {
        boolean selectAll = selectAllCheckbox.isSelected();
        rowCheckBoxes.values().forEach(cb -> cb.setSelected(selectAll));
    }
    
    @FXML
    private void deleteSelected() {
        List<Student> toDelete = new ArrayList<>();
        rowCheckBoxes.forEach((student, checkbox) -> {
            if (checkbox.isSelected()) {
                toDelete.add(student);
            }
        });
        
        if (toDelete.isEmpty()) return;
        
        Alert confirmDialog = new Alert(Alert.AlertType.CONFIRMATION);
        confirmDialog.setTitle("Delete Students");
        confirmDialog.setHeaderText("Delete " + toDelete.size() + " student(s)?");
        confirmDialog.setContentText("This action cannot be undone. Are you sure?");
        
        Optional<ButtonType> result = confirmDialog.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            toDelete.forEach(student -> studentService.delete(student));
            selectAllCheckbox.setSelected(false);
            loadData();
        }
    }
    
    @FXML
    private void exportSelected() {
        // Placeholder for export functionality
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Export");
        alert.setHeaderText("Export functionality");
        alert.setContentText("Export feature will be implemented soon.");
        alert.showAndWait();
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
