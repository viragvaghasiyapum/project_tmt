package app.ui.controllers;

import app.Main;
import javafx.fxml.FXML;
import app.config.LogManager;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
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
import javafx.beans.value.ChangeListener;
import javafx.scene.control.ContentDisplay;
import javafx.scene.Node;
import java.io.IOException;
import app.services.QRScannerService;
import app.services.ConfigService;
import app.services.QrImportService;
import app.services.QrPayloadParser;
import app.entities.Thesis;
import app.config.SessionManager;
import app.ui.dialogs.ScannedDataDialog;
import app.ui.FontSizeManager;
import app.ui.InAppAlerts;
import app.ui.SystemTrayService;
import app.ui.SvgIcon;
import app.utils.I18nManager;
import app.utils.ThesisValidation;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class MainController {

    private static MainController instance;
    
    // Sidebar components
    @FXML private VBox sidebar;
    @FXML private Button menuToggleBtn;
    @FXML private SvgIcon menuIconView;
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
    @FXML private Label userAvatarLabel;
    @FXML private Label userRoleBadge;
    @FXML private Button logoutBtn;
    
    // Scanner components
    @FXML private Label scannerStatusLabel;
    @FXML private javafx.scene.layout.Region scannerStatusDot;
    @FXML private Button scannerConnectBtn;
    private ChangeListener<String> scannerStatusListener;
    private ChangeListener<Boolean> scannerConnectedListener;
    private ChangeListener<Boolean> scannerDetectedListener;
    
    private boolean sidebarCollapsed = false;
    private boolean sidebarAnimating = false;
    private boolean contentSwitchAnimating = false;
    private Node activeContentNode;
    private SettingsController settingsController;
    private final double SIDEBAR_EXPANDED_WIDTH = 270.0;
    private final double SIDEBAR_COLLAPSED_WIDTH = 60.0;
    private static final Duration SIDEBAR_ANIMATION_DURATION = Duration.millis(260);
    private static final Interpolator SIDEBAR_INTERPOLATOR = Interpolator.SPLINE(0.2, 0.0, 0.2, 1.0);
    private static final Duration CONTENT_FADE_OUT_DURATION = Duration.millis(90);
    private static final Duration CONTENT_FADE_IN_DURATION = Duration.millis(140);
    private static final String THESIS_GRID_FXML = "/ui/thesis-grid.fxml";
    private static final String IMPORT_EXPORT_FXML = "/ui/import-export.fxml";
    private static final String SETTINGS_FXML = "/ui/settings.fxml";
    private static final String VIEW_DASHBOARD = "dashboard";
    private static final String VIEW_THESIS_GRID = "thesis-grid";
    private static final String VIEW_IMPORT_EXPORT = "import-export";
    private static final String VIEW_SETTINGS = "settings";
    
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
        
        // Set mainController reference in DashboardController for navigation
        if (dashboardContentController != null) {
            dashboardContentController.setMainController(this);
        }
        
        updateUserDisplay();
        setupScanner();
        activeContentNode = dashboardContent;
        
        // Apply font sizes to all UI elements
        Platform.runLater(() -> {
            if (contentArea.getScene() != null) {
                FontSizeManager.getInstance().applyFontSizes(contentArea.getScene().getRoot());
            }
        });
    }
    
    private void updateUserDisplay() {
        if (SessionManager.getInstance().isLoggedIn()) {
            String username = SessionManager.getInstance().getCurrentUsername();
            String role = SessionManager.getInstance().getCurrentUserRole();
            currentUserLabel.setText(username);
            userAvatarLabel.setText(initialOf(username));
            userRoleBadge.setText(prettyRole(role));
            boolean hasRole = role != null && !role.isBlank();
            userRoleBadge.setVisible(hasRole);
            userRoleBadge.setManaged(hasRole);
        } else {
            currentUserLabel.setText(i18n.getString("common.guest"));
            userAvatarLabel.setText("?");
            userRoleBadge.setVisible(false);
            userRoleBadge.setManaged(false);
        }
    }

    /** First letter of the username, upper-cased, for the avatar circle. */
    private String initialOf(String name) {
        return (name == null || name.isBlank()) ? "?" : name.trim().substring(0, 1).toUpperCase();
    }

    /** Turn a stored role like "ADMIN" into a friendly "Admin" for the role pill. */
    private String prettyRole(String role) {
        if (role == null || role.isBlank()) {
            return "";
        }
        String r = role.trim().toLowerCase();
        return Character.toUpperCase(r.charAt(0)) + r.substring(1);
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
        if (menuIconView != null) {
            menuIconView.setIcon(sidebarCollapsed ? "menu" : "close-clear");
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
    @FXML private void showDashboard() { switchContent(VIEW_DASHBOARD, i18n.getString("main.status.dashboard"), true); }
    @FXML private void showThesisGrid() { switchContent(VIEW_THESIS_GRID, i18n.getString("main.status.thesisgrid"), false); }
    @FXML private void showImportExport() { switchContent(VIEW_IMPORT_EXPORT, i18n.getString("main.status.importexport"), false); }
    @FXML private void showSettings() { switchContent(VIEW_SETTINGS, i18n.getString("main.status.settings"), false); }
    
    private boolean switchContent(String viewKey, String status, boolean showDashboard) {
        if (contentSwitchAnimating) return false;
        var previousLocale = i18n.getCurrentLocale();
        if (!VIEW_SETTINGS.equals(viewKey) && !confirmSettingsNavigationAway()) return false;
        if (!previousLocale.equals(i18n.getCurrentLocale())) {
            reloadForLanguageChange(viewKey);
            return true;
        }
        statusLabel.setText(status);

        Node targetNode = resolveTargetContentNode(viewKey, showDashboard);
        if (targetNode == null) {
            return false;
        }
        
        // Update active button styling - remove active class from all buttons
        if (dashboardBtn != null) dashboardBtn.getStyleClass().removeAll("sidebar-btn-active");
        if (thesisGridBtn != null) thesisGridBtn.getStyleClass().removeAll("sidebar-btn-active");
        if (importExportBtn != null) importExportBtn.getStyleClass().removeAll("sidebar-btn-active");
        if (settingsBtn != null) settingsBtn.getStyleClass().removeAll("sidebar-btn-active");
        
        // Add active class to clicked button based on title
        switch (viewKey) {
            case VIEW_DASHBOARD: if (dashboardBtn != null) dashboardBtn.getStyleClass().add("sidebar-btn-active"); break;
            case VIEW_THESIS_GRID: if (thesisGridBtn != null) thesisGridBtn.getStyleClass().add("sidebar-btn-active"); break;
            case VIEW_IMPORT_EXPORT: if (importExportBtn != null) importExportBtn.getStyleClass().add("sidebar-btn-active"); break;
            case VIEW_SETTINGS: if (settingsBtn != null) settingsBtn.getStyleClass().add("sidebar-btn-active"); break;
        }

        if (contentSwitchAnimating) {
            return false;
        }

        if (activeContentNode == null) {
            activeContentNode = findCurrentVisibleContentNode();
        }

        if (activeContentNode == targetNode) {
            runPostSwitchActions(viewKey, showDashboard);
            return true;
        }

        animateContentSwitch(targetNode, () -> runPostSwitchActions(viewKey, showDashboard));
        return true;
    }

    public boolean confirmSettingsNavigationAway() {
        return settingsController == null || !settingsHost.isVisible()
            || settingsController.confirmNavigationAway();
    }

    private Node resolveTargetContentNode(String viewKey, boolean showDashboard) {
        if (showDashboard) {
            return dashboardContent;
        }
        if (VIEW_THESIS_GRID.equals(viewKey)) {
            ensureLazyContentLoaded(thesisGridHost, THESIS_GRID_FXML);
            return thesisGridHost != null && !thesisGridHost.getChildren().isEmpty() ? thesisGridHost : null;
        }
        if (VIEW_IMPORT_EXPORT.equals(viewKey)) {
            ensureLazyContentLoaded(importExportHost, IMPORT_EXPORT_FXML);
            return importExportHost != null && !importExportHost.getChildren().isEmpty() ? importExportHost : null;
        }
        if (VIEW_SETTINGS.equals(viewKey)) {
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
            if (SETTINGS_FXML.equals(fxmlPath)) settingsController = loader.getController();
        } catch (IOException e) {
            LogManager.logSystemError("Failed to lazy-load content: " + fxmlPath, e);
            if (statusLabel != null) {
                statusLabel.setText(i18n.getString("main.status.view.load.failed", fxmlPath));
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

    private void runPostSwitchActions(String viewKey, boolean showDashboard) {
        if (showDashboard) {
            if (DashboardController.getInstance() != null) {
                DashboardController.getInstance().refresh();
            }
            return;
        }

        if (VIEW_SETTINGS.equals(viewKey) && settingsController != null) {
            settingsController.reloadSettings();
        }
    }
    
    /**
     * Navigate to Thesis Grid and apply email status filter
     * @param emailType One of: "registration", "submission", "deadline"
     */
    public void showThesisGridWithEmailFilter(String emailType) {
        // First, switch to Thesis Grid
        if (!switchContent(VIEW_THESIS_GRID, "Filtered by pending " + emailType + " email", false)) return;
        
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
     * @param status One of: "active", "under_review", "completed"
     */
    public void showThesisGridWithStatusFilter(String status) {
        String statusLabel = status.replace("_", " ");
        // First, switch to Thesis Grid
        if (!switchContent(VIEW_THESIS_GRID, "Filtered by " + statusLabel + " theses", false)) return;
        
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
        if (!switchContent(VIEW_THESIS_GRID, "Filtered by " + deadlineType + " theses", false)) return;
        
        // Then apply the deadline filter
        Platform.runLater(() -> {
            ThesisGridController gridController = ThesisGridController.getInstance();
            if (gridController != null) {
                gridController.applyDeadlineFilter(deadlineType);
            }
        });
    }

    /** Open upcoming thesis starts with pending registration emails, sorted by start date. */
    public void showThesisGridWithUpcomingStartFilter() {
        if (!switchContent(VIEW_THESIS_GRID, "Upcoming thesis starts", false)) return;

        Platform.runLater(() -> {
            ThesisGridController gridController = ThesisGridController.getInstance();
            if (gridController != null) {
                gridController.applyUpcomingStartFilter();
            }
        });
    }

    /** Reloads the main FXML with the current resource bundle and returns to Settings. */
    public void reloadForLanguageChange() {
        reloadForLanguageChange(VIEW_SETTINGS);
    }

    private void reloadForLanguageChange(String targetView) {
        try {
            Stage stage = (Stage) contentArea.getScene().getWindow();
            disposeScannerBindings();
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/ui/main.fxml"));
            loader.setResources(i18n.getBundle());
            Parent root = loader.load();

            Scene scene = stage.getScene();
            scene.setRoot(root);
            Main.applyPlatformSceneTweaks(scene);
            stage.setTitle("TMT");

            MainController refreshedController = loader.getController();
            Platform.runLater(() -> {
                switch (targetView) {
                    case VIEW_DASHBOARD -> refreshedController.showDashboard();
                    case VIEW_THESIS_GRID -> refreshedController.showThesisGrid();
                    case VIEW_IMPORT_EXPORT -> refreshedController.showImportExport();
                    default -> refreshedController.showSettings();
                }
            });
        } catch (IOException exception) {
            LogManager.logSystemError("Failed to reload interface after language change", exception);
            setupScanner();
            InAppAlerts.error(
                contentArea,
                i18n.getString("settings.title"),
                i18n.getString("notification.settings.language.reload.failed")
            );
        }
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
                if (!confirmSettingsNavigationAway()) return;
                disposeScannerBindings();
                // Clear session
                SessionManager.getInstance().logout();
                
                // Return to login screen
                try {
                    FXMLLoader loader = new FXMLLoader(getClass().getResource("/ui/login.fxml"));
                    loader.setResources(i18n.getBundle());
                    Parent root = loader.load();
                    
                    Stage stage = (Stage) logoutBtn.getScene().getWindow();
                    Scene scene = new Scene(root, 500, 700);
                    Main.applyPlatformSceneTweaks(scene);
                    scene.getStylesheets().add(getClass().getResource("/styles/main.css").toExternalForm());

                    // The dashboard raises the stage minimum size to 800x600.
                    // Restore the startup window constraints before showing login again.
                    stage.setMaximized(false);
                    stage.setMinWidth(0);
                    stage.setMinHeight(0);
                    stage.setResizable(false);
                    stage.setScene(scene);
                    stage.sizeToScene();
                    stage.setTitle("TMT - " + i18n.getString("login.button"));
                    stage.centerOnScreen();
                } catch (IOException e) {
                    LogManager.logSystemError("Unexpected error in main window", e);
                    statusLabel.setText(i18n.getString("login.error.general"));
                }
            }
        });
    }

    // QR Scanner Methods
    
    private void setupScanner() {
        QRScannerService scanner = QRScannerService.getInstance();
        disposeScannerBindings();
        
        // Bind scanner status to UI (ensure updates happen on JavaFX thread)
        scannerStatusListener = (obs, oldVal, newVal) -> {
            Platform.runLater(() -> {
                scannerStatusLabel.setText(localizeScannerStatus(newVal));
                updateScannerStatusStyle(newVal);
            });
        };
        scanner.statusProperty().addListener(scannerStatusListener);
        
        // Update connect button based on connection state (ensure updates happen on JavaFX thread)
        scannerConnectedListener = (obs, oldVal, newVal) -> {
            Platform.runLater(() -> {
                scannerConnectBtn.setText(newVal ? i18n.getString("main.scanner.button.disconnect") : i18n.getString("main.scanner.button.connect"));
            });
        };
        scanner.connectedProperty().addListener(scannerConnectedListener);

        scannerDetectedListener = (obs, oldVal, detected) -> Platform.runLater(() -> {
            if (!scanner.isConnected() && !detected) {
                scannerStatusLabel.setText(i18n.getString("main.scanner.status.disconnected"));
                updateScannerStatusStyle("Disconnected");
            }
        });
        scanner.deviceDetectedProperty().addListener(scannerDetectedListener);
        
        // Set up callback for scanned data
        scanner.setOnDataReceived(this::showScannedDataDialog);
        scanner.setOnDecodingError(() -> {
            SystemTrayService.getInstance().restore();
            InAppAlerts.error(scannerConnectBtn,
                i18n.getString("notification.qrscanner.title"),
                i18n.getString("main.scan.encoding.error"));
        });
        scannerStatusLabel.setText(localizeScannerStatus(scanner.statusProperty().get()));
        updateScannerStatusStyle(scanner.statusProperty().get());
        scannerConnectBtn.setText(scanner.isConnected()
            ? i18n.getString("main.scanner.button.disconnect")
            : i18n.getString("main.scanner.button.connect"));
        scanner.startMonitoring();
    }

    private void disposeScannerBindings() {
        QRScannerService scanner = QRScannerService.getInstance();
        if (scannerStatusListener != null) {
            scanner.statusProperty().removeListener(scannerStatusListener);
            scannerStatusListener = null;
        }
        if (scannerConnectedListener != null) {
            scanner.connectedProperty().removeListener(scannerConnectedListener);
            scannerConnectedListener = null;
        }
        if (scannerDetectedListener != null) {
            scanner.deviceDetectedProperty().removeListener(scannerDetectedListener);
            scannerDetectedListener = null;
        }
        scanner.setOnDataReceived(null);
        scanner.setOnDecodingError(null);
    }

    private String localizeScannerStatus(String status) {
        if (status == null || status.startsWith("Disconnected")) {
            return i18n.getString("main.scanner.status.disconnected");
        }
        if (status.startsWith("Device detected")) {
            return i18n.getString("main.scanner.status.detected");
        }
        if (status.startsWith("Connected to ")) {
            return i18n.getString("main.scanner.status.connected", status.substring("Connected to ".length()));
        }
        if (status.startsWith("Scanning")) {
            return i18n.getString("main.scanner.status.scanning");
        }
        if (status.startsWith("Ready")) {
            return i18n.getString("main.scanner.status.ready");
        }
        return status;
    }
    
    private void updateScannerStatusStyle(String status) {
        scannerStatusLabel.getStyleClass().removeAll(
            "scanner-status-disconnected",
            "scanner-status-connected",
            "scanner-status-scanning"
        );
        if (scannerStatusDot != null) {
            scannerStatusDot.getStyleClass().removeAll(
                "scanner-status-disconnected",
                "scanner-status-connected",
                "scanner-status-scanning"
            );
        }

        String statusClass = null;
        if (status.contains("Disconnected")) {
            statusClass = "scanner-status-disconnected";
        } else if (status.contains("Scanning") || status.contains("Ready") || status.contains("Device detected")) {
            statusClass = "scanner-status-scanning";
        } else if (status.contains("Connected")) {
            statusClass = "scanner-status-connected";
        }

        if (statusClass != null) {
            scannerStatusLabel.getStyleClass().add(statusClass);
            if (scannerStatusDot != null) {
                scannerStatusDot.getStyleClass().add(statusClass);
            }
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
            portNames.removeIf(QRScannerService::isPlaceholderPortLabel);
            
            if (portNames.isEmpty()) {
                InAppAlerts.warning(
                    scannerConnectBtn,
                    i18n.getString("notification.qrscanner.title"),
                    i18n.getString("main.scanner.status.nodevice")
                );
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
                    InAppAlerts.error(
                        scannerConnectBtn,
                        i18n.getString("notification.qrscanner.title"),
                        i18n.getString("notification.qrscanner.error", portName)
                    );
                }
            });
        }
    }
    
    private void showScannedDataDialog(String rawData) {
        QrPayloadParser.QrParseResult parseResult = QrPayloadParser.parse(rawData);
        if (!parseResult.valid()) {
            showScannedDataReview(rawData, List.of());
            return;
        }

        QrImportService qrImportService = new QrImportService();
        Thesis thesis;
        try {
            thesis = QrImportService.createThesisFromFields(parseResult.fields());
            qrImportService.reconcileConfiguredValues(thesis);
        } catch (Exception exception) {
            LogManager.logSystemError("Failed to prepare scanned QR data", exception);
            showScannedDataReview(rawData, List.of(i18n.getString("main.scan.validation.mapping")));
            return;
        }

        Thesis duplicate = qrImportService.findDuplicate(thesis);
        if (duplicate != null) {
            showDuplicateQrError(thesis);
            return;
        }

        List<String> validationErrors = ThesisValidation.validateThesisData(thesis, false);
        boolean reviewBeforeImport = new ConfigService()
            .getBooleanSetting("review_qr_before_import", true);
        if (reviewBeforeImport || !validationErrors.isEmpty()) {
            showScannedDataReview(rawData, validationErrors);
            return;
        }

        saveScannedThesis(thesis, false);
    }

    private void showScannedDataReview(String rawData, List<String> validationErrors) {
        SystemTrayService.getInstance().restore();
        ScannedDataDialog dialog = new ScannedDataDialog(rawData, validationErrors);
        dialog.showAndWait().ifPresent(thesis -> {
            if (thesis != null) {
                saveScannedThesis(thesis, true);
            }
        });
    }
    
    /**
     * Save thesis from scanned QR data to database
     */
    private void saveScannedThesis(Thesis thesis, boolean confirmUnknownValues) {
        QrImportService qrImportService = new QrImportService();
        LinkedHashMap<String, String> unknownValues = qrImportService.reconcileConfiguredValues(thesis);

        if (qrImportService.findDuplicate(thesis) != null) {
            showDuplicateQrError(thesis);
            return;
        }

        if (confirmUnknownValues
            && !unknownValues.isEmpty()
            && !confirmUnknownQrValues(unknownValues)) {
            statusLabel.setText(i18n.getString("main.scan.import.cancelled"));
            return;
        }
        
        try {
            qrImportService.importAtomically(thesis, unknownValues);
            
            statusLabel.setText(i18n.getString("main.thesis.saved", thesis.getStudentId()));
            
            // Refresh thesis grid if it's currently showing
            ThesisGridController gridController = ThesisGridController.getInstance();
            if (gridController != null) {
                gridController.refreshData();
            }
            
        } catch (QrImportService.QrImportException exception) {
            if (exception.getFailure() == QrImportService.ImportFailure.DUPLICATE) {
                showDuplicateQrError(thesis);
            } else {
                showQrPersistenceError(exception);
            }
        } catch (Exception exception) {
            showQrPersistenceError(exception);
        }
    }

    private void showDuplicateQrError(Thesis thesis) {
        SystemTrayService.getInstance().restore();
        InAppAlerts.warning(
            scannerConnectBtn,
            i18n.getString("main.scan.duplicate.title"),
            i18n.getString(
                "main.scan.duplicate.content",
                thesis.getStudentId(),
                thesis.getDegree(),
                thesis.getFieldOfStudy()
            )
        );
        statusLabel.setText(i18n.getString("main.scan.duplicate.status", thesis.getStudentId()));
    }

    private void showQrPersistenceError(Exception exception) {
        SystemTrayService.getInstance().restore();
        LogManager.logSystemError("Failed to save thesis from scanned data", exception);
        InAppAlerts.error(
            scannerConnectBtn,
            i18n.getString("main.scan.save.error.header"),
            i18n.getString("main.scan.save.error.content")
        );
        statusLabel.setText(i18n.getString("main.scan.save.error.status"));
    }

    private boolean confirmUnknownQrValues(Map<String, String> unknownValues) {
        SystemTrayService.getInstance().restore();
        StringBuilder details = new StringBuilder(i18n.getString("main.scan.unknown.message"));
        details.append("\n\n");
        unknownValues.forEach((category, value) -> details
            .append("• ")
            .append(i18n.getString("main.scan.unknown.category." + category))
            .append(": ")
            .append(value)
            .append("\n"));

        ButtonType addAndImport = new ButtonType(
            i18n.getString("main.scan.unknown.add_and_import"),
            ButtonBar.ButtonData.OK_DONE
        );
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle(i18n.getString("main.scan.unknown.title"));
        alert.setHeaderText(i18n.getString("main.scan.unknown.header"));
        alert.setContentText(details.toString());
        alert.getButtonTypes().setAll(addAndImport, ButtonType.CANCEL);
        if (scannerConnectBtn.getScene() != null && scannerConnectBtn.getScene().getWindow().isShowing()) {
            alert.initOwner(scannerConnectBtn.getScene().getWindow());
        }
        FontSizeManager.getInstance().applyToAlert(alert);
        return alert.showAndWait().filter(addAndImport::equals).isPresent();
    }
}
