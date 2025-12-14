package app.ui.controllers;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.Button;
import javafx.scene.layout.VBox;
import javafx.scene.layout.HBox;
import javafx.geometry.Insets;
import app.entities.Thesis;
import app.services.ThesisService;
import app.services.EmailSchedulerService;
import app.services.CsvImportExportService;
import app.services.DesktopNotificationService;
import app.ui.FontSizeManager;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import java.io.File;
import java.io.IOException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class DashboardController {

    @FXML private Label completedCount;
    @FXML private Label inProgressCount;
    @FXML private Label inReviewCount;
    @FXML private VBox deadlinesList;
    @FXML private Label deadlineArrowIcon;
    @FXML private VBox overdueList;
    @FXML private Label overdueArrowIcon;
    @FXML private Label nextExecutionLabel;
    @FXML private Label pendingRegistrationCount;
    @FXML private Label pendingSubmissionCount;
    @FXML private Label pendingDeadlineCount;
    
    private List<DeadlineItem> allDeadlines;
    private List<DeadlineItem> allOverdue;
    private final int MAX_VISIBLE_ITEMS = 3;
    private ThesisService thesisService;
    private EmailSchedulerService schedulerService;
    private CsvImportExportService csvService;
    
    public void initialize() {
        thesisService = new ThesisService();
        schedulerService = EmailSchedulerService.getInstance();
        csvService = new CsvImportExportService();
        loadDashboardData();
        populateDeadlines();
        populateOverdue();
        loadSchedulerInfo();
        
        // Apply font sizes
        javafx.application.Platform.runLater(() -> {
            try {
                javafx.scene.Parent root = completedCount.getScene().getRoot();
                FontSizeManager.getInstance().applyFontSizes(root);
            } catch (Exception e) {
                // Scene might not be ready yet, ignore
            }
        });
    }
    
    
    private void loadDashboardData() {
        // Get statistics using optimized query (no full entity loading)
        long[] stats = thesisService.getDashboardStats();
        long completed = stats[0];
        long inProgress = stats[1];
        long inReview = stats[2];
        
        // Update UI
        completedCount.setText(String.valueOf(completed));
        inProgressCount.setText(String.valueOf(inProgress));
        inReviewCount.setText(String.valueOf(inReview));
    }
    
    private void populateDeadlines() {
        // Get upcoming deadlines using optimized query
        List<Thesis> upcomingTheses = thesisService.getUpcomingDeadlines();
        
        allDeadlines = upcomingTheses.stream()
            .map(t -> new DeadlineItem(
                String.valueOf(t.getId()),
                t.getTitle(),
                t.getEndDate()
            ))
            .collect(Collectors.toList());
        
        updateDeadlinesDisplay();
    }
    
    private void updateDeadlinesDisplay() {
        deadlinesList.getChildren().clear();
        
        if (allDeadlines.isEmpty()) {
            // Show empty state message
            Label emptyLabel = new Label("No upcoming deadlines");
            emptyLabel.setStyle("-fx-text-fill: #9ca3af; -fx-font-style: italic; -fx-padding: 20px; -fx-background-color: transparent;");
            deadlinesList.getChildren().add(emptyLabel);
            // Remove filled class from arrow when empty
            if (deadlineArrowIcon != null) {
                deadlineArrowIcon.getStyleClass().remove("tile-arrow-icon-filled");
            }
            return;
        }
        
        // Add filled class to arrow only when there's overflow (more items than MAX_VISIBLE_ITEMS)
        boolean hasOverflow = allDeadlines.size() > MAX_VISIBLE_ITEMS;
        if (deadlineArrowIcon != null) {
            if (hasOverflow && !deadlineArrowIcon.getStyleClass().contains("tile-arrow-icon-filled")) {
                deadlineArrowIcon.getStyleClass().add("tile-arrow-icon-filled");
            } else if (!hasOverflow) {
                deadlineArrowIcon.getStyleClass().remove("tile-arrow-icon-filled");
            }
        }
        
        // Show all deadline items
        for (DeadlineItem deadline : allDeadlines) {
            deadlinesList.getChildren().add(createDeadlineItem(deadline));
        }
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
        populateOverdue();
        loadSchedulerInfo();
    }
    
    private void populateOverdue() {
        // Get overdue theses
        List<Thesis> overdueTheses = thesisService.getOverdueTheses();
        
        allOverdue = overdueTheses.stream()
            .map(t -> new DeadlineItem(
                String.valueOf(t.getId()),
                t.getTitle(),
                t.getEndDate()
            ))
            .collect(Collectors.toList());
        
        updateOverdueDisplay();
    }
    
    private void updateOverdueDisplay() {
        overdueList.getChildren().clear();
        
        if (allOverdue.isEmpty()) {
            // Show empty state message
            Label emptyLabel = new Label("No overdue theses 🎉");
            emptyLabel.setStyle("-fx-text-fill: #9ca3af; -fx-font-style: italic; -fx-padding: 20px; -fx-background-color: transparent;");
            overdueList.getChildren().add(emptyLabel);
            // Remove filled class from arrow when empty
            if (overdueArrowIcon != null) {
                overdueArrowIcon.getStyleClass().remove("tile-arrow-icon-filled");
            }
            return;
        }
        
        // Add filled class to arrow only when there's overflow (more items than MAX_VISIBLE_ITEMS)
        boolean hasOverflow = allOverdue.size() > MAX_VISIBLE_ITEMS;
        if (overdueArrowIcon != null) {
            if (hasOverflow && !overdueArrowIcon.getStyleClass().contains("tile-arrow-icon-filled")) {
                overdueArrowIcon.getStyleClass().add("tile-arrow-icon-filled");
            } else if (!hasOverflow) {
                overdueArrowIcon.getStyleClass().remove("tile-arrow-icon-filled");
            }
        }
        
        // Show all overdue items
        for (DeadlineItem item : allOverdue) {
            overdueList.getChildren().add(createOverdueItem(item));
        }
    }
    
    private HBox createOverdueItem(DeadlineItem item) {
        HBox row = new HBox(10);
        row.getStyleClass().add("overdue-item");
        row.setPadding(new Insets(8, 0, 8, 0));
        
        Label thesisId = new Label(item.getThesisId());
        thesisId.getStyleClass().add("overdue-id");
        thesisId.setMinWidth(50);
        
        VBox details = new VBox(2);
        details.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(details, javafx.scene.layout.Priority.ALWAYS);
        
        Label title = new Label(item.getTitle());
        title.getStyleClass().add("overdue-title");
        title.setWrapText(true);
        
        // Calculate days overdue
        long daysOverdue = java.time.temporal.ChronoUnit.DAYS.between(item.getDeadline(), LocalDate.now());
        
        Label date = new Label(item.getDeadline().format(DateTimeFormatter.ofPattern("MMM dd, yyyy")) + 
                              " (" + daysOverdue + " days overdue)");
        date.getStyleClass().add("overdue-date");
        
        details.getChildren().addAll(title, date);
        row.getChildren().addAll(thesisId, details);
        
        return row;
    }
    
    private void loadSchedulerInfo() {
        try {
            // Get next execution time
            String nextExecution = schedulerService.getNextExecutionTime();
            nextExecutionLabel.setText(nextExecution);
            
            // Get pending email counts
            Map<String, Integer> counts = schedulerService.getPendingEmailCounts();
            pendingRegistrationCount.setText(String.valueOf(counts.get("registration")));
            pendingSubmissionCount.setText(String.valueOf(counts.get("submission")));
            pendingDeadlineCount.setText(String.valueOf(counts.get("deadline")));
        } catch (Exception e) {
            // Fallback to placeholder if error occurs
            nextExecutionLabel.setText("Not configured");
            pendingRegistrationCount.setText("0");
            pendingSubmissionCount.setText("0");
            pendingDeadlineCount.setText("0");
        }
    }
    
    @FXML
    private void exportToday() {
        LocalDate today = LocalDate.now();
        performQuickExport(today, today, "today");
    }
    
    @FXML
    private void exportThisWeek() {
        LocalDate today = LocalDate.now();
        LocalDate weekStart = today.minusDays(6); // Last 7 days including today
        performQuickExport(weekStart, today, "this_week");
    }
    
    @FXML
    private void exportThisMonth() {
        LocalDate today = LocalDate.now();
        LocalDate monthStart = today.withDayOfMonth(1);
        performQuickExport(monthStart, today, "this_month");
    }
    
    private void performQuickExport(LocalDate fromDate, LocalDate toDate, String filenameSuffix) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Quick Export to CSV");
        chooser.getExtensionFilters().add(
            new FileChooser.ExtensionFilter("CSV Files", "*.csv")
        );
        chooser.setInitialFileName("thesis_export_" + filenameSuffix + "_" + 
                                   LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd")) + ".csv");
        
        Stage stage = (Stage) completedCount.getScene().getWindow();
        File file = chooser.showSaveDialog(stage);
        
        if (file != null) {
            // Show notification that export started
            DesktopNotificationService.getInstance().notifyImportExport(
                "Export", "info", "Exporting data...");
            
            // Run export in background thread
            new Thread(() -> {
                try {
                    // Convert LocalDate to Instant
                    Instant fromInstant = fromDate.atStartOfDay(ZoneId.systemDefault()).toInstant();
                    Instant toInstant = toDate.atTime(23, 59, 59).atZone(ZoneId.systemDefault()).toInstant();
                    
                    csvService.exportCombinedToCSV(file, fromInstant, toInstant);
                    
                    javafx.application.Platform.runLater(() -> {
                        DesktopNotificationService.getInstance().notifyImportExport(
                            "Export", "successful", 
                            "Data exported (" + fromDate + " to " + toDate + ") to: " + file.getName());
                    });
                } catch (IOException e) {
                    javafx.application.Platform.runLater(() -> {
                        DesktopNotificationService.getInstance().notifyImportExport(
                            "Export", "failed", "Export failed: " + e.getMessage());
                    });
                }
            }).start();
        }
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