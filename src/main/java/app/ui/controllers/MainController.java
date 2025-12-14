package app.ui.controllers;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.VBox;
import javafx.scene.layout.BorderPane;
import javafx.animation.Timeline;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Interpolator;
import javafx.application.Platform;
import javafx.stage.Stage;
import javafx.util.Duration;
import java.io.IOException;
import app.services.QRScannerService;
import app.config.SessionManager;
import app.ui.dialogs.ScannedDataDialog;
import app.ui.FontSizeManager;

public class MainController {

    // Sidebar components
    @FXML private VBox sidebar;
    @FXML private Button menuToggleBtn;
    @FXML private javafx.scene.layout.HBox logoSection;
    @FXML private Label logoLabel;
    
    // Navigation buttons
    @FXML private Button dashboardBtn;
    @FXML private Button thesisGridBtn;
    @FXML private Button studentsBtn;
    @FXML private Button importExportBtn;
    @FXML private Button settingsBtn;
    
    // Content area components
    @FXML private VBox contentArea;
    @FXML private VBox dashboardContent;
    @FXML private BorderPane thesisGridContent;
    @FXML private BorderPane studentGridContent;
    @FXML private ScrollPane importExportContent;
    @FXML private BorderPane settingsContent;
    
    // Status bar components
    @FXML private Label statusLabel;
    @FXML private Label recordCountLabel;
    @FXML private Label currentUserLabel;
    @FXML private Button logoutBtn;
    
    // Scanner components
    @FXML private Label scannerStatusLabel;
    @FXML private Button scannerConnectBtn;
    
    private boolean sidebarCollapsed = false;
    private final double SIDEBAR_EXPANDED_WIDTH = 250.0;
    private final double SIDEBAR_COLLAPSED_WIDTH = 60.0;
    
    // Menu toggle icons
    private Image menuIcon;
    private Image closeIcon;
    
    public void initialize() {
        // Load toggle icons
        try {
            menuIcon = new Image(getClass().getResourceAsStream("/icons/menu.png"));
            closeIcon = new Image(getClass().getResourceAsStream("/icons/close-clear.png"));
        } catch (Exception e) {
            System.err.println("Failed to load menu toggle icons: " + e.getMessage());
        }
        
        updateUserDisplay();
        setupScanner();
        
        // Apply font sizes to all UI elements
        Platform.runLater(() -> {
            FontSizeManager.getInstance().applyFontSizes(contentArea.getScene().getRoot());
        });
    }
    
    private void updateUserDisplay() {
        if (SessionManager.getInstance().isLoggedIn()) {
            String username = SessionManager.getInstance().getCurrentUsername();
            String role = SessionManager.getInstance().getCurrentUserRole();
            currentUserLabel.setText(username + " (" + role + ")");
        } else {
            currentUserLabel.setText("Guest");
        }
    }
    
    // Sidebar toggle functionality
    @FXML
    private void toggleSidebar() {
        sidebarCollapsed = !sidebarCollapsed;
        
        // Update menu toggle icon (fixed: reversed logic)
        if (menuToggleBtn.getGraphic() instanceof ImageView) {
            ImageView iconView = (ImageView) menuToggleBtn.getGraphic();
            iconView.setImage(sidebarCollapsed ? menuIcon : closeIcon);
        }
        
        Timeline timeline = new Timeline();
        
        if (sidebarCollapsed) {
            // Fade out logo quickly first
            KeyFrame logoFadeOut = new KeyFrame(Duration.millis(150),
                new KeyValue(logoLabel != null ? logoLabel.opacityProperty() : dashboardBtn.opacityProperty(), 0.0, Interpolator.EASE_IN));
            
            // Fade out button text
            KeyFrame fadeOut = new KeyFrame(Duration.millis(200),
                new KeyValue(dashboardBtn.opacityProperty(), 0.0, Interpolator.EASE_IN),
                new KeyValue(thesisGridBtn.opacityProperty(), 0.0, Interpolator.EASE_IN),
                new KeyValue(studentsBtn.opacityProperty(), 0.0, Interpolator.EASE_IN),
                new KeyValue(importExportBtn.opacityProperty(), 0.0, Interpolator.EASE_IN),
                new KeyValue(settingsBtn.opacityProperty(), 0.0, Interpolator.EASE_IN));
            
            // Collapse sidebar width
            KeyFrame collapse = new KeyFrame(Duration.millis(350), 
                new KeyValue(sidebar.prefWidthProperty(), SIDEBAR_COLLAPSED_WIDTH, Interpolator.EASE_BOTH));
            
            timeline.getKeyFrames().addAll(logoFadeOut, fadeOut, collapse);
            
            // Hide logo immediately after its fade
            Timeline logoHide = new Timeline(new KeyFrame(Duration.millis(150), e -> {
                if (logoLabel != null) {
                    logoLabel.setVisible(false);
                    logoLabel.setManaged(false);
                }
            }));
            logoHide.play();
            
            timeline.setOnFinished(e -> {
                // Hide button text after animation
                dashboardBtn.setText("");
                thesisGridBtn.setText("");
                studentsBtn.setText("");
                importExportBtn.setText("");
                settingsBtn.setText("");
                
                // Reset opacity for icons
                dashboardBtn.setOpacity(1.0);
                thesisGridBtn.setOpacity(1.0);
                studentsBtn.setOpacity(1.0);
                importExportBtn.setOpacity(1.0);
                settingsBtn.setOpacity(1.0);
            });
        } else {
            // Start expansion animation first
            KeyFrame expand = new KeyFrame(Duration.millis(300), 
                new KeyValue(sidebar.prefWidthProperty(), SIDEBAR_EXPANDED_WIDTH, Interpolator.EASE_BOTH));
            
            timeline.getKeyFrames().add(expand);
            
            // Set text and fade in after sidebar starts expanding
            Timeline delayedText = new Timeline(new KeyFrame(Duration.millis(100), e -> {
                // Show text
                dashboardBtn.setText(" Dashboard");
                thesisGridBtn.setText(" Thesis Grid");
                studentsBtn.setText(" Students");
                importExportBtn.setText(" Import/Export");
                settingsBtn.setText(" Settings");
                
                // Start with 0 opacity
                dashboardBtn.setOpacity(0.0);
                thesisGridBtn.setOpacity(0.0);
                studentsBtn.setOpacity(0.0);
                importExportBtn.setOpacity(0.0);
                settingsBtn.setOpacity(0.0);
                
                // Show logo label
                if (logoLabel != null) {
                    logoLabel.setVisible(true);
                    logoLabel.setManaged(true);
                    logoLabel.setOpacity(0.0);
                }
                
                // Fade in text
                Timeline fadeIn = new Timeline(
                    new KeyFrame(Duration.millis(300),
                        new KeyValue(dashboardBtn.opacityProperty(), 1.0, Interpolator.EASE_OUT),
                        new KeyValue(thesisGridBtn.opacityProperty(), 1.0, Interpolator.EASE_OUT),
                        new KeyValue(studentsBtn.opacityProperty(), 1.0, Interpolator.EASE_OUT),
                        new KeyValue(importExportBtn.opacityProperty(), 1.0, Interpolator.EASE_OUT),
                        new KeyValue(settingsBtn.opacityProperty(), 1.0, Interpolator.EASE_OUT),
                        new KeyValue(logoLabel != null ? logoLabel.opacityProperty() : dashboardBtn.opacityProperty(), 1.0, Interpolator.EASE_OUT))
                );
                fadeIn.play();
            }));
            delayedText.play();

        }
        
        timeline.play();
    }
    
    // Navigation methods
    @FXML private void showDashboard() { switchContent("Dashboard", "Dashboard Overview", true); }
    @FXML private void showThesisGrid() { switchContent("Thesis Grid", "All thesis records", false); }
    @FXML private void showStudents() { switchContent("Students", "Student records", false); }
    @FXML private void showImportExport() { switchContent("Import/Export", "Data import/export", false); }
    @FXML private void showSettings() { switchContent("Settings", "Application settings", false); }
    
    private void switchContent(String title, String status, boolean showDashboard) {
        statusLabel.setText(status);
        
        // Hide all content areas first
        if (dashboardContent != null) {
            dashboardContent.setVisible(false);
            dashboardContent.setManaged(false);
        }
        if (thesisGridContent != null) {
            thesisGridContent.setVisible(false);
            thesisGridContent.setManaged(false);
        }
        if (studentGridContent != null) {
            studentGridContent.setVisible(false);
            studentGridContent.setManaged(false);
        }
        if (importExportContent != null) {
            importExportContent.setVisible(false);
            importExportContent.setManaged(false);
        }
        if (settingsContent != null) {
            settingsContent.setVisible(false);
            settingsContent.setManaged(false);
        }
        
        // Show appropriate content
        if (showDashboard) {
            if (dashboardContent != null) {
                dashboardContent.setVisible(true);
                dashboardContent.setManaged(true);
            }
        } else if ("Thesis Grid".equals(title)) {
            if (thesisGridContent != null) {
                thesisGridContent.setVisible(true);
                thesisGridContent.setManaged(true);
            }
        } else if ("Students".equals(title)) {
            if (studentGridContent != null) {
                studentGridContent.setVisible(true);
                studentGridContent.setManaged(true);
            }
        } else if ("Import/Export".equals(title)) {
            if (importExportContent != null) {
                importExportContent.setVisible(true);
                importExportContent.setManaged(true);
            }
        } else if ("Settings".equals(title)) {
            if (settingsContent != null) {
                settingsContent.setVisible(true);
                settingsContent.setManaged(true);
                // Reload settings from cache when settings page is selected
                if (SettingsController.getInstance() != null) {
                    SettingsController.getInstance().reloadSettings();
                }
            }
        }
        
        // Update active button styling - remove active class from all buttons
        if (dashboardBtn != null) dashboardBtn.getStyleClass().removeAll("sidebar-btn-active");
        if (thesisGridBtn != null) thesisGridBtn.getStyleClass().removeAll("sidebar-btn-active");
        if (studentsBtn != null) studentsBtn.getStyleClass().removeAll("sidebar-btn-active");
        if (importExportBtn != null) importExportBtn.getStyleClass().removeAll("sidebar-btn-active");
        if (settingsBtn != null) settingsBtn.getStyleClass().removeAll("sidebar-btn-active");
        
        // Add active class to clicked button based on title
        switch (title) {
            case "Dashboard": if (dashboardBtn != null) dashboardBtn.getStyleClass().add("sidebar-btn-active"); break;
            case "Thesis Grid": if (thesisGridBtn != null) thesisGridBtn.getStyleClass().add("sidebar-btn-active"); break;
            case "Students": if (studentsBtn != null) studentsBtn.getStyleClass().add("sidebar-btn-active"); break;
            case "Import/Export": if (importExportBtn != null) importExportBtn.getStyleClass().add("sidebar-btn-active"); break;
            case "Settings": if (settingsBtn != null) settingsBtn.getStyleClass().add("sidebar-btn-active"); break;
        }
    }
    
    @FXML
    private void handleLogout() {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Logout Confirmation");
        confirm.setHeaderText("Logout Confirmation");
        confirm.setContentText("Are you sure you want to logout?");
        FontSizeManager.getInstance().applyToAlert(confirm);
        
        confirm.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                // Clear session
                SessionManager.getInstance().logout();
                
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
                    statusLabel.setText("An error occurred");
                }
            }
        });
    }
    
    // QR Scanner Methods
    
    private void setupScanner() {
        QRScannerService scanner = QRScannerService.getInstance();
        
        // Bind scanner status to UI (ensure updates happen on JavaFX thread)
        scanner.statusProperty().addListener((obs, oldVal, newVal) -> {
            Platform.runLater(() -> {
                scannerStatusLabel.setText(newVal);
                updateScannerStatusStyle(newVal);
            });
        });
        
        // Update connect button based on connection state (ensure updates happen on JavaFX thread)
        scanner.connectedProperty().addListener((obs, oldVal, newVal) -> {
            Platform.runLater(() -> {
                scannerConnectBtn.setText(newVal ? "Disconnect" : "Connect");
            });
        });
        
        // Set up callback for scanned data
        scanner.setOnDataReceived(data -> {
            showScannedDataDialog(data);
        });
    }
    
    private void updateScannerStatusStyle(String status) {
        scannerStatusLabel.getStyleClass().removeAll(
            "scanner-status-disconnected", 
            "scanner-status-connected", 
            "scanner-status-scanning"
        );
        
        if (status.contains("Disconnected")) {
            scannerStatusLabel.getStyleClass().add("scanner-status-disconnected");
        } else if (status.contains("Scanning") || status.contains("Ready")) {
            scannerStatusLabel.getStyleClass().add("scanner-status-scanning");
        } else if (status.contains("Connected")) {
            scannerStatusLabel.getStyleClass().add("scanner-status-connected");
        }
    }
    
    @FXML
    private void handleScannerConnect() {
        QRScannerService scanner = QRScannerService.getInstance();
        
        if (scanner.isConnected()) {
            // Disconnect
            scanner.disconnect();
            statusLabel.setText("Scanner Disconnected");
        } else {
            // Show port selection dialog
            java.util.List<String> portNames = scanner.getAvailablePorts();
            
            if (portNames.isEmpty()) {
                app.services.DesktopNotificationService.getInstance()
                    .notifyImportExport("QR Scanner", "warning", 
                        "No scanner device found");
                return;
            }
            
            ChoiceDialog<String> dialog = new ChoiceDialog<>(portNames.get(0), portNames);
            
            dialog.setTitle("Connect Scanner");
            dialog.setHeaderText("QR Scanner");
            dialog.setContentText("Scanner Status:");
            
            dialog.showAndWait().ifPresent(portName -> {
                boolean connected = scanner.connect(portName);
                if (connected) {
                    statusLabel.setText("Connected - " + portName);
                    app.services.DesktopNotificationService.getInstance()
                        .notifyImportExport("QR Scanner", "success", 
                            "Connected - " + portName);
                } else {
                    app.services.DesktopNotificationService.getInstance()
                        .notifyImportExport("QR Scanner", "failed", 
                            "Scanner Error - " + portName);
                }
            });
        }
    }
    
    private void showScannedDataDialog(String rawData) {
        ScannedDataDialog dialog = new ScannedDataDialog(rawData);
        dialog.showAndWait().ifPresent(savedData -> {
            // User clicked Save - here you can process the data
            statusLabel.setText("Data processed successfully");
            
            // TODO: Save to database when database is enabled
            // For example: create a new thesis based on scanned data
        });
    }
}
