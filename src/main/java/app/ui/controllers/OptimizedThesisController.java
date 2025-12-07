package app.ui.controllers;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import java.util.concurrent.*;
import app.entities.Thesis;
import app.services.OptimizedThesisService;
import app.services.SearchResult;
import app.services.ThesisSearchFilter;

/**
 * Example of optimized controller using server-side search
 * Handles millions of records efficiently
 */
public class OptimizedThesisController {

    @FXML private TextField searchField;
    @FXML private TableView<Thesis> tableView;
    @FXML private Label pageInfoLabel;
    @FXML private Label totalRecordsLabel;
    @FXML private ComboBox<String> recordsPerPageCombo;
    @FXML private Button prevPageBtn;
    @FXML private Button nextPageBtn;
    
    private OptimizedThesisService thesisService;
    private ObservableList<Thesis> currentPageData;
    private ThesisSearchFilter filters;
    
    private int currentPage = 0;
    private int recordsPerPage = 25;
    private long totalRecords = 0;
    
    // Debouncing for search (prevents query on every keystroke)
    private ScheduledExecutorService searchScheduler = Executors.newSingleThreadScheduledExecutor();
    private ScheduledFuture<?> searchTask;
    private static final int SEARCH_DELAY_MS = 300; // Wait 300ms after typing stops
    
    public void initialize() {
        thesisService = new OptimizedThesisService();
        filters = new ThesisSearchFilter();
        currentPageData = FXCollections.observableArrayList();
        tableView.setItems(currentPageData);
        
        setupSearch();
        setupPagination();
        loadData();
    }
    
    /**
     * Debounced search - only queries after user stops typing
     */
    private void setupSearch() {
        searchField.textProperty().addListener((observable, oldValue, newValue) -> {
            // Cancel previous search task
            if (searchTask != null && !searchTask.isDone()) {
                searchTask.cancel(false);
            }
            
            // Schedule new search task
            searchTask = searchScheduler.schedule(() -> {
                Platform.runLater(() -> {
                    currentPage = 0; // Reset to first page
                    loadData();
                });
            }, SEARCH_DELAY_MS, TimeUnit.MILLISECONDS);
        });
    }
    
    private void setupPagination() {
        recordsPerPageCombo.getItems().addAll("10", "25", "50", "100");
        recordsPerPageCombo.setValue("25");
        recordsPerPageCombo.setOnAction(e -> {
            recordsPerPage = Integer.parseInt(recordsPerPageCombo.getValue());
            currentPage = 0;
            loadData();
        });
        
        prevPageBtn.setOnAction(e -> {
            if (currentPage > 0) {
                currentPage--;
                loadData();
            }
        });
        
        nextPageBtn.setOnAction(e -> {
            int totalPages = (int) Math.ceil((double) totalRecords / recordsPerPage);
            if (currentPage < totalPages - 1) {
                currentPage++;
                loadData();
            }
        });
    }
    
    /**
     * Load data with server-side pagination and search
     * ONLY loads the current page - not all records!
     */
    private void loadData() {
        String searchKeyword = searchField.getText();
        
        // Perform async to avoid UI freeze
        CompletableFuture.supplyAsync(() -> {
            return thesisService.searchPaginated(
                currentPage, 
                recordsPerPage, 
                searchKeyword, 
                filters
            );
        }).thenAccept(result -> {
            Platform.runLater(() -> {
                updateTable(result);
            });
        }).exceptionally(ex -> {
            Platform.runLater(() -> {
                showError("Search failed: " + ex.getMessage());
            });
            return null;
        });
    }
    
    /**
     * Update table with search results
     */
    private void updateTable(SearchResult<Thesis> result) {
        currentPageData.setAll(result.getResults());
        totalRecords = result.getTotalCount();
        
        // Update UI labels
        int totalPages = result.getTotalPages();
        pageInfoLabel.setText(String.format("Page %d of %d", currentPage + 1, totalPages));
        totalRecordsLabel.setText(String.format("Total: %,d records", totalRecords));
        
        // Enable/disable navigation buttons
        prevPageBtn.setDisable(!result.hasPrevious());
        nextPageBtn.setDisable(!result.hasNext());
    }
    
    /**
     * Apply additional filters
     */
    public void applyFilter(String examiner, String degree, Boolean requirementMet) {
        filters.setExaminer(examiner);
        filters.setDegree(degree);
        filters.setRequirementMet(requirementMet);
        currentPage = 0;
        loadData();
    }
    
    /**
     * Clear all filters
     */
    public void clearFilters() {
        filters = new ThesisSearchFilter();
        searchField.clear();
        currentPage = 0;
        loadData();
    }
    
    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Error");
        alert.setContentText(message);
        alert.showAndWait();
    }
    
    /**
     * Cleanup resources
     */
    public void shutdown() {
        searchScheduler.shutdown();
    }
}
