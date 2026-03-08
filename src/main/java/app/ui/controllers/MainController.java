package app.ui.controllers;

import javafx.fxml.FXML;
import app.config.LogManager;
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
import app.services.ThesisService;
import app.entities.Thesis;
import app.config.SessionManager;
import app.ui.dialogs.ScannedDataDialog;
import app.ui.FontSizeManager;
import app.utils.ThesisValidation;
import app.utils.I18nManager;

public class MainController {

    private static MainController instance;
    
    // Sidebar components
    @FXML private VBox sidebar;
    @FXML private Button menuToggleBtn;
    @FXML private javafx.scene.layout.HBox logoSection;
    @FXML private Label logoLabel;
    
    // Navigation buttons
    @FXML private Button dashboardBtn;
    @FXML private Button thesisGridBtn;
    @FXML private Button importExportBtn;
    @FXML private Button settingsBtn;
    
    // Content area components
    @FXML private VBox contentArea;
    @FXML private VBox dashboardContent;
    @FXML private DashboardController dashboardContentController; // Injected controller for included dashboard.fxml
    @FXML private BorderPane thesisGridContent;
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
    
    private I18nManager i18n;
    
    public MainController() {
        instance = this;
    }
    
    public static MainController getInstance() {
        return instance;
    }
    
    public void initialize() {
        i18n = I18nManager.getInstance();
        
        // Load toggle icons
        try {
            menuIcon = new Image(getClass().getResourceAsStream("/icons/menu.png"));
            closeIcon = new Image(getClass().getResourceAsStream("/icons/close-clear.png"));
        } catch (Exception e) {
            LogManager.logSystemError("Failed to load menu toggle icons: ", e);
        }
        
        // Set mainController reference in DashboardController for navigation
        if (dashboardContentController != null) {
            dashboardContentController.setMainController(this);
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
            currentUserLabel.setText(i18n.getString("common.guest"));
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
                new KeyValue(importExportBtn.opacityProperty(), 0.0, Interpolator.EASE_IN));
            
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
                importExportBtn.setText("");
                settingsBtn.setText("");
                
                // Reset opacity for icons
                dashboardBtn.setOpacity(1.0);
                thesisGridBtn.setOpacity(1.0);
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
                dashboardBtn.setText(" " + i18n.getString("main.navigation.dashboard"));
                thesisGridBtn.setText(" " + i18n.getString("main.navigation.thesisgrid"));
                importExportBtn.setText(" " + i18n.getString("main.navigation.importexport"));
                settingsBtn.setText(" " + i18n.getString("main.navigation.settings"));
                
                // Start with 0 opacity
                dashboardBtn.setOpacity(0.0);
                thesisGridBtn.setOpacity(0.0);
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
    @FXML private void showDashboard() { switchContent("Dashboard", i18n.getString("main.status.dashboard"), true); }
    @FXML private void showThesisGrid() { switchContent("Thesis Grid", i18n.getString("main.status.thesisgrid"), false); }
    @FXML private void showImportExport() { switchContent("Import/Export", i18n.getString("main.status.importexport"), false); }
    @FXML private void showSettings() { switchContent("Settings", i18n.getString("main.status.settings"), false); }
    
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
                // Refresh dashboard data when it becomes visible
                if (DashboardController.getInstance() != null) {
                    DashboardController.getInstance().refresh();
                }
            }
        } else if ("Thesis Grid".equals(title)) {
            if (thesisGridContent != null) {
                thesisGridContent.setVisible(true);
                thesisGridContent.setManaged(true);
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
        if (importExportBtn != null) importExportBtn.getStyleClass().removeAll("sidebar-btn-active");
        if (settingsBtn != null) settingsBtn.getStyleClass().removeAll("sidebar-btn-active");
        
        // Add active class to clicked button based on title
        switch (title) {
            case "Dashboard": if (dashboardBtn != null) dashboardBtn.getStyleClass().add("sidebar-btn-active"); break;
            case "Thesis Grid": if (thesisGridBtn != null) thesisGridBtn.getStyleClass().add("sidebar-btn-active"); break;
            case "Import/Export": if (importExportBtn != null) importExportBtn.getStyleClass().add("sidebar-btn-active"); break;
            case "Settings": if (settingsBtn != null) settingsBtn.getStyleClass().add("sidebar-btn-active"); break;
        }
    }
    
    /**
     * Navigate to Thesis Grid and apply email status filter
     * @param emailType One of: "registration", "submission", "deadline"
     */
    public void showThesisGridWithEmailFilter(String emailType) {
        // First, switch to Thesis Grid
        switchContent("Thesis Grid", "Filtered by pending " + emailType + " email", false);
        
        // Then apply the email filter
        Platform.runLater(() -> {
            ThesisGridController gridController = ThesisGridController.getInstance();
            if (gridController != null) {
                gridController.applyEmailStatusFilter(emailType);
            }
        });
    }
    
    /**
     * Navigate to Thesis Grid and apply thesis status filter
     * @param status One of: "completed", "in_progress", "in_review"
     */
    public void showThesisGridWithStatusFilter(String status) {
        String statusLabel = status.replace("_", " ");
        // First, switch to Thesis Grid
        switchContent("Thesis Grid", "Filtered by " + statusLabel + " theses", false);
        
        // Then apply the status filter
        Platform.runLater(() -> {
            ThesisGridController gridController = ThesisGridController.getInstance();
            if (gridController != null) {
                gridController.applyThesisStatusFilter(status);
            }
        });
    }
    
    /**
     * Navigate to Thesis Grid and apply deadline filter
     * @param deadlineType One of: "upcoming", "overdue"
     */
    public void showThesisGridWithDeadlineFilter(String deadlineType) {
        // First, switch to Thesis Grid
        switchContent("Thesis Grid", "Filtered by " + deadlineType + " theses", false);
        
        // Then apply the deadline filter
        Platform.runLater(() -> {
            ThesisGridController gridController = ThesisGridController.getInstance();
            if (gridController != null) {
                gridController.applyDeadlineFilter(deadlineType);
            }
        });
    }
    
    @FXML
    private void handleLogout() {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle(i18n.getString("main.logout.title"));
        confirm.setHeaderText(i18n.getString("main.logout.header"));
        confirm.setContentText(i18n.getString("main.logout.message"));
        FontSizeManager.getInstance().applyToAlert(confirm);
        
        confirm.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                // Clear session
                SessionManager.getInstance().logout();
                
                // Return to login screen
                try {
                    FXMLLoader loader = new FXMLLoader(getClass().getResource("/ui/login.fxml"));
                    loader.setResources(i18n.getBundle());
                    Parent root = loader.load();
                    
                    Stage stage = (Stage) logoutBtn.getScene().getWindow();
                    Scene scene = new Scene(root, 500, 700);
                    scene.getStylesheets().add(getClass().getResource("/styles/main.css").toExternalForm());
                    
                    stage.setScene(scene);
                    stage.setTitle("TMT - " + i18n.getString("login.button"));
                    stage.setResizable(false);
                    stage.centerOnScreen();
                } catch (IOException e) {
                    LogManager.logSystemError("Unexpected error", e);
                    statusLabel.setText(i18n.getString("login.error.general"));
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
                scannerConnectBtn.setText(newVal ? i18n.getString("main.scanner.button.disconnect") : i18n.getString("main.scanner.button.connect"));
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
            statusLabel.setText(i18n.getString("main.scanner.status.disconnected"));
        } else {
            // Show port selection dialog
            java.util.List<String> portNames = scanner.getAvailablePorts();
            
            if (portNames.isEmpty()) {
                app.services.DesktopNotificationService.getInstance()
                    .notifyImportExport(i18n.getString("notification.qrscanner.title"), "warning", 
                        i18n.getString("main.scanner.status.nodevice"));
                return;
            }
            
            ChoiceDialog<String> dialog = new ChoiceDialog<>(portNames.get(0), portNames);
            
            dialog.setTitle(i18n.getString("main.scanner.dialog.title"));
            dialog.setHeaderText(i18n.getString("main.scanner.dialog.header"));
            dialog.setContentText(i18n.getString("main.scanner.dialog.content"));
            
            dialog.showAndWait().ifPresent(portName -> {
                boolean connected = scanner.connect(portName);
                if (connected) {
                    statusLabel.setText(i18n.getString("main.scanner.status.connected", portName));
                    app.services.DesktopNotificationService.getInstance()
                        .notifyImportExport(i18n.getString("notification.qrscanner.title"), "success", 
                            i18n.getString("notification.qrscanner.connected", portName));
                } else {
                    app.services.DesktopNotificationService.getInstance()
                        .notifyImportExport(i18n.getString("notification.qrscanner.title"), "failed", 
                            i18n.getString("notification.qrscanner.error", portName));
                }
            });
        }
    }
    
    private void showScannedDataDialog(String rawData) {
        ScannedDataDialog dialog = new ScannedDataDialog(rawData);
        dialog.showAndWait().ifPresent(thesis -> {
            if (thesis != null) {
                saveScannedThesis(thesis);
            }
        });
    }
    
    /**
     * Save thesis from scanned QR data to database
     */
    private void saveScannedThesis(Thesis thesis) {
        ThesisService thesisService = new ThesisService();
        
        // Validate required fields
        if (!validateRequiredFields(thesis)) {
            return;
        }
        
        try {
            // Check for duplicate
            if (ThesisValidation.existsDuplicate(
                    thesis.getStudentId(), 
                    thesis.getDegree(), 
                    thesis.getFieldOfStudy(), 
                    thesis.getSubmittedDate(), 
                    null)) {
                Alert alert = new Alert(Alert.AlertType.ERROR);
                alert.setTitle(i18n.getString("main.duplicate.title"));
                alert.setHeaderText(i18n.getString("main.duplicate.header"));
                alert.setContentText(i18n.getString("main.duplicate.message"));
                alert.showAndWait();
                return;
            }
            
            // Save to database
            thesisService.save(thesis);
            
            statusLabel.setText(i18n.getString("main.thesis.saved", thesis.getStudentId()));
            
            app.services.DesktopNotificationService.getInstance()
                .notifyImportExport(i18n.getString("notification.qrscanner.title"), "success", 
                    i18n.getString("notification.qrscanner.saved", thesis.getName() + " " + thesis.getSurname()));
            
            // Refresh thesis grid if it's currently showing
            ThesisGridController gridController = ThesisGridController.getInstance();
            if (gridController != null) {
                gridController.refreshData();
            }
            
        } catch (Exception e) {
            LogManager.logSystemError("Error saving scanned thesis: ", e);
            LogManager.logSystemError("Unexpected error", e);
            
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle(i18n.getString("main.scan.save.error.title"));
            alert.setHeaderText(i18n.getString("main.scan.save.error.header"));
            alert.setContentText(i18n.getString("main.scan.save.error.content", e.getMessage()));
            alert.setResizable(true);
            alert.showAndWait();
            
            statusLabel.setText(i18n.getString("main.scan.save.error.status"));
        }
    }
    
    /**
     * Validate required fields for thesis using centralized validation
     */
    private boolean validateRequiredFields(Thesis thesis) {
        StringBuilder errors = new StringBuilder();
        String error;
        
        // Validate all required fields using ThesisValidation
        error = ThesisValidation.validateStudentId(thesis.getStudentId(), true);
        if (error != null) errors.append("• ").append(error).append("\n");
        
        error = ThesisValidation.validateFirstName(thesis.getName(), true);
        if (error != null) errors.append("• ").append(error).append("\n");
        
        error = ThesisValidation.validateSurname(thesis.getSurname(), true);
        if (error != null) errors.append("• ").append(error).append("\n");
        
        error = ThesisValidation.validateUniversityEmail(thesis.getUniEmail(), true);
        if (error != null) errors.append("• ").append(error).append("\n");
        
        error = ThesisValidation.validateDateOfBirth(thesis.getDob(), true);
        if (error != null) errors.append("• ").append(error).append("\n");
        
        error = ThesisValidation.validateBirthPlace(thesis.getBirthPlace(), true);
        if (error != null) errors.append("• ").append(error).append("\n");
        
        error = ThesisValidation.validateDegree(thesis.getDegree(), true);
        if (error != null) errors.append("• ").append(error).append("\n");
        
        error = ThesisValidation.validateFieldOfStudy(thesis.getFieldOfStudy(), true);
        if (error != null) errors.append("• ").append(error).append("\n");
        
        error = ThesisValidation.validateExaminationRegulations(thesis.getExaminationRegulations(), true);
        if (error != null) errors.append("• ").append(error).append("\n");
        
        error = ThesisValidation.validateExaminer(thesis.getExaminer(), true);
        if (error != null) errors.append("• ").append(error).append("\n");
        
        error = ThesisValidation.validateReviewer(thesis.getReviewer(), true);
        if (error != null) errors.append("• ").append(error).append("\n");
        
        error = ThesisValidation.validateTitle(thesis.getTitle(), true);
        if (error != null) errors.append("• ").append(error).append("\n");
        
        error = ThesisValidation.validateStartDate(thesis.getStartDate(), true);
        if (error != null) errors.append("• ").append(error).append("\n");
        
        if (errors.length() > 0) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle(i18n.getString("dialog.scan.validation.title"));
            alert.setHeaderText(i18n.getString("main.scan.validation.header"));
            alert.setContentText(i18n.getString("main.scan.validation.content", errors.toString()));
            alert.setResizable(true);
            alert.showAndWait();
            return false;
        }
        
        return true;
    }
}
