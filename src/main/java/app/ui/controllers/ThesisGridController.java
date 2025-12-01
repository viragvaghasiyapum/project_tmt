package app.ui.controllers;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.Node;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.layout.Priority;
import javafx.geometry.Insets;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.beans.binding.Bindings;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.stage.Stage;
import javafx.stage.Modality;
import javafx.scene.Scene;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;
import java.util.function.Predicate;
import java.util.Optional;

import app.entities.ThesisRecord;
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
    @FXML private TableView<ThesisRecord> tableView;
    @FXML private TableColumn<ThesisRecord, String> colThesisId;
    @FXML private TableColumn<ThesisRecord, String> colStudent;
    @FXML private TableColumn<ThesisRecord, String> colStudentId;
    @FXML private TableColumn<ThesisRecord, String> colTopic;
    @FXML private TableColumn<ThesisRecord, String> colSupervisor;
    @FXML private TableColumn<ThesisRecord, String> colExaminer;
    @FXML private TableColumn<ThesisRecord, LocalDate> colStartDate;
    @FXML private TableColumn<ThesisRecord, LocalDate> colDeadline;
    @FXML private TableColumn<ThesisRecord, String> colStatus;
    @FXML private TableColumn<ThesisRecord, String> colProgress;
    @FXML private TableColumn<ThesisRecord, String> colGrade;
    @FXML private TableColumn<ThesisRecord, Void> colActions;
    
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
    private ObservableList<ThesisRecord> allData;
    private FilteredList<ThesisRecord> filteredData;
    private SortedList<ThesisRecord> sortedData;
    private ObservableList<ThesisRecord> currentPageData;
    
    private Map<ThesisRecord, CheckBox> rowCheckBoxes = new HashMap<>();
    private Map<String, Predicate<ThesisRecord>> activeFilters = new HashMap<>();
    
    // Pagination State
    private int currentPage = 0;
    private int recordsPerPage = 25;
    private int totalPages = 0;
    
    // Column Visibility
    private Map<String, BooleanProperty> columnVisibility = new HashMap<>();
    
    public void initialize() {
        initializeData();
        setupTable();
        setupSearch();
        setupPagination();
        setupColumnVisibility();
        setupStickyColumn();
        loadSampleData();
        updateDisplay();
    }
    
    private void initializeData() {
        allData = FXCollections.observableArrayList();
        filteredData = new FilteredList<>(allData);
        sortedData = new SortedList<>(filteredData);
        currentPageData = FXCollections.observableArrayList();
        
        tableView.setItems(currentPageData);
        sortedData.comparatorProperty().bind(tableView.comparatorProperty());
    }
    
    private void setupTable() {
        // Configure columns
        colThesisId.setCellValueFactory(cellData -> 
            new javafx.beans.property.SimpleStringProperty("TH" + String.format("%03d", 
                Math.abs(cellData.getValue().hashCode() % 1000))));
        colStudent.setCellValueFactory(new PropertyValueFactory<>("studentName"));
        colStudentId.setCellValueFactory(new PropertyValueFactory<>("studentId"));
        colTopic.setCellValueFactory(new PropertyValueFactory<>("topic"));
        colSupervisor.setCellValueFactory(cellData -> 
            new javafx.beans.property.SimpleStringProperty("Dr. " + 
                Arrays.asList("Smith", "Johnson", "Williams", "Brown", "Jones", "Garcia").get(
                    Math.abs(cellData.getValue().hashCode() % 6))));
        colExaminer.setCellValueFactory(cellData -> 
            new javafx.beans.property.SimpleStringProperty("Prof. " + 
                Arrays.asList("Davis", "Miller", "Wilson", "Moore", "Taylor", "Anderson").get(
                    Math.abs(cellData.getValue().hashCode() % 6))));
        colStartDate.setCellValueFactory(new PropertyValueFactory<>("startDate"));
        colDeadline.setCellValueFactory(cellData -> {
            LocalDate startDate = cellData.getValue().getStartDate();
            return new javafx.beans.property.SimpleObjectProperty<>(startDate != null ? startDate.plusMonths(6) : null);
        });
        colStatus.setCellValueFactory(cellData -> 
            new javafx.beans.property.SimpleStringProperty(
                Arrays.asList("In Progress", "Completed", "Under Review", "Approved", "Rejected").get(
                    Math.abs(cellData.getValue().hashCode() % 5))));
        colProgress.setCellValueFactory(cellData -> 
            new javafx.beans.property.SimpleStringProperty((Math.abs(cellData.getValue().hashCode() % 100) + 1) + "%"));
        colGrade.setCellValueFactory(cellData -> 
            new javafx.beans.property.SimpleStringProperty(
                Math.random() > 0.3 ? Arrays.asList("A", "B+", "B", "C+", "C").get(
                    Math.abs(cellData.getValue().hashCode() % 5)) : "-"));
        
        // Format date columns
        setupDateColumn(colStartDate);
        setupDateColumn(colDeadline);
        
        // Setup actions column
        setupActionsColumn();
        
        // Setup status column with styling
        setupStatusColumn();
    }
    
    private void setupDateColumn(TableColumn<ThesisRecord, LocalDate> column) {
        column.setCellFactory(col -> new TableCell<ThesisRecord, LocalDate>() {
            @Override
            protected void updateItem(LocalDate date, boolean empty) {
                super.updateItem(date, empty);
                if (empty || date == null) {
                    setText(null);
                } else {
                    setText(date.format(DateTimeFormatter.ofPattern("MMM dd, yyyy")));
                }
            }
        });
    }
    
    private void setupStatusColumn() {
        colStatus.setCellFactory(column -> new TableCell<ThesisRecord, String>() {
            @Override
            protected void updateItem(String status, boolean empty) {
                super.updateItem(status, empty);
                if (empty || status == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(status);
                    String style = switch (status) {
                        case "Completed" -> "-fx-background-color: #d4edda; -fx-text-fill: #155724;";
                        case "In Progress" -> "-fx-background-color: #d1ecf1; -fx-text-fill: #0c5460;";
                        case "Under Review" -> "-fx-background-color: #fff3cd; -fx-text-fill: #856404;";
                        case "Approved" -> "-fx-background-color: #d4edda; -fx-text-fill: #155724;";
                        case "Rejected" -> "-fx-background-color: #f8d7da; -fx-text-fill: #721c24;";
                        default -> "";
                    };
                    setStyle(style + " -fx-background-radius: 12; -fx-padding: 4 8 4 8;");
                }
            }
        });
    }
    
    private void setupActionsColumn() {
        colActions.setCellFactory(column -> new TableCell<ThesisRecord, Void>() {
            private final Button editBtn = new Button("✏️");
            private final Button deleteBtn = new Button("🗑️");
            private final HBox buttons = new HBox(5, editBtn, deleteBtn);
            
            {
                editBtn.setStyle("-fx-background-color: #007bff; -fx-text-fill: white; -fx-font-size: 10px; -fx-padding: 2 6 2 6;");
                deleteBtn.setStyle("-fx-background-color: #dc3545; -fx-text-fill: white; -fx-font-size: 10px; -fx-padding: 2 6 2 6;");
                
                editBtn.setOnAction(e -> {
                    ThesisRecord thesis = getTableView().getItems().get(getIndex());
                    editThesis(thesis);
                });
                
                deleteBtn.setOnAction(e -> {
                    ThesisRecord thesis = getTableView().getItems().get(getIndex());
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
    
    private Predicate<ThesisRecord> createSearchPredicate(String searchText) {
        String lowerSearchText = searchText.toLowerCase();
        return thesis -> {
            return thesis.getStudentName().toLowerCase().contains(lowerSearchText) ||
                   thesis.getStudentId().toLowerCase().contains(lowerSearchText) ||
                   thesis.getTopic().toLowerCase().contains(lowerSearchText) ||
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
        for (TableColumn<ThesisRecord, ?> column : tableView.getColumns()) {
            columnVisibility.put(column.getText(), new SimpleBooleanProperty(true));
            column.visibleProperty().bind(columnVisibility.get(column.getText()));
        }
    }
    
    private void setupStickyColumn() {
        // Bind sticky scroll to table scroll
        tableView.skinProperty().addListener((obs, oldSkin, newSkin) -> {
            if (newSkin != null) {
                ScrollBar vScrollBar = getTableViewScrollBar(tableView, "vertical");
                if (vScrollBar != null) {
                    vScrollBar.valueProperty().addListener((obs2, oldVal, newVal) -> {
                        stickyScrollPane.setVvalue(newVal.doubleValue());
                    });
                }
            }
        });
        
        // Setup select all functionality
        selectAllCheckbox.getStyleClass().add("grid-checkbox");
        selectAllCheckbox.setOnAction(e -> toggleSelectAll());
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
    
    private void loadSampleData() {
        // Database disabled - using sample data directly
        ThesisService thesisService = new ThesisService();
        List<ThesisRecord> records = thesisService.getAll();
        allData.addAll(records);
        System.out.println("✅ Loaded " + records.size() + " sample records");
    }

    

    
    private void updateDisplay() {
        applyFilters();
        updatePagination();
        updateStickyColumn();
        updateBulkActionsState();
        updateLabels();
    }
    
    private void applyFilters() {
        Predicate<ThesisRecord> combinedPredicate = activeFilters.values().stream()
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
        
        for (ThesisRecord record : currentPageData) {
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
            for (Map.Entry<String, Predicate<ThesisRecord>> entry : activeFilters.entrySet()) {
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
        System.out.println("Show filters popup");
    }
    
    @FXML private void showViewOptions() {
        // TODO: Implement view options popup
        System.out.println("Show view options popup");
    }
    
    @FXML private void addNewThesis() {
        System.out.println("Add new thesis");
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
        List<ThesisRecord> selectedItems = getSelectedItems();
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
        List<ThesisRecord> selectedItems = getSelectedItems();
        System.out.println("Export " + selectedItems.size() + " selected items");
    }
    
    @FXML private void markSelectedCompleted() {
        List<ThesisRecord> selectedItems = getSelectedItems();
        System.out.println("Mark " + selectedItems.size() + " items as completed");
    }
    
    @FXML private void clearAllFilters() {
        activeFilters.clear();
        searchField.clear();
        applyFilters();
    }
    
    private List<ThesisRecord> getSelectedItems() {
        return rowCheckBoxes.entrySet().stream()
            .filter(entry -> entry.getValue().isSelected())
            .map(Map.Entry::getKey)
            .collect(Collectors.toList());
    }
    
    private void editThesis(ThesisRecord thesis) {
        Optional<ThesisRecord> result = AddEditThesisDialog.showEditDialog(thesis);
        result.ifPresent(updatedThesis -> {
            // Refresh table view
            tableView.refresh();
            updateDisplay();
            System.out.println("✓ Thesis updated: " + updatedThesis.getTopic());
            
            // Update in database (when enabled)
            ThesisService service = new ThesisService();
            service.save(updatedThesis);
        });
    }
    
    private void deleteThesis(ThesisRecord thesis) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Delete Thesis");
        alert.setHeaderText("Delete thesis record?");
        alert.setContentText("Are you sure you want to delete '" + thesis.getTopic() + "'?");
        
        alert.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                allData.remove(thesis);
                updateDisplay();
                System.out.println("✓ Thesis deleted: " + thesis.getTopic());
                
                // Delete from database (when enabled)
                ThesisService service = new ThesisService();
                service.delete(thesis);
            }
        });
    }
}