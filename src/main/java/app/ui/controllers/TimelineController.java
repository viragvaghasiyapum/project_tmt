package app.ui.controllers;

import app.entities.Meeting;
import app.entities.ThesisRecord;
import app.services.ThesisService;
import app.ui.dialogs.AddEditMeetingDialog;
import javafx.animation.TranslateTransition;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.text.Text;
import javafx.util.Duration;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.*;

public class TimelineController {
    
    @FXML private Label monthYearLabel;
    @FXML private Button prevMonthBtn;
    @FXML private Button nextMonthBtn;
    @FXML private Button todayBtn;
    @FXML private Button addMeetingBtn;
    @FXML private GridPane calendarGrid;
    @FXML private GridPane dayHeaderGrid;
    @FXML private VBox detailsPanel;
    @FXML private HBox detailsHeader;
    @FXML private Label toggleIndicator;
    @FXML private ScrollPane detailsScrollPane;
    @FXML private Label selectedDateLabel;
    @FXML private HBox meetingsListContainer;
    
    private YearMonth currentMonth;
    private LocalDate selectedDate;
    private Map<LocalDate, List<Meeting>> meetingsMap;
    private boolean detailsPanelExpanded = false;
    
    @FXML
    public void initialize() {
        currentMonth = YearMonth.now();
        meetingsMap = new HashMap<>();
        
        // Load sample meetings for demonstration
        loadSampleMeetings();
        
        // Initialize the calendar
        updateCalendar();
    }
    
    private void loadSampleMeetings() {
        // Sample meetings for demonstration
        LocalDate today = LocalDate.now();
        
        Meeting m1 = new Meeting(today, java.time.LocalTime.of(10, 0), "Thesis Proposal Review");
        m1.setDescription("Review initial thesis proposal with supervisor");
        m1.setLocation("Room 301");
        m1.setDurationMinutes(60);
        
        Meeting m2 = new Meeting(today, java.time.LocalTime.of(14, 30), "Research Discussion");
        m2.setDescription("Discuss research methodology and approach");
        m2.setLocation("Library");
        m2.setDurationMinutes(90);
        
        Meeting m3 = new Meeting(today.plusDays(5), java.time.LocalTime.of(11, 0), "Progress Meeting");
        m3.setDescription("Monthly progress review");
        m3.setLocation("Office 205");
        m3.setDurationMinutes(45);
        
        Meeting m4 = new Meeting(today.plusDays(12), java.time.LocalTime.of(15, 0), "Literature Review");
        m4.setDescription("Discuss literature review findings");
        m4.setLocation("Conference Room A");
        m4.setDurationMinutes(60);
        
        addMeetingToMap(m1);
        addMeetingToMap(m2);
        addMeetingToMap(m3);
        addMeetingToMap(m4);
    }
    
    private void addMeetingToMap(Meeting meeting) {
        LocalDate date = meeting.getDate();
        meetingsMap.computeIfAbsent(date, k -> new ArrayList<>()).add(meeting);
    }
    
    private void updateCalendar() {
        calendarGrid.getChildren().clear();
        
        // Update month/year label
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MMMM yyyy");
        monthYearLabel.setText(currentMonth.format(formatter));
        
        // Get first day of month and number of days
        LocalDate firstDay = currentMonth.atDay(1);
        int daysInMonth = currentMonth.lengthOfMonth();
        
        // Get the day of week for first day (1=Monday, 7=Sunday)
        int firstDayOfWeek = firstDay.getDayOfWeek().getValue();
        
        // Create calendar cells
        int day = 1;
        for (int row = 0; row < 6; row++) {
            for (int col = 0; col < 7; col++) {
                int cellPosition = row * 7 + col + 1;
                
                if (cellPosition >= firstDayOfWeek && day <= daysInMonth) {
                    LocalDate cellDate = currentMonth.atDay(day);
                    VBox dayCell = createDayCell(day, cellDate);
                    calendarGrid.add(dayCell, col, row);
                    day++;
                } else {
                    // Empty cell for days outside current month
                    VBox emptyCell = new VBox();
                    emptyCell.getStyleClass().add("calendar-day-cell");
                    emptyCell.getStyleClass().add("empty-day");
                    calendarGrid.add(emptyCell, col, row);
                }
            }
        }
    }
    
    private VBox createDayCell(int dayNumber, LocalDate date) {
        VBox cell = new VBox(5);
        cell.setAlignment(Pos.TOP_CENTER);
        cell.getStyleClass().add("calendar-day-cell");
        cell.setPadding(new Insets(8));
        
        // Check if this is today
        if (date.equals(LocalDate.now())) {
            cell.getStyleClass().add("today");
        }
        
        // Check if this is the selected date
        if (date.equals(selectedDate)) {
            cell.getStyleClass().add("selected-day");
        }
        
        // Day number label
        Label dayLabel = new Label(String.valueOf(dayNumber));
        dayLabel.getStyleClass().add("day-number");
        
        // Meeting count badge
        int meetingCount = getMeetingCount(date);
        if (meetingCount > 0) {
            Label countBadge = new Label(String.valueOf(meetingCount));
            countBadge.getStyleClass().add("meeting-count-badge");
            
            HBox badgeContainer = new HBox(dayLabel);
            badgeContainer.setAlignment(Pos.TOP_RIGHT);
            badgeContainer.setSpacing(5);
            
            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);
            badgeContainer.getChildren().addAll(spacer, countBadge);
            
            cell.getChildren().add(badgeContainer);
            cell.getStyleClass().add("has-meetings");
        } else {
            cell.getChildren().add(dayLabel);
        }
        
        // Add click handler
        cell.setOnMouseClicked(event -> handleDayClick(date));
        
        return cell;
    }
    
    private int getMeetingCount(LocalDate date) {
        List<Meeting> meetings = meetingsMap.get(date);
        return meetings != null ? meetings.size() : 0;
    }
    
    private void handleDayClick(LocalDate date) {
        selectedDate = date;
        updateCalendar();
        showDetailsPanel(date);
    }
    
    private void showDetailsPanel(LocalDate date) {
        // Update selected date label
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy");
        selectedDateLabel.setText(date.format(formatter));
        
        // Clear previous meetings
        meetingsListContainer.getChildren().clear();
        
        // Get meetings for the selected date
        List<Meeting> meetings = meetingsMap.get(date);
        
        if (meetings != null && !meetings.isEmpty()) {
            // Sort meetings by time
            meetings.sort(Comparator.comparing(Meeting::getTime));
            
            // Create meeting cards
            for (Meeting meeting : meetings) {
                VBox meetingCard = createMeetingCard(meeting);
                meetingsListContainer.getChildren().add(meetingCard);
            }
        } else {
            // Show "no meetings" message
            VBox noMeetingsCard = new VBox();
            noMeetingsCard.setAlignment(Pos.CENTER);
            noMeetingsCard.setPadding(new Insets(40));
            noMeetingsCard.setMinWidth(250);
            Label noMeetings = new Label("No meetings scheduled for this day");
            noMeetings.getStyleClass().add("no-meetings-label");
            noMeetingsCard.getChildren().add(noMeetings);
            meetingsListContainer.getChildren().add(noMeetingsCard);
        }
        
        // Expand the details panel if not already expanded
        if (!detailsPanelExpanded) {
            openDetailsPanel();
        }
    }
    
    private VBox createMeetingCard(Meeting meeting) {
        VBox card = new VBox(8);
        card.getStyleClass().add("meeting-card");
        card.setPadding(new Insets(12));
        card.setMinWidth(250);
        card.setMaxWidth(250);
        
        // Time label
        DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("HH:mm");
        Label timeLabel = new Label(meeting.getTime().format(timeFormatter));
        timeLabel.getStyleClass().add("meeting-time");
        
        // Title label
        Label titleLabel = new Label(meeting.getTitle());
        titleLabel.getStyleClass().add("meeting-title");
        titleLabel.setWrapText(true);
        
        card.getChildren().addAll(timeLabel, titleLabel);
        
        // Description (if available)
        if (meeting.getDescription() != null && !meeting.getDescription().isEmpty()) {
            Label descLabel = new Label(meeting.getDescription());
            descLabel.getStyleClass().add("meeting-description");
            descLabel.setWrapText(true);
            card.getChildren().add(descLabel);
        }
        
        // Location (if available)
        if (meeting.getLocation() != null && !meeting.getLocation().isEmpty()) {
            Label locationLabel = new Label("📍 " + meeting.getLocation());
            locationLabel.getStyleClass().add("meeting-location");
            card.getChildren().add(locationLabel);
        }
        
        // Duration (if available)
        if (meeting.getDurationMinutes() != null) {
            Label durationLabel = new Label("⏱ " + meeting.getDurationMinutes() + " minutes");
            durationLabel.getStyleClass().add("meeting-duration");
            card.getChildren().add(durationLabel);
        }
        
        // Action buttons
        HBox actions = new HBox(8);
        actions.setAlignment(Pos.CENTER_RIGHT);
        Button editBtn = new Button("Edit");
        editBtn.getStyleClass().add("meeting-action-btn");
        editBtn.setOnAction(e -> handleEditMeeting(meeting));
        
        Button deleteBtn = new Button("Delete");
        deleteBtn.getStyleClass().add("meeting-action-btn");
        deleteBtn.getStyleClass().add("delete-btn");
        deleteBtn.setOnAction(e -> handleDeleteMeeting(meeting));
        
        actions.getChildren().addAll(editBtn, deleteBtn);
        card.getChildren().add(actions);
        
        return card;
    }
    
    private void handleEditMeeting(Meeting meeting) {
        // Get available theses for selection
        ThesisService thesisService = new ThesisService();
        List<ThesisRecord> availableTheses = thesisService.getAll();
        
        Optional<Meeting> result = AddEditMeetingDialog.showEditDialog(meeting, availableTheses);
        result.ifPresent(updatedMeeting -> {
            // Refresh calendar and details panel
            updateCalendar();
            showDetailsPanel(selectedDate);
            
            System.out.println("✓ Meeting updated: " + updatedMeeting.getTitle());
            
            // TODO: Update in database when enabled
            // MeetingService service = new MeetingService();
            // service.save(updatedMeeting);
        });
    }
    
    private void handleDeleteMeeting(Meeting meeting) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Delete Meeting");
        confirm.setHeaderText("Delete this meeting?");
        confirm.setContentText("Are you sure you want to delete '" + meeting.getTitle() + "'?");
        
        confirm.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                // Remove from meetings map
                LocalDate date = meeting.getDate();
                List<Meeting> meetings = meetingsMap.get(date);
                if (meetings != null) {
                    meetings.remove(meeting);
                    if (meetings.isEmpty()) {
                        meetingsMap.remove(date);
                    }
                }
                
                // Refresh calendar and details panel
                updateCalendar();
                showDetailsPanel(selectedDate);
                
                System.out.println("✓ Meeting deleted: " + meeting.getTitle());
                
                // TODO: Delete from database when enabled
                // MeetingService service = new MeetingService();
                // service.delete(meeting);
            }
        });
    }
    
    private void openDetailsPanel() {
        detailsScrollPane.setManaged(true);
        detailsScrollPane.setVisible(true);
        detailsPanelExpanded = true;
        toggleIndicator.setText("▼");
        
        // Animate panel sliding down
        TranslateTransition transition = new TranslateTransition(Duration.millis(300), detailsScrollPane);
        transition.setFromY(-detailsScrollPane.getHeight());
        transition.setToY(0);
        transition.play();
    }
    
    private void closeDetailsPanel() {
        detailsPanelExpanded = false;
        toggleIndicator.setText("▲");
        
        // Update label to default text
        selectedDateLabel.setText("Select a date to view meetings");
        
        // Animate panel sliding up
        TranslateTransition transition = new TranslateTransition(Duration.millis(300), detailsScrollPane);
        transition.setFromY(0);
        transition.setToY(-detailsScrollPane.getHeight());
        transition.setOnFinished(e -> {
            detailsScrollPane.setManaged(false);
            detailsScrollPane.setVisible(false);
        });
        transition.play();
    }
    
    @FXML
    private void toggleDetailsPanel() {
        if (detailsPanelExpanded) {
            closeDetailsPanel();
        } else {
            openDetailsPanel();
        }
    }
    
    @FXML
    private void handlePreviousMonth() {
        currentMonth = currentMonth.minusMonths(1);
        updateCalendar();
    }
    
    @FXML
    private void handleNextMonth() {
        currentMonth = currentMonth.plusMonths(1);
        updateCalendar();
    }
    
    @FXML
    private void handleToday() {
        currentMonth = YearMonth.now();
        selectedDate = LocalDate.now();
        updateCalendar();
        showDetailsPanel(selectedDate);
    }
    
    @FXML
    private void handleAddMeeting() {
        // Get available theses for selection
        ThesisService thesisService = new ThesisService();
        List<ThesisRecord> availableTheses = thesisService.getAll();
        
        Optional<Meeting> result = AddEditMeetingDialog.showAddDialog(availableTheses);
        result.ifPresent(meeting -> {
            // Add to meetings map
            addMeetingToMap(meeting);
            
            // Refresh calendar to show new meeting count
            updateCalendar();
            
            // Show details panel for the meeting date
            selectedDate = meeting.getDate();
            showDetailsPanel(selectedDate);
            
            System.out.println("✓ Meeting added: " + meeting.getTitle() + " on " + meeting.getDate());
            
            // TODO: Save to database when enabled
            // MeetingService service = new MeetingService();
            // service.save(meeting);
        });
    }
}
