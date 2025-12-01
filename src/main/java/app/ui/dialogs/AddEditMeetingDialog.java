package app.ui.dialogs;

import app.entities.Meeting;
import app.entities.ThesisRecord;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

public class AddEditMeetingDialog extends Dialog<Meeting> {
    
    private DatePicker datePicker;
    private Spinner<Integer> hourSpinner;
    private Spinner<Integer> minuteSpinner;
    private TextField titleField;
    private TextArea descriptionArea;
    private ComboBox<ThesisRecord> thesisComboBox;
    private TextField locationField;
    private Spinner<Integer> durationSpinner;
    
    private Meeting existingMeeting;
    private boolean isEditMode;
    
    public AddEditMeetingDialog(Meeting meeting, List<ThesisRecord> availableTheses) {
        this.existingMeeting = meeting;
        this.isEditMode = meeting != null;
        
        setTitle(isEditMode ? "Edit Meeting" : "Schedule New Meeting");
        setHeaderText(isEditMode ? "Edit meeting details" : "Schedule a new meeting");
        
        DialogPane dialogPane = getDialogPane();
        dialogPane.getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        
        GridPane grid = createForm(availableTheses);
        dialogPane.setContent(grid);
        
        if (isEditMode) {
            populateFields(meeting);
        }
        
        setResultConverter(dialogButton -> {
            if (dialogButton == ButtonType.OK) {
                return createMeetingFromFields();
            }
            return null;
        });
        
        Button okButton = (Button) dialogPane.lookupButton(ButtonType.OK);
        okButton.addEventFilter(javafx.event.ActionEvent.ACTION, event -> {
            if (!validateFields()) {
                event.consume();
            }
        });
    }
    
    private GridPane createForm(List<ThesisRecord> availableTheses) {
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20, 150, 10, 10));
        
        int row = 0;
        
        // Date
        Label dateLabel = new Label("Date:*");
        datePicker = new DatePicker(LocalDate.now());
        grid.add(dateLabel, 0, row);
        grid.add(datePicker, 1, row++);
        
        // Time
        Label timeLabel = new Label("Time:*");
        hourSpinner = new Spinner<>(0, 23, 10);
        hourSpinner.setEditable(true);
        hourSpinner.setPrefWidth(70);
        
        minuteSpinner = new Spinner<>(0, 59, 0, 15);
        minuteSpinner.setEditable(true);
        minuteSpinner.setPrefWidth(70);
        
        HBox timeBox = new HBox(5);
        timeBox.getChildren().addAll(
            hourSpinner,
            new Label(":"),
            minuteSpinner
        );
        grid.add(timeLabel, 0, row);
        grid.add(timeBox, 1, row++);
        
        // Title
        Label titleLabel = new Label("Title:*");
        titleField = new TextField();
        titleField.setPromptText("e.g., Thesis Progress Review");
        titleField.setPrefWidth(300);
        grid.add(titleLabel, 0, row);
        grid.add(titleField, 1, row++);
        
        // Description
        Label descLabel = new Label("Description:");
        descriptionArea = new TextArea();
        descriptionArea.setPromptText("Enter meeting description or agenda");
        descriptionArea.setPrefRowCount(4);
        descriptionArea.setWrapText(true);
        grid.add(descLabel, 0, row);
        grid.add(descriptionArea, 1, row++);
        
        // Related Thesis
        Label thesisLabel = new Label("Related Thesis:");
        thesisComboBox = new ComboBox<>();
        thesisComboBox.setPromptText("Select thesis (optional)");
        thesisComboBox.setPrefWidth(300);
        
        if (availableTheses != null && !availableTheses.isEmpty()) {
            thesisComboBox.getItems().addAll(availableTheses);
            thesisComboBox.setCellFactory(param -> new ListCell<ThesisRecord>() {
                @Override
                protected void updateItem(ThesisRecord item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || item == null) {
                        setText(null);
                    } else {
                        setText(item.getStudentName() + " - " + item.getTopic());
                    }
                }
            });
            thesisComboBox.setButtonCell(new ListCell<ThesisRecord>() {
                @Override
                protected void updateItem(ThesisRecord item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || item == null) {
                        setText(null);
                    } else {
                        setText(item.getStudentName() + " - " + item.getTopic());
                    }
                }
            });
        }
        grid.add(thesisLabel, 0, row);
        grid.add(thesisComboBox, 1, row++);
        
        // Location
        Label locationLabel = new Label("Location:");
        locationField = new TextField();
        locationField.setPromptText("e.g., Room 301, Online");
        grid.add(locationLabel, 0, row);
        grid.add(locationField, 1, row++);
        
        // Duration
        Label durationLabel = new Label("Duration (min):");
        durationSpinner = new Spinner<>(15, 240, 60, 15);
        durationSpinner.setEditable(true);
        durationSpinner.setPrefWidth(100);
        grid.add(durationLabel, 0, row);
        grid.add(durationSpinner, 1, row++);
        
        // Required fields note
        Label noteLabel = new Label("* Required fields");
        noteLabel.setStyle("-fx-font-size: 10px; -fx-text-fill: #e74c3c;");
        grid.add(noteLabel, 1, row);
        
        return grid;
    }
    
    private void populateFields(Meeting meeting) {
        if (meeting.getDate() != null) {
            datePicker.setValue(meeting.getDate());
        }
        if (meeting.getTime() != null) {
            hourSpinner.getValueFactory().setValue(meeting.getTime().getHour());
            minuteSpinner.getValueFactory().setValue(meeting.getTime().getMinute());
        }
        titleField.setText(meeting.getTitle());
        descriptionArea.setText(meeting.getDescription());
        locationField.setText(meeting.getLocation());
        
        if (meeting.getDurationMinutes() != null) {
            durationSpinner.getValueFactory().setValue(meeting.getDurationMinutes());
        }
        if (meeting.getThesis() != null) {
            thesisComboBox.setValue(meeting.getThesis());
        }
    }
    
    private boolean validateFields() {
        StringBuilder errors = new StringBuilder();
        
        if (datePicker.getValue() == null) {
            errors.append("• Date is required\n");
        }
        if (titleField.getText().trim().isEmpty()) {
            errors.append("• Title is required\n");
        }
        
        if (errors.length() > 0) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Validation Error");
            alert.setHeaderText("Please fix the following errors:");
            alert.setContentText(errors.toString());
            alert.showAndWait();
            return false;
        }
        
        return true;
    }
    
    private Meeting createMeetingFromFields() {
        Meeting meeting = isEditMode ? existingMeeting : new Meeting();
        
        meeting.setDate(datePicker.getValue());
        
        int hour = hourSpinner.getValue();
        int minute = minuteSpinner.getValue();
        meeting.setTime(LocalTime.of(hour, minute));
        
        meeting.setTitle(titleField.getText().trim());
        meeting.setDescription(descriptionArea.getText().trim());
        meeting.setLocation(locationField.getText().trim());
        meeting.setDurationMinutes(durationSpinner.getValue());
        meeting.setThesis(thesisComboBox.getValue());
        
        return meeting;
    }
    
    public static Optional<Meeting> showAddDialog(List<ThesisRecord> availableTheses) {
        AddEditMeetingDialog dialog = new AddEditMeetingDialog(null, availableTheses);
        return dialog.showAndWait();
    }
    
    public static Optional<Meeting> showEditDialog(Meeting meeting, List<ThesisRecord> availableTheses) {
        AddEditMeetingDialog dialog = new AddEditMeetingDialog(meeting, availableTheses);
        return dialog.showAndWait();
    }
}
