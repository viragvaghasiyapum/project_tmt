package app.ui.controllers;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.ScrollEvent;
import javafx.scene.layout.VBox;
import javafx.scene.layout.HBox;
import javafx.geometry.Insets;
import app.entities.Thesis;
import app.services.ThesisService;
import app.services.CsvImportExportService;
import app.services.DesktopNotificationService;
import app.services.ConfigService;
import app.ui.FontSizeManager;
import app.ui.SvgIcon;
import app.utils.I18nManager;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import java.io.File;
import java.io.IOException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

public class DashboardController {

    private static DashboardController instance;
    
    @FXML private Label completedCount;
    @FXML private Label activeCount;
    @FXML private Label underReviewCount;
    @FXML private VBox deadlinesList;
    @FXML private SvgIcon deadlineArrowIcon;
    @FXML private VBox overdueList;
    @FXML private SvgIcon overdueArrowIcon;
    @FXML private VBox upcomingStartsList;
    @FXML private SvgIcon upcomingStartsArrowIcon;
    @FXML private Label pendingRegistrationCount;
    @FXML private Label pendingSubmissionCount;
    @FXML private Label pendingDeadlineCount;
    
    // Reference to main controller for navigation
    private MainController mainController;
    
    private List<DeadlineItem> allDeadlines;
    private List<DeadlineItem> allOverdue;
    private List<StartItem> allUpcomingStarts;
    private final int MAX_VISIBLE_ITEMS = 3;
    private ThesisService thesisService;
    private CsvImportExportService csvService;
    private ConfigService configService;
    private I18nManager i18n;
    private volatile boolean dashboardRefreshInProgress = false;
    
    public DashboardController() {
        instance = this;
    }
    
    public static DashboardController getInstance() {
        return instance;
    }
    
    public void setMainController(MainController controller) {
        this.mainController = controller;
    }
    
    public void initialize() {
        thesisService = new ThesisService();
        csvService = new CsvImportExportService();
        configService = new ConfigService();
        i18n = I18nManager.getInstance();

        refreshDashboardAsync();
        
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
    private void updateDeadlinesDisplay() {
        deadlinesList.getChildren().clear();
        
        if (allDeadlines.isEmpty()) {
            // Show empty state message
            Label emptyLabel = new Label(i18n.getString("dashboard.empty.nodeadlines"));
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

    private void updateUpcomingStartsDisplay() {
        upcomingStartsList.getChildren().clear();
        if (allUpcomingStarts.isEmpty()) {
            Label emptyLabel = new Label(i18n.getString("dashboard.empty.nostarts"));
            emptyLabel.setWrapText(true);
            emptyLabel.setStyle("-fx-text-fill: #9ca3af; -fx-font-style: italic; -fx-padding: 20px; -fx-background-color: transparent;");
            upcomingStartsList.getChildren().add(emptyLabel);
            upcomingStartsArrowIcon.getStyleClass().remove("tile-arrow-icon-filled");
            return;
        }

        if (allUpcomingStarts.size() > MAX_VISIBLE_ITEMS) {
            if (!upcomingStartsArrowIcon.getStyleClass().contains("tile-arrow-icon-filled")) {
                upcomingStartsArrowIcon.getStyleClass().add("tile-arrow-icon-filled");
            }
        } else {
            upcomingStartsArrowIcon.getStyleClass().remove("tile-arrow-icon-filled");
        }

        for (StartItem start : allUpcomingStarts) {
            HBox row = new HBox(10);
            row.getStyleClass().add("deadline-item");
            Label studentId = new Label(start.studentId());
            studentId.getStyleClass().add("deadline-id");
            VBox details = new VBox(2);
            HBox.setHgrow(details, javafx.scene.layout.Priority.ALWAYS);
            Label name = new Label(start.studentName());
            name.getStyleClass().add("deadline-title");
            name.setWrapText(true);
            Label date = new Label(start.startDate().format(DateTimeFormatter.ofPattern("MMM dd, yyyy")));
            long daysUntilStart = java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(), start.startDate());
            date.getStyleClass().add(daysUntilStart <= 3 ? "deadline-critical" : "deadline-urgent");
            details.getChildren().addAll(name, date);
            row.getChildren().addAll(studentId, details);
            upcomingStartsList.getChildren().add(row);
        }
    }

    /** Scroll a tile's list without showing a platform scrollbar. */
    @FXML
    private void scrollTileList(ScrollEvent event) {
        if (!(event.getSource() instanceof ScrollPane scrollPane)
                || scrollPane.getContent() == null) {
            return;
        }
        double overflow = scrollPane.getContent().getLayoutBounds().getHeight()
            - scrollPane.getViewportBounds().getHeight();
        if (overflow <= 0) {
            return;
        }
        double oldValue = scrollPane.getVvalue();
        double valueRange = scrollPane.getVmax() - scrollPane.getVmin();
        double newValue = Math.max(scrollPane.getVmin(), Math.min(scrollPane.getVmax(),
            oldValue - event.getDeltaY() * valueRange / overflow));
        if (newValue != oldValue) {
            scrollPane.setVvalue(newValue);
            event.consume();
        }
    }
    
    @FXML
    private void refreshDashboard() {
        refreshDashboardAsync();
    }
    
    /**
     * Public refresh method called when dashboard becomes visible
     */
    public void refresh() {
        refreshDashboardAsync();
    }

    private void refreshDashboardAsync() {
        if (dashboardRefreshInProgress) {
            return;
        }
        dashboardRefreshInProgress = true;

        Thread worker = new Thread(() -> {
            DashboardSnapshot snapshot = fetchDashboardSnapshot();

            javafx.application.Platform.runLater(() -> {
                try {
                    applyDashboardSnapshot(snapshot);
                } finally {
                    dashboardRefreshInProgress = false;
                }
            });
        }, "dashboard-refresh");
        worker.setDaemon(true);
        worker.start();
    }

    private DashboardSnapshot fetchDashboardSnapshot() {
        DashboardSnapshot snapshot = new DashboardSnapshot();
        try {
            long[] stats = thesisService.getDashboardStats();
            snapshot.active = stats[0];
            snapshot.underReview = stats[1];
            snapshot.completed = stats[2];
            snapshot.upcomingTheses = thesisService.getUpcomingDeadlines();
            snapshot.overdueTheses = thesisService.getOverdueTheses();
            LocalDate today = LocalDate.now();
            snapshot.upcomingStarts = thesisService.getUpcomingRegistrationStarts(today, today.plusDays(7));

            int reminderDays = Integer.parseInt(configService.getValue("general", "deadline_reminder_days", "7"));
            LocalDate checkDate = LocalDate.now().plusDays(reminderDays);

            snapshot.pendingDeadlineCount = thesisService.countThesesNeedingDeadlineEmail(checkDate);
            snapshot.pendingRegistrationCount = thesisService.countThesesNeedingRegistrationEmail();
            snapshot.pendingSubmissionCount = thesisService.countThesesNeedingSubmissionEmail();
        } catch (Exception e) {
            // Keep defaults from snapshot (zeros/empty lists)
        }

        return snapshot;
    }

    private void applyDashboardSnapshot(DashboardSnapshot snapshot) {
        activeCount.setText(String.valueOf(snapshot.active));
        underReviewCount.setText(String.valueOf(snapshot.underReview));
        completedCount.setText(String.valueOf(snapshot.completed));

        allDeadlines = snapshot.upcomingTheses.stream()
            .map(t -> new DeadlineItem(String.valueOf(t.getId()), t.getTitle(), t.getEffectiveDeadline()))
            .collect(Collectors.toList());
        updateDeadlinesDisplay();

        allOverdue = snapshot.overdueTheses.stream()
            .map(t -> new DeadlineItem(String.valueOf(t.getId()), t.getTitle(), t.getEffectiveDeadline()))
            .collect(Collectors.toList());
        updateOverdueDisplay();

        allUpcomingStarts = snapshot.upcomingStarts.stream()
            .map(t -> new StartItem(
                t.getStudentId(),
                ((t.getName() == null ? "" : t.getName()) + " " +
                    (t.getSurname() == null ? "" : t.getSurname())).trim(),
                t.getStartDate()))
            .collect(Collectors.toList());
        updateUpcomingStartsDisplay();

        pendingRegistrationCount.setText(String.valueOf(snapshot.pendingRegistrationCount));
        pendingSubmissionCount.setText(String.valueOf(snapshot.pendingSubmissionCount));
        pendingDeadlineCount.setText(String.valueOf(snapshot.pendingDeadlineCount));
    }

    private static class DashboardSnapshot {
        long active = 0;
        long underReview = 0;
        long completed = 0;
        List<Thesis> upcomingTheses = List.of();
        List<Thesis> overdueTheses = List.of();
        List<Thesis> upcomingStarts = List.of();
        long pendingRegistrationCount = 0;
        long pendingSubmissionCount = 0;
        long pendingDeadlineCount = 0;
    }
    
    // ========================
    // Tile Click Handlers
    // ========================
    
    @FXML
    private void onCompletedTileClick(MouseEvent event) {
        if (mainController != null) {
            mainController.showThesisGridWithStatusFilter("completed");
        }
    }

    @FXML
    private void onActiveTileClick(MouseEvent event) {
        if (mainController != null) {
            mainController.showThesisGridWithStatusFilter("active");
        }
    }

    @FXML
    private void onUnderReviewTileClick(MouseEvent event) {
        if (mainController != null) {
            mainController.showThesisGridWithStatusFilter("under_review");
        }
    }
    
    @FXML
    private void onRegistrationEmailClick(MouseEvent event) {
        if (mainController != null) {
            mainController.showThesisGridWithEmailFilter("registration");
        }
    }
    
    @FXML
    private void onSubmissionEmailClick(MouseEvent event) {
        if (mainController != null) {
            mainController.showThesisGridWithEmailFilter("submission");
        }
    }
    
    @FXML
    private void onDeadlineEmailClick(MouseEvent event) {
        if (mainController != null) {
            mainController.showThesisGridWithEmailFilter("deadline");
        }
    }
    
    @FXML
    private void onDeadlineTileClick(MouseEvent event) {
        if (mainController != null) {
            mainController.showThesisGridWithDeadlineFilter("upcoming");
        }
    }
    
    @FXML
    private void onOverdueTileClick(MouseEvent event) {
        if (mainController != null) {
            mainController.showThesisGridWithDeadlineFilter("overdue");
        }
    }

    @FXML
    private void onUpcomingStartsTileClick(MouseEvent event) {
        if (mainController != null) {
            mainController.showThesisGridWithUpcomingStartFilter();
        }
    }
    
    @FXML
    private void onViewAnyPendingClick(MouseEvent event) {
        if (mainController != null) {
            mainController.showThesisGridWithEmailFilter("any_pending");
        }
    }
    private void updateOverdueDisplay() {
        overdueList.getChildren().clear();
        
        if (allOverdue.isEmpty()) {
            // Show empty state message
            Label emptyLabel = new Label(i18n.getString("dashboard.empty.nooverdue"));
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
                              " (" + daysOverdue +  i18n.getString("dashboard.overdue.days") + ")");
        date.getStyleClass().add("overdue-date");
        
        details.getChildren().addAll(title, date);
        row.getChildren().addAll(thesisId, details);
        
        return row;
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
        chooser.setTitle(i18n.getString("dashboard.export.chooser.title"));
        chooser.getExtensionFilters().add(
            new FileChooser.ExtensionFilter(i18n.getString("importexport.chooser.csv.description"), "*.csv")
        );
        chooser.setInitialFileName("thesis_export_" + filenameSuffix + "_" + 
                                   LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd")) + ".csv");
        
        Stage stage = (Stage) completedCount.getScene().getWindow();
        File file = chooser.showSaveDialog(stage);
        
        if (file != null) {
            // Show notification that export started
            DesktopNotificationService.getInstance().notifyImportExport(
                i18n.getString("dashboard.export.notification.title"), 
                i18n.getString("dashboard.export.notification.status.info"), 
                i18n.getString("dashboard.export.notification.exporting"));
            
            // Run export in background thread
            new Thread(() -> {
                try {
                    // Convert LocalDate to Instant
                    Instant fromInstant = fromDate.atStartOfDay(ZoneId.systemDefault()).toInstant();
                    Instant toInstant = toDate.atTime(23, 59, 59).atZone(ZoneId.systemDefault()).toInstant();
                    
                    csvService.exportCombinedToCSV(file, fromInstant, toInstant);
                    
                    javafx.application.Platform.runLater(() -> {
                        DesktopNotificationService.getInstance().notifyImportExport(
                            i18n.getString("dashboard.export.notification.title"), 
                            i18n.getString("dashboard.export.notification.status.success"), 
                            i18n.getString("dashboard.export.notification.success", fromDate, toDate, file.getName()));
                    });
                } catch (IOException e) {
                    javafx.application.Platform.runLater(() -> {
                        DesktopNotificationService.getInstance().notifyImportExport(
                            i18n.getString("dashboard.export.notification.title"), 
                            i18n.getString("dashboard.export.notification.status.failed"), 
                            i18n.getString("dashboard.export.notification.failed", e.getMessage()));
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

    private record StartItem(String studentId, String studentName, LocalDate startDate) {
    }
}
