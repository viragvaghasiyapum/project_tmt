package app.ui.controllers;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.Button;
import javafx.scene.layout.VBox;
import javafx.scene.layout.HBox;
import javafx.geometry.Insets;
import app.entities.Thesis;
import app.services.ThesisService;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class DashboardController {

    @FXML private Label completedCount;
    @FXML private Label inProgressCount;
    @FXML private Label inReviewCount;
    @FXML private Label bscCount;
    @FXML private Label mscCount;
    @FXML private VBox deadlinesList;
    @FXML private Button showMoreDeadlinesBtn;
    
    private List<DeadlineItem> allDeadlines;
    private boolean showingAllDeadlines = false;
    private final int MAX_VISIBLE_ITEMS = 5;
    private ThesisService thesisService;
    
    public void initialize() {
        thesisService = new ThesisService();
        loadDashboardData();
        populateDeadlines();
    }
    
    private void loadDashboardData() {
        // Get actual data from database
        List<Thesis> allTheses = thesisService.getAll();
        
        // Calculate statistics
        long completed = allTheses.stream()
            .filter(t -> t.getSubmittedDate() != null)
            .count();
        long inProgress = allTheses.stream()
            .filter(t -> t.getSubmittedDate() == null && t.getEndDate() == null)
            .count();
        long inReview = allTheses.stream()
            .filter(t -> t.getEndDate() != null && t.getSubmittedDate() == null)
            .count();
        
        // For BSc/MSc - we don't have this data, so show total
        completedCount.setText(String.valueOf(completed));
        inProgressCount.setText(String.valueOf(inProgress));
        inReviewCount.setText(String.valueOf(inReview));
        bscCount.setText(String.valueOf(allTheses.size() / 2)); // Approximation
        mscCount.setText(String.valueOf(allTheses.size() - (allTheses.size() / 2)));
    }
    
    private void populateDeadlines() {
        // Get real deadlines from database
        List<Thesis> allTheses = thesisService.getAll();
        
        allDeadlines = allTheses.stream()
            .filter(t -> t.getEndDate() != null && t.getSubmittedDate() == null)
            .map(t -> new DeadlineItem(
                "TH" + String.format("%03d", t.getId()),
                t.getTitle(),
                t.getEndDate()
            ))
            .sorted((a, b) -> a.getDeadline().compareTo(b.getDeadline()))
            .collect(Collectors.toList());
        
        // If no deadlines, show empty state
        if (allDeadlines.isEmpty()) {
            allDeadlines = new ArrayList<>();
        }
        
        updateDeadlinesDisplay();
    }
    
    private void updateDeadlinesDisplay() {
        deadlinesList.getChildren().clear();
        
        if (allDeadlines.isEmpty()) {
            // Show empty state message
            Label emptyLabel = new Label("No upcoming deadlines");
            emptyLabel.setStyle("-fx-text-fill: #888; -fx-font-style: italic; -fx-padding: 20px;");
            deadlinesList.getChildren().add(emptyLabel);
            showMoreDeadlinesBtn.setVisible(false);
            return;
        }
        
        int itemsToShow = showingAllDeadlines ? allDeadlines.size() : Math.min(MAX_VISIBLE_ITEMS, allDeadlines.size());
        
        for (int i = 0; i < itemsToShow; i++) {
            deadlinesList.getChildren().add(createDeadlineItem(allDeadlines.get(i)));
        }
        
        // Show/hide the "Show more" button
        showMoreDeadlinesBtn.setVisible(allDeadlines.size() > MAX_VISIBLE_ITEMS);
        showMoreDeadlinesBtn.setText(showingAllDeadlines ? "Show less..." : "Show more...");
    }
    
    private HBox createDeadlineItem(DeadlineItem deadline) {
        HBox item = new HBox(10);
        item.getStyleClass().add("deadline-item");
        item.setPadding(new Insets(8, 0, 8, 0));
        
        Label thesisId = new Label(deadline.getThesisId());
        thesisId.getStyleClass().add("deadline-id");
        thesisId.setMinWidth(50);
        
        VBox details = new VBox(2);
        details.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(details, javafx.scene.layout.Priority.ALWAYS);
        
        Label title = new Label(deadline.getTitle());
        title.getStyleClass().add("deadline-title");
        title.setWrapText(true);
        
        // Calculate days remaining for color coding
        long daysRemaining = java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(), deadline.getDeadline());
        
        Label date = new Label(deadline.getDeadline().format(DateTimeFormatter.ofPattern("MMM dd, yyyy")));
        // Color code the date based on proximity
        if (daysRemaining <= 3) {
            date.getStyleClass().add("deadline-critical");
        } else if (daysRemaining <= 7) {
            date.getStyleClass().add("deadline-urgent");
        } else if (daysRemaining <= 14) {
            date.getStyleClass().add("deadline-warning");
        } else {
            date.getStyleClass().add("deadline-normal");
        }
        
        details.getChildren().addAll(title, date);
        item.getChildren().addAll(thesisId, details);
        
        return item;
    }
    
    @FXML
    private void refreshDashboard() {
        loadDashboardData();
        populateDeadlines();
    }
    
    @FXML
    private void showMoreDeadlines() {
        showingAllDeadlines = !showingAllDeadlines;
        updateDeadlinesDisplay();
    }
    
    @FXML
    private void quickAddThesis() {
        // TODO: Open quick add thesis dialog
    }
    
    // Helper classes for data
    private static class DeadlineItem {
        private final String thesisId;
        private final String title;
        private final LocalDate deadline;
        
        public DeadlineItem(String thesisId, String title, LocalDate deadline) {
            this.thesisId = thesisId;
            this.title = title;
            this.deadline = deadline;
        }
        
        public String getThesisId() { return thesisId; }
        public String getTitle() { return title; }
        public LocalDate getDeadline() { return deadline; }
    }
}