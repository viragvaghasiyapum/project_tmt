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
import javafx.scene.layout.StackPane;
import javafx.animation.Timeline;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Interpolator;
import javafx.application.Platform;
import javafx.stage.Stage;
import javafx.util.Duration;
import javafx.scene.CacheHint;
import javafx.scene.control.ContentDisplay;
import javafx.scene.Node;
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
    @FXML private StackPane thesisGridHost;
    @FXML private StackPane importExportHost;
    @FXML private StackPane settingsHost;
    
    // Status bar components
    @FXML private Label statusLabel;
    @FXML private Label recordCountLabel;
    @FXML private Label currentUserLabel;
    @FXML private Button logoutBtn;
    
    // Scanner components
    @FXML private Label scannerStatusLabel;
    @FXML private Button scannerConnectBtn;
    
    private boolean sidebarCollapsed = false;
    private boolean sidebarAnimating = false;
    private boolean contentSwitchAnimating = false;
    private Node activeContentNode;
    private final double SIDEBAR_EXPANDED_WIDTH = 270.0;
    private final double SIDEBAR_COLLAPSED_WIDTH = 60.0;
    private static final Duration SIDEBAR_ANIMATION_DURATION = Duration.millis(260);
    private static final Interpolator SIDEBAR_INTERPOLATOR = Interpolator.SPLINE(0.2, 0.0, 0.2, 1.0);
    private static final Duration CONTENT_FADE_OUT_DURATION = Duration.millis(90);
    private static final Duration CONTENT_FADE_IN_DURATION = Duration.millis(140);
    private static final String THESIS_GRID_FXML = "/ui/thesis-grid.fxml";
    private static final String IMPORT_EXPORT_FXML = "/ui/import-export.fxml";
    private static final String SETTINGS_FXML = "/ui/settings.fxml";
    
    // Menu toggle icons
    private Image menuIcon;
    private Image closeIcon;

    private String dashboardNavText;
    private String thesisGridNavText;
    private String importExportNavText;
    private String settingsNavText;
    
    private I18nManager i18n;
    
    public MainController() {
        instance = this;
    }
    
    public static MainController getInstance() {
        return instance;
    }
    
    public void initialize() {
        i18n = I18nManager.getInstance();

        dashboardNavText = " " + i18n.getString("main.navigation.dashboard");
        thesisGridNavText = " " + i18n.getString("main.navigation.thesisgrid");
        importExportNavText = " " + i18n.getString("main.navigation.importexport");
        settingsNavText = " " + i18n.getString("main.navigation.settings");
        setSidebarExpandedText();
        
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
        activeContentNode = dashboardContent;
        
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
        if (sidebarAnimating) {
            return;
        }

        sidebarAnimating = true;
        sidebarCollapsed = !sidebarCollapsed;
        
        // Update menu toggle icon (fixed: reversed logic)
        if (menuToggleBtn.getGraphic() instanceof ImageView) {
            ImageView iconView = (ImageView) menuToggleBtn.getGraphic();
            iconView.setImage(sidebarCollapsed ? menuIcon : closeIcon);
        }

        if (sidebarCollapsed) {
            setSidebarCollapsedText();
            setSidebarButtonsGraphicOnly(true);
            if (logoLabel != null) {
                logoLabel.setOpacity(0.0);
                logoLabel.setVisible(false);
                logoLabel.setManaged(false);
            }
        } else {
            setSidebarExpandedText();
            setSidebarButtonsGraphicOnly(false);
            if (logoLabel != null) {
                logoLabel.setOpacity(0.0);
                logoLabel.setVisible(false);
                logoLabel.setManaged(false);
            }
        }

        double currentWidth = sidebar.getWidth() > 0 ? sidebar.getWidth() : sidebar.getPrefWidth();
        double targetWidth = sidebarCollapsed ? SIDEBAR_COLLAPSED_WIDTH : SIDEBAR_EXPANDED_WIDTH;

        sidebar.setCache(true);
        sidebar.setCacheHint(CacheHint.SPEED);

        Timeline timeline = new Timeline(
            new KeyFrame(Duration.ZERO,
                new KeyValue(sidebar.prefWidthProperty(), currentWidth)
            ),
            new KeyFrame(SIDEBAR_ANIMATION_DURATION,
                new KeyValue(sidebar.prefWidthProperty(), targetWidth, SIDEBAR_INTERPOLATOR)
            )
        );

        timeline.setOnFinished(e -> {
            if (sidebarCollapsed) {
                if (logoLabel != null) {
                    logoLabel.setVisible(false);
                    logoLabel.setManaged(false);
                }
            } else if (logoLabel != null) {
                logoLabel.setVisible(true);
                logoLabel.setManaged(true);
                logoLabel.setOpacity(1.0);
            }

            sidebar.setCache(false);
            sidebarAnimating = false;
        });

        timeline.play();
    }

    private void setSidebarExpandedText() {
        dashboardBtn.setText(dashboardNavText);
        thesisGridBtn.setText(thesisGridNavText);
        importExportBtn.setText(importExportNavText);
        settingsBtn.setText(settingsNavText);
    }

    private void setSidebarCollapsedText() {
        dashboardBtn.setText("");
        thesisGridBtn.setText("");
        importExportBtn.setText("");
        settingsBtn.setText("");
    }

    private void setSidebarButtonsGraphicOnly(boolean graphicOnly) {
        ContentDisplay mode = graphicOnly ? ContentDisplay.GRAPHIC_ONLY : ContentDisplay.LEFT;
        dashboardBtn.setContentDisplay(mode);
        thesisGridBtn.setContentDisplay(mode);
        importExportBtn.setContentDisplay(mode);
        settingsBtn.setContentDisplay(mode);
    }
    
    // Navigation methods
    @FXML private void showDashboard() { switchContent("Dashboard", i18n.getString("main.status.dashboard"), true); }
    @FXML private void showThesisGrid() { switchContent("Thesis Grid", i18n.getString("main.status.thesisgrid"), false); }
    @FXML private void showImportExport() { switchContent("Import/Export", i18n.getString("main.status.importexport"), false); }
    @FXML private void showSettings() { switchContent("Settings", i18n.getString("main.status.settings"), false); }
    
    private void switchContent(String title, String status, boolean showDashboard) {
        statusLabel.setText(status);

        Node targetNode = resolveTargetContentNode(title, showDashboard);
        if (targetNode == null) {
            return;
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

        if (contentSwitchAnimating) {
            return;
        }

        if (activeContentNode == null) {
            activeContentNode = findCurrentVisibleContentNode();
        }

        if (activeContentNode == targetNode) {
            runPostSwitchActions(title, showDashboard);
            return;
        }

        animateContentSwitch(targetNode, () -> runPostSwitchActions(title, showDashboard));
    }

    private Node resolveTargetContentNode(String title, boolean showDashboard) {
        if (showDashboard) {
            return dashboardContent;
        }
        if ("Thesis Grid".equals(title)) {
            ensureLazyContentLoaded(thesisGridHost, THESIS_GRID_FXML);
            return thesisGridHost != null && !thesisGridHost.getChildren().isEmpty() ? thesisGridHost : null;
        }
        if ("Import/Export".equals(title)) {
            ensureLazyContentLoaded(importExportHost, IMPORT_EXPORT_FXML);
            return importExportHost != null && !importExportHost.getChildren().isEmpty() ? importExportHost : null;
        }
        if ("Settings".equals(title)) {
            ensureLazyContentLoaded(settingsHost, SETTINGS_FXML);
            return settingsHost != null && !settingsHost.getChildren().isEmpty() ? settingsHost : null;
        }
        return null;
    }

    private Node findCurrentVisibleContentNode() {
        if (dashboardContent != null && dashboardContent.isVisible()) {
            return dashboardContent;
        }
        if (thesisGridHost != null && thesisGridHost.isVisible()) {
            return thesisGridHost;
        }
        if (importExportHost != null && importExportHost.isVisible()) {
            return importExportHost;
        }
        if (settingsHost != null && settingsHost.isVisible()) {
            return settingsHost;
        }
        return dashboardContent;
    }

    private void ensureLazyContentLoaded(StackPane host, String fxmlPath) {
        if (host == null || !host.getChildren().isEmpty()) {
            return;
        }

        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlPath));
            loader.setResources(i18n.getBundle());
            Parent content = loader.load();
            host.getChildren().setAll(content);
        } catch (IOException e) {
            LogManager.logSystemError("Failed to lazy-load content: " + fxmlPath, e);
            if (statusLabel != null) {
                statusLabel.setText("Failed to load view: " + fxmlPath);
            }
        }
    }

    private void animateContentSwitch(Node targetNode, Runnable onFinished) {
        contentSwitchAnimating = true;
        Node currentNode = activeContentNode;

        if (currentNode == null) {
            setContentVisibility(targetNode, true);
            targetNode.setOpacity(0.0);
            Timeline fadeInOnly = new Timeline(
                new KeyFrame(Duration.ZERO, new KeyValue(targetNode.opacityProperty(), 0.0)),
                new KeyFrame(CONTENT_FADE_IN_DURATION, new KeyValue(targetNode.opacityProperty(), 1.0, Interpolator.EASE_OUT))
            );
            fadeInOnly.setOnFinished(e -> {
                activeContentNode = targetNode;
                contentSwitchAnimating = false;
                onFinished.run();
            });
            fadeInOnly.play();
            return;
        }

        Timeline fadeOut = new Timeline(
            new KeyFrame(Duration.ZERO, new KeyValue(currentNode.opacityProperty(), currentNode.getOpacity())),
            new KeyFrame(CONTENT_FADE_OUT_DURATION, new KeyValue(currentNode.opacityProperty(), 0.0, Interpolator.EASE_BOTH))
        );

        fadeOut.setOnFinished(e -> {
            setContentVisibility(currentNode, false);

            setContentVisibility(targetNode, true);
            targetNode.setOpacity(0.0);

            Timeline fadeIn = new Timeline(
                new KeyFrame(Duration.ZERO, new KeyValue(targetNode.opacityProperty(), 0.0)),
                new KeyFrame(CONTENT_FADE_IN_DURATION, new KeyValue(targetNode.opacityProperty(), 1.0, Interpolator.EASE_OUT))
            );

            fadeIn.setOnFinished(e2 -> {
                activeContentNode = targetNode;
                contentSwitchAnimating = false;
                onFinished.run();
            });

            fadeIn.play();
        });

        fadeOut.play();
    }

    private void setContentVisibility(Node node, boolean visible) {
        if (node == null) {
            return;
        }
        node.setVisible(visible);
        node.setManaged(visible);
        if (!visible) {
            node.setOpacity(1.0);
        }
    }

    private void runPostSwitchActions(String title, boolean showDashboard) {
        if (showDashboard) {
            if (DashboardController.getInstance() != null) {
                DashboardController.getInstance().refresh();
            }
            return;
        }

        if ("Settings".equals(title) && SettingsController.getInstance() != null) {
            SettingsController.getInstance().reloadSettings();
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
