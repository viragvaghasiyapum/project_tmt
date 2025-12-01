package app.ui.controllers;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.Button;
import javafx.scene.layout.VBox;
import javafx.scene.layout.HBox;
import javafx.geometry.Insets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;

public class DashboardController {

    @FXML private Label completedCount;
    @FXML private Label inProgressCount;
    @FXML private Label inReviewCount;
    @FXML private Label bscCount;
    @FXML private Label mscCount;
    @FXML private VBox deadlinesList;
    @FXML private VBox meetingsList;
    @FXML private Button showMoreDeadlinesBtn;
    @FXML private Button showMoreMeetingsBtn;
    
    private List<DeadlineItem> allDeadlines;
    private List<MeetingItem> allMeetings;
    private boolean showingAllDeadlines = false;
    private boolean showingAllMeetings = false;
    private final int MAX_VISIBLE_ITEMS = 5;
    
    public void initialize() {
        loadDashboardData();
        populateDeadlines();
        populateMeetings();
    }
    
    private void loadDashboardData() {
        // In a real application, these would come from the database
        completedCount.setText("12");
        inProgressCount.setText("8");
        inReviewCount.setText("5");
        bscCount.setText("15");
        mscCount.setText("10");
    }
    
    private void populateDeadlines() {
        // Sample deadline data - extended list
        allDeadlines = Arrays.asList(
            new DeadlineItem("TH001", "AI in Healthcare Analysis", LocalDate.now().plusDays(3)),
            new DeadlineItem("TH003", "Sustainable Energy Systems", LocalDate.now().plusDays(7)),
            new DeadlineItem("TH007", "Blockchain Security Framework", LocalDate.now().plusDays(12)),
            new DeadlineItem("TH012", "IoT Network Optimization", LocalDate.now().plusDays(18)),
            new DeadlineItem("TH015", "Machine Learning Algorithms", LocalDate.now().plusDays(25)),
            new DeadlineItem("TH020", "Cloud Computing Architecture", LocalDate.now().plusDays(30)),
            new DeadlineItem("TH023", "Data Mining Techniques", LocalDate.now().plusDays(35)),
            new DeadlineItem("TH028", "Mobile App Development", LocalDate.now().plusDays(40))
        );
        
        updateDeadlinesDisplay();
    }
    
    private void populateMeetings() {
        // Sample meeting data - extended list
        allMeetings = Arrays.asList(
            new MeetingItem(LocalDate.now().plusDays(1), 3),
            new MeetingItem(LocalDate.now().plusDays(2), 1),
            new MeetingItem(LocalDate.now().plusDays(5), 2),
            new MeetingItem(LocalDate.now().plusDays(8), 4),
            new MeetingItem(LocalDate.now().plusDays(10), 2),
            new MeetingItem(LocalDate.now().plusDays(12), 1),
            new MeetingItem(LocalDate.now().plusDays(15), 3),
            new MeetingItem(LocalDate.now().plusDays(18), 2)
        );
        
        updateMeetingsDisplay();
    }
    
    private void updateDeadlinesDisplay() {
        deadlinesList.getChildren().clear();
        
        int itemsToShow = showingAllDeadlines ? allDeadlines.size() : Math.min(MAX_VISIBLE_ITEMS, allDeadlines.size());
        
        for (int i = 0; i < itemsToShow; i++) {
            deadlinesList.getChildren().add(createDeadlineItem(allDeadlines.get(i)));
        }
        
        // Show/hide the "Show more" button
        showMoreDeadlinesBtn.setVisible(allDeadlines.size() > MAX_VISIBLE_ITEMS);
        showMoreDeadlinesBtn.setText(showingAllDeadlines ? "Show less..." : "Show more...");
    }
    
    private void updateMeetingsDisplay() {
        meetingsList.getChildren().clear();
        
        int itemsToShow = showingAllMeetings ? allMeetings.size() : Math.min(MAX_VISIBLE_ITEMS, allMeetings.size());
        
        for (int i = 0; i < itemsToShow; i++) {
            meetingsList.getChildren().add(createMeetingItem(allMeetings.get(i)));
        }
        
        // Show/hide the "Show more" button
        showMoreMeetingsBtn.setVisible(allMeetings.size() > MAX_VISIBLE_ITEMS);
        showMoreMeetingsBtn.setText(showingAllMeetings ? "Show less..." : "Show more...");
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
    
    private HBox createMeetingItem(MeetingItem meeting) {
        HBox item = new HBox(10);
        item.getStyleClass().add("meeting-item");
        item.setPadding(new Insets(8, 0, 8, 0));
        
        Label date = new Label(meeting.getDate().format(DateTimeFormatter.ofPattern("MMM dd")));
        date.getStyleClass().add("meeting-date");
        date.setMinWidth(50);
        
        Label dayOfWeek = new Label(meeting.getDate().getDayOfWeek().toString().substring(0, 3));
        dayOfWeek.getStyleClass().add("meeting-day");
        
        Label count = new Label(meeting.getMeetingCount() + " meeting" + (meeting.getMeetingCount() != 1 ? "s" : ""));
        count.getStyleClass().add("meeting-count");
        
        item.getChildren().addAll(date, dayOfWeek, count);
        
        return item;
    }
    
    @FXML
    private void refreshDashboard() {
        loadDashboardData();
        populateDeadlines();
        populateMeetings();
    }
    
    @FXML
    private void showMoreDeadlines() {
        showingAllDeadlines = !showingAllDeadlines;
        updateDeadlinesDisplay();
    }
    
    @FXML
    private void showMoreMeetings() {
        showingAllMeetings = !showingAllMeetings;
        updateMeetingsDisplay();
    }
    
    @FXML
    private void quickAddThesis() {
        // TODO: Open quick add thesis dialog
        System.out.println("Quick add thesis clicked");
    }
    
    @FXML
    private void quickAddStudent() {
        // TODO: Open quick add student dialog
        System.out.println("Quick add student clicked");
    }
    
    @FXML
    private void quickScheduleMeeting() {
        // TODO: Open schedule meeting dialog
        System.out.println("Schedule meeting clicked");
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
    
    private static class MeetingItem {
        private final LocalDate date;
        private final int meetingCount;
        
        public MeetingItem(LocalDate date, int meetingCount) {
            this.date = date;
            this.meetingCount = meetingCount;
        }
        
        public LocalDate getDate() { return date; }
        public int getMeetingCount() { return meetingCount; }
    }
}