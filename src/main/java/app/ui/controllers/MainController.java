package app.ui.controllers;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.VBox;
import javafx.scene.layout.BorderPane;
import javafx.animation.Timeline;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.stage.Stage;
import javafx.util.Duration;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Optional;
import app.entities.ThesisRecord;
import app.services.ThesisService;
import app.config.SessionManager;
import app.ui.dialogs.AddEditThesisDialog;

public class MainController {

    // Sidebar components
    @FXML private VBox sidebar;
    @FXML private Button menuToggleBtn;
    
    // Navigation buttons
    @FXML private Button dashboardBtn;
    @FXML private Button thesisGridBtn;
    @FXML private Button thesisTimelineBtn;
    @FXML private Button studentsBtn;
    @FXML private Button examinersBtn;
    @FXML private Button importExportBtn;
    @FXML private Button reportsBtn;
    @FXML private Button settingsBtn;
    
    // Content area components
    @FXML private VBox contentArea;
    @FXML private VBox dashboardContent;
    @FXML private VBox thesisGridContent;
    @FXML private BorderPane timelineContent;
    @FXML private BorderPane settingsContent;
    @FXML private VBox tableContent;
    @FXML private Label contentTitle;
    @FXML private TextField searchField;
    @FXML private Button addBtn;
    
    // Table components
    @FXML private TableView<ThesisRecord> tableView;
    @FXML private TableColumn<ThesisRecord, String> colStudent;
    @FXML private TableColumn<ThesisRecord, String> colStudentId;
    @FXML private TableColumn<ThesisRecord, String> colTopic;
    @FXML private TableColumn<ThesisRecord, String> colSupervisor;
    @FXML private TableColumn<ThesisRecord, LocalDate> colStartDate;
    @FXML private TableColumn<ThesisRecord, String> colStatus;
    @FXML private TableColumn<ThesisRecord, Void> colActions;
    
    // Status bar components
    @FXML private Label statusLabel;
    @FXML private Label recordCountLabel;
    @FXML private Label currentUserLabel;
    @FXML private Button logoutBtn;
    
    private boolean sidebarCollapsed = false;
    private final double SIDEBAR_EXPANDED_WIDTH = 250.0;
    private final double SIDEBAR_COLLAPSED_WIDTH = 60.0;
    
    public void initialize() {
        setupTable();
        setupSearch();
        loadData();
        updateRecordCount();
        updateUserDisplay();
    }
    
    private void updateUserDisplay() {
        if (SessionManager.getInstance().isLoggedIn()) {
            String username = SessionManager.getInstance().getCurrentUsername();
            String role = SessionManager.getInstance().getCurrentUserRole();
            currentUserLabel.setText("User: " + username + " (" + role + ")");
        } else {
            currentUserLabel.setText("User: Guest");
        }
    }
    
    private void setupTable() {
        // Configure table columns
        colStudent.setCellValueFactory(new PropertyValueFactory<>("studentName"));
        colStudentId.setCellValueFactory(new PropertyValueFactory<>("studentId"));
        colTopic.setCellValueFactory(new PropertyValueFactory<>("topic"));
        colSupervisor.setCellValueFactory(cellData -> new javafx.beans.property.SimpleStringProperty("Dr. Smith")); // Placeholder
        colStartDate.setCellValueFactory(new PropertyValueFactory<>("startDate"));
        colStatus.setCellValueFactory(cellData -> new javafx.beans.property.SimpleStringProperty("In Progress")); // Placeholder
        
        // Format date column
        colStartDate.setCellFactory(column -> new TableCell<ThesisRecord, LocalDate>() {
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
        
        // Add action buttons column
        colActions.setCellFactory(column -> new TableCell<ThesisRecord, Void>() {
            private final Button editBtn = new Button("Edit");
            private final Button deleteBtn = new Button("Delete");
            
            {
                editBtn.setStyle("-fx-background-color: #007bff; -fx-text-fill: white; -fx-font-size: 10px;");
                deleteBtn.setStyle("-fx-background-color: #dc3545; -fx-text-fill: white; -fx-font-size: 10px;");
                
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
                if (empty) {
                    setGraphic(null);
                } else {
                    javafx.scene.layout.HBox buttons = new javafx.scene.layout.HBox(5, editBtn, deleteBtn);
                    setGraphic(buttons);
                }
            }
        });
    }
    
    private void setupSearch() {
        searchField.textProperty().addListener((observable, oldValue, newValue) -> {
            // TODO: Implement search functionality
            statusLabel.setText("Searching for: " + newValue);
        });
    }
    
    private void loadData() {
        ThesisService thesisService = new ThesisService();
        tableView.getItems().setAll(thesisService.getAll());
        
        // Add some sample data for demonstration
        if (tableView.getItems().isEmpty()) {
            addSampleData();
        }
    }
    
    private void addSampleData() {
        // Create sample thesis records for demonstration
        ThesisRecord thesis1 = new ThesisRecord();
        thesis1.setStudentName("John Doe");
        thesis1.setStudentId("STU001");
        thesis1.setTopic("Machine Learning Applications in Healthcare");
        thesis1.setStartDate(LocalDate.of(2024, 9, 1));
        
        ThesisRecord thesis2 = new ThesisRecord();
        thesis2.setStudentName("Jane Smith");
        thesis2.setStudentId("STU002");
        thesis2.setTopic("Sustainable Energy Systems Analysis");
        thesis2.setStartDate(LocalDate.of(2024, 10, 15));
        
        tableView.getItems().addAll(thesis1, thesis2);
    }
    
    private void updateRecordCount() {
        int count = tableView.getItems().size();
        recordCountLabel.setText(count + " record" + (count != 1 ? "s" : ""));
    }
    
    // Sidebar toggle functionality
    @FXML
    private void toggleSidebar() {
        sidebarCollapsed = !sidebarCollapsed;
        
        Timeline timeline = new Timeline();
        KeyFrame keyFrame;
        
        if (sidebarCollapsed) {
            keyFrame = new KeyFrame(Duration.millis(300), 
                new KeyValue(sidebar.prefWidthProperty(), SIDEBAR_COLLAPSED_WIDTH));
            menuToggleBtn.setText("☰");
        } else {
            keyFrame = new KeyFrame(Duration.millis(300), 
                new KeyValue(sidebar.prefWidthProperty(), SIDEBAR_EXPANDED_WIDTH));
            menuToggleBtn.setText("✕");
        }
        
        timeline.getKeyFrames().add(keyFrame);
        timeline.play();
    }
    
    // Navigation methods
    @FXML private void showDashboard() { switchContent("Dashboard", "📊 Dashboard Overview", true); }
    @FXML private void showThesisGrid() { switchContent("Thesis Grid", "📚 All thesis records", false); }
    @FXML private void showThesisTimeline() { switchContent("Thesis Timeline", "📅 Timeline view", false); }
    @FXML private void showStudents() { switchContent("Students", "👥 Student management", false); }
    @FXML private void showExaminers() { switchContent("Examiners", "👨‍🏫 Examiner management", false); }
    @FXML private void showImportExport() { switchContent("Import/Export", "💾 Data import/export", false); }
    @FXML private void showReports() { switchContent("Reports", "📈 Generate reports", false); }
    @FXML private void showSettings() { switchContent("Settings", "⚙️ Application settings", false); }
    
    private void switchContent(String title, String status, boolean showDashboard) {
        statusLabel.setText(status);
        
        // Hide all content areas first
        dashboardContent.setVisible(false);
        dashboardContent.setManaged(false);
        thesisGridContent.setVisible(false);
        thesisGridContent.setManaged(false);
        timelineContent.setVisible(false);
        timelineContent.setManaged(false);
        settingsContent.setVisible(false);
        settingsContent.setManaged(false);
        tableContent.setVisible(false);
        tableContent.setManaged(false);
        
        // Show appropriate content
        if (showDashboard) {
            dashboardContent.setVisible(true);
            dashboardContent.setManaged(true);
        } else if ("Thesis Grid".equals(title)) {
            thesisGridContent.setVisible(true);
            thesisGridContent.setManaged(true);
        } else if ("Thesis Timeline".equals(title)) {
            timelineContent.setVisible(true);
            timelineContent.setManaged(true);
        } else if ("Settings".equals(title)) {
            settingsContent.setVisible(true);
            settingsContent.setManaged(true);
        } else {
            tableContent.setVisible(true);
            tableContent.setManaged(true);
            contentTitle.setText(title);
        }
        
        // Update active button styling - remove active class from all buttons
        dashboardBtn.getStyleClass().removeAll("sidebar-btn-active");
        thesisGridBtn.getStyleClass().removeAll("sidebar-btn-active");
        thesisTimelineBtn.getStyleClass().removeAll("sidebar-btn-active");
        studentsBtn.getStyleClass().removeAll("sidebar-btn-active");
        examinersBtn.getStyleClass().removeAll("sidebar-btn-active");
        importExportBtn.getStyleClass().removeAll("sidebar-btn-active");
        reportsBtn.getStyleClass().removeAll("sidebar-btn-active");
        settingsBtn.getStyleClass().removeAll("sidebar-btn-active");
        
        // Add active class to clicked button based on title
        switch (title) {
            case "Dashboard": dashboardBtn.getStyleClass().add("sidebar-btn-active"); break;
            case "Thesis Grid": thesisGridBtn.getStyleClass().add("sidebar-btn-active"); break;
            case "Thesis Timeline": thesisTimelineBtn.getStyleClass().add("sidebar-btn-active"); break;
            case "Students": studentsBtn.getStyleClass().add("sidebar-btn-active"); break;
            case "Examiners": examinersBtn.getStyleClass().add("sidebar-btn-active"); break;
            case "Import/Export": importExportBtn.getStyleClass().add("sidebar-btn-active"); break;
            case "Reports": reportsBtn.getStyleClass().add("sidebar-btn-active"); break;
            case "Settings": settingsBtn.getStyleClass().add("sidebar-btn-active"); break;
        }
    }
    
    // CRUD operations
    @FXML
    private void addNewThesis() {
        Optional<ThesisRecord> result = AddEditThesisDialog.showAddDialog();
        result.ifPresent(thesis -> {
            // Add to table
            tableView.getItems().add(thesis);
            updateRecordCount();
            statusLabel.setText("Thesis added successfully: " + thesis.getTopic());
            
            // Save to database (when enabled)
            ThesisService service = new ThesisService();
            service.save(thesis);
        });
    }
    
    private void editThesis(ThesisRecord thesis) {
        Optional<ThesisRecord> result = AddEditThesisDialog.showEditDialog(thesis);
        result.ifPresent(updatedThesis -> {
            // Refresh table view
            tableView.refresh();
            updateRecordCount();
            statusLabel.setText("Thesis updated successfully: " + updatedThesis.getTopic());
            
            // Update in database (when enabled)
            ThesisService service = new ThesisService();
            service.save(updatedThesis);
        });
    }
    
    private void deleteThesis(ThesisRecord thesis) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Delete Thesis");
        alert.setHeaderText("Delete Thesis Record");
        alert.setContentText("Are you sure you want to delete the thesis '" + thesis.getTopic() + "'?");
        
        alert.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                tableView.getItems().remove(thesis);
                updateRecordCount();
                statusLabel.setText("Thesis deleted successfully");
            }
        });
    }
    
    @FXML
    private void handleLogout() {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Logout");
        confirm.setHeaderText("Confirm Logout");
        confirm.setContentText("Are you sure you want to logout?");
        
        confirm.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                // Clear session
                SessionManager.getInstance().logout();
                System.out.println("🚪 User logged out");
                
                // Return to login screen
                try {
                    FXMLLoader loader = new FXMLLoader(getClass().getResource("/ui/login.fxml"));
                    Parent root = loader.load();
                    
                    Stage stage = (Stage) logoutBtn.getScene().getWindow();
                    Scene scene = new Scene(root, 500, 700);
                    scene.getStylesheets().add(getClass().getResource("/styles/main.css").toExternalForm());
                    
                    stage.setScene(scene);
                    stage.setTitle("TMT - Login");
                    stage.setResizable(false);
                    stage.centerOnScreen();
                } catch (IOException e) {
                    e.printStackTrace();
                    statusLabel.setText("Error returning to login screen");
                }
            }
        });
    }
}