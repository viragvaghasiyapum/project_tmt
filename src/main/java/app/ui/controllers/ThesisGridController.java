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
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;
import java.util.function.Predicate;
import java.util.Optional;

import app.entities.Thesis;
import app.entities.Student;
import app.services.ThesisService;
import app.ui.dialogs.AddEditThesisDialog;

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
    @FXML private MenuItem markCompletedMenuItem;
    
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
    @FXML private TableColumn<Thesis, String> colTitle;
    @FXML private TableColumn<Thesis, String> colExaminer;
    @FXML private TableColumn<Thesis, String> colReviewer;
    @FXML private TableColumn<Thesis, LocalDate> colStartDate;
    @FXML private TableColumn<Thesis, LocalDate> colEndDate;
    @FXML private TableColumn<Thesis, LocalDate> colSubmittedDate;
    @FXML private TableColumn<Thesis, String> colPreferredLang;
    @FXML private TableColumn<Thesis, Boolean> colAlumniPart;
    @FXML private TableColumn<Thesis, Boolean> colRequirementMet;
    @FXML private TableColumn<Thesis, String> colComment;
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
    private ObservableList<Thesis> allData;
    private FilteredList<Thesis> filteredData;
    private SortedList<Thesis> sortedData;
    private ObservableList<Thesis> currentPageData;
    
    private Map<Thesis, CheckBox> rowCheckBoxes = new HashMap<>();
    private Map<String, Predicate<Thesis>> activeFilters = new HashMap<>();
    
    // Pagination State
    private int currentPage = 0;
    private int recordsPerPage = 25;
    private int totalPages = 0;
    
    private ThesisService thesisService;
    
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
        initializeData();
        setupTable();
        setupSearch();
        setupPagination();
        setupColumnVisibility();
        setupStickyColumn();
        loadData();
        updateDisplay();
    }
    
    private void initializeData() {
        allData = FXCollections.observableArrayList();
        filteredData = new FilteredList<>(allData);
        sortedData = new SortedList<>(filteredData);
        currentPageData = FXCollections.observableArrayList();
        
        tableView.setItems(currentPageData);
        tableView.setEditable(true);
        sortedData.comparatorProperty().bind(tableView.comparatorProperty());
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
        
        // Thesis details (editable)
        colTitle.setCellValueFactory(new PropertyValueFactory<>("title"));
        setupEditableTextColumn(colTitle, (thesis, newValue) -> {
            thesis.setTitle(newValue);
            thesisService.save(thesis);
        });
        
        colExaminer.setCellValueFactory(new PropertyValueFactory<>("examiner"));
        setupEditableTextColumn(colExaminer, (thesis, newValue) -> {
            thesis.setExaminer(newValue);
            thesisService.save(thesis);
        });
        
        colReviewer.setCellValueFactory(new PropertyValueFactory<>("reviewer"));
        setupEditableTextColumn(colReviewer, (thesis, newValue) -> {
            thesis.setReviewer(newValue);
            thesisService.save(thesis);
        });
        
        // Date columns (editable)
        colStartDate.setCellValueFactory(new PropertyValueFactory<>("startDate"));
        setupEditableDateColumn(colStartDate, (thesis, newValue) -> {
            thesis.setStartDate(newValue);
            thesisService.save(thesis);
        });
        
        colEndDate.setCellValueFactory(new PropertyValueFactory<>("endDate"));
        setupEditableDateColumn(colEndDate, (thesis, newValue) -> {
            thesis.setEndDate(newValue);
            thesisService.save(thesis);
        });
        
        colSubmittedDate.setCellValueFactory(new PropertyValueFactory<>("submittedDate"));
        setupEditableDateColumn(colSubmittedDate, (thesis, newValue) -> {
            thesis.setSubmittedDate(newValue);
            thesisService.save(thesis);
        });
        
        // Language (editable)
        colPreferredLang.setCellValueFactory(new PropertyValueFactory<>("preferredLang"));
        setupEditableTextColumn(colPreferredLang, (thesis, newValue) -> {
            thesis.setPreferredLang(newValue);
            thesisService.save(thesis);
        });
        
        // Boolean columns (checkboxes)
        colAlumniPart.setCellValueFactory(new PropertyValueFactory<>("alumniParticipation"));
        colRequirementMet.setCellValueFactory(new PropertyValueFactory<>("requirementMet"));
        
        // Comment (editable)
        colComment.setCellValueFactory(new PropertyValueFactory<>("comment"));
        setupEditableTextColumn(colComment, (thesis, newValue) -> {
            thesis.setComment(newValue);
            thesisService.save(thesis);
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
                String newValue = textField.getText();
                updateHandler.update(editingThesis, newValue);
                commitEdit(newValue);
                getTableView().refresh();
                editingThesis = null;
                getTableView().requestFocus();
            }
        });
    }
    
    private void setupEditableDateColumn(TableColumn<Thesis, LocalDate> column, CellUpdateHandler<LocalDate> updateHandler) {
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
                updateHandler.update(editingThesis, newValue);
                commitEdit(newValue);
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
                        setText("✓");
                        setStyle("-fx-text-fill: #28a745; -fx-font-weight: bold; -fx-alignment: center;");
                    } else {
                        setText("✗");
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
                } else {
                    Thesis thesis = getTableView().getItems().get(getIndex());
                    recordId = thesis.getId();
                    checkBox.setUserData(recordId); // Store ID as user data
                    checkBox.setSelected(rowCheckBoxes.containsKey(thesis));
                    setGraphic(checkBox);
                }
            }
        });
        
        // Setup select all checkbox in column header
        CheckBox headerCheckbox = new CheckBox();
        headerCheckbox.getStyleClass().add("grid-header-checkbox");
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
            private final Button editBtn = new Button("✏️");
            private final Button deleteBtn = new Button("🗑️");
            private final HBox buttons = new HBox(5, editBtn, deleteBtn);
            
            {
                editBtn.setStyle("-fx-background-color: #007bff; -fx-text-fill: white; -fx-font-size: 10px; -fx-padding: 2 6 2 6;");
                deleteBtn.setStyle("-fx-background-color: #dc3545; -fx-text-fill: white; -fx-font-size: 10px; -fx-padding: 2 6 2 6;");
                
                editBtn.setOnAction(e -> {
                    Thesis thesis = getTableView().getItems().get(getIndex());
                    editThesis(thesis);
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
            if (newValue != null && !newValue.trim().isEmpty()) {
                activeFilters.put("search", createSearchPredicate(newValue.trim()));
            } else {
                activeFilters.remove("search");
            }
            applyFilters();
        });
    }
    
    private Predicate<Thesis> createSearchPredicate(String searchText) {
        String lowerSearchText = searchText.toLowerCase();
        return thesis -> {
            String studentName = thesis.getStudent() != null ? thesis.getStudent().getFullName() : "";
            String title = thesis.getTitle() != null ? thesis.getTitle() : "";
            return studentName.toLowerCase().contains(lowerSearchText) ||
                   title.toLowerCase().contains(lowerSearchText) ||
                   (thesis.getStartDate() != null && thesis.getStartDate().toString().contains(lowerSearchText));
        };
    }
    
    private void setupPagination() {
        recordsPerPageCombo.getItems().addAll("10", "25", "50", "100");
        recordsPerPageCombo.setValue("25");
        recordsPerPageCombo.setOnAction(e -> {
            recordsPerPage = Integer.parseInt(recordsPerPageCombo.getValue());
            currentPage = 0;
            updateDisplay();
        });
    }
    
    private void setupColumnVisibility() {
        for (TableColumn<Thesis, ?> column : tableView.getColumns()) {
            columnVisibility.put(column.getText(), new SimpleBooleanProperty(true));
            column.visibleProperty().bind(columnVisibility.get(column.getText()));
        }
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
        ThesisService thesisService = new ThesisService();
        List<Thesis> records = thesisService.getAll();
        allData.addAll(records);
    }
    
    /**
     * Refresh thesis grid data - used when student data is updated
     */
    public void refreshData() {
        allData.clear();
        rowCheckBoxes.clear();
        loadData();
        updateDisplay();
    }

    

    
    private void updateDisplay() {
        applyFilters();
        updatePagination();
        updateStickyColumn();
        updateBulkActionsState();
        updateLabels();
    }
    
    private void applyFilters() {
        Predicate<Thesis> combinedPredicate = activeFilters.values().stream()
            .reduce(Predicate::and)
            .orElse(thesis -> true);
        
        filteredData.setPredicate(combinedPredicate);
        currentPage = 0; // Reset to first page when filters change
        updateActiveFiltersDisplay();
    }
    
    private void updatePagination() {
        int totalRecords = filteredData.size();
        totalPages = (int) Math.ceil((double) totalRecords / recordsPerPage);
        totalPages = Math.max(1, totalPages);
        
        // Adjust current page if necessary
        currentPage = Math.min(currentPage, totalPages - 1);
        currentPage = Math.max(0, currentPage);
        
        // Update page data
        int startIndex = currentPage * recordsPerPage;
        int endIndex = Math.min(startIndex + recordsPerPage, totalRecords);
        
        currentPageData.clear();
        if (startIndex < totalRecords) {
            currentPageData.addAll(sortedData.subList(startIndex, endIndex));
        }
        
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
    
    private void updateActiveFiltersDisplay() {
        if (activeFilters.isEmpty()) {
            activeFiltersContainer.setVisible(false);
            activeFiltersContainer.setManaged(false);
        } else {
            activeFiltersContainer.setVisible(true);
            activeFiltersContainer.setManaged(true);
            
            activeFiltersBox.getChildren().clear();
            for (Map.Entry<String, Predicate<Thesis>> entry : activeFilters.entrySet()) {
                Label filterTag = new Label(entry.getKey().toUpperCase());
                filterTag.getStyleClass().add("filter-tag");
                
                Button removeBtn = new Button("✕");
                removeBtn.getStyleClass().add("filter-remove-btn");
                removeBtn.setOnAction(e -> {
                    activeFilters.remove(entry.getKey());
                    if (entry.getKey().equals("search")) {
                        searchField.clear();
                    }
                    applyFilters();
                });
                
                HBox filterItem = new HBox(5, filterTag, removeBtn);
                filterItem.getStyleClass().add("filter-item");
                activeFiltersBox.getChildren().add(filterItem);
            }
        }
    }
    
    private void updateBulkActionsState() {
        boolean hasSelection = rowCheckBoxes.values().stream().anyMatch(CheckBox::isSelected);
        bulkActionsMenu.setDisable(!hasSelection);
    }
    
    private void updateLabels() {
        totalRecordsLabel.setText(filteredData.size() + " record" + (filteredData.size() != 1 ? "s" : ""));
        
        long selectedCount = rowCheckBoxes.values().stream().mapToLong(cb -> cb.isSelected() ? 1 : 0).sum();
        selectedItemsLabel.setText(selectedCount + " selected");
    }
    
    // Event Handlers
    @FXML private void performSearch() { /* Search is real-time via listener */ }
    @FXML private void clearSearch() { searchField.clear(); }
    
    @FXML private void showFilters() {
        // TODO: Implement filters popup
    }
    
    @FXML private void showViewOptions() {
        // TODO: Implement view options popup
    }
    
    @FXML private void addNewThesis() {
        Optional<Thesis> result = AddEditThesisDialog.showAddDialog();
        result.ifPresent(thesis -> {
            allData.add(thesis);
            tableView.refresh();
            updateDisplay();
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
            
            alert.showAndWait().ifPresent(response -> {
                if (response == ButtonType.OK) {
                    allData.removeAll(selectedItems);
                    updateDisplay();
                }
            });
        }
    }
    
    @FXML private void exportSelected() {
        List<Thesis> selectedItems = getSelectedItems();
        // TODO: Implement export functionality
    }
    
    @FXML private void markSelectedCompleted() {
        List<Thesis> selectedItems = getSelectedItems();
        // TODO: Implement mark as completed functionality
    }
    
    @FXML private void clearAllFilters() {
        activeFilters.clear();
        searchField.clear();
        applyFilters();
    }
    
    private List<Thesis> getSelectedItems() {
        return rowCheckBoxes.entrySet().stream()
            .filter(entry -> entry.getValue().isSelected())
            .map(Map.Entry::getKey)
            .collect(Collectors.toList());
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
        
        alert.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                allData.remove(thesis);
                updateDisplay();
                
                // Delete from database (when enabled)
                ThesisService service = new ThesisService();
                service.delete(thesis);
            }
        });
    }
}