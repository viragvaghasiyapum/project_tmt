package app;

import javafx.application.Application;
import javafx.collections.ListChangeListener;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.text.Font;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.application.Platform;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.concurrent.CompletableFuture;
import app.services.DataInitializationService;
import app.services.FullTextSearchService;
import app.services.ConfigService;
import app.services.BackupSchedulerService;
import app.services.StartupPreferences;
import app.services.QRScannerService;
import app.ui.StageIconHelper;
import app.ui.SystemTrayService;
import app.ui.InAppAlerts;
import app.utils.I18nManager;
import app.config.HibernateUtil;
import app.config.LogManager;

public class Main extends Application {

    private static volatile CompletableFuture<Void> coreInitializationFuture =
        CompletableFuture.completedFuture(null);

    @Override
    public void start(Stage primaryStage) throws Exception {
        // Ensure UTF-8 encoding for European character support
        System.setProperty("file.encoding", "UTF-8");

        // Load bundled Source Sans 3 fonts for consistent cross-platform rendering.
        loadBundledFont("/fonts/SourceSans3-Regular.ttf");
        loadBundledFont("/fonts/SourceSans3-Italic.ttf");
        loadBundledFont("/fonts/SourceSans3-Medium.ttf");
        loadBundledFont("/fonts/SourceSans3-SemiBold.ttf");
        loadBundledFont("/fonts/SourceSans3-Bold.ttf");

        // Initialize i18n
        I18nManager i18n = I18nManager.getInstance();

        // Apply locale from lightweight startup cache to avoid DB work before UI appears.
        applyLocaleFromStartupCache(i18n);
        
        // Load login screen first with i18n support
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/ui/login.fxml"));
        loader.setResources(i18n.getBundle());
        Parent root = loader.load();
        Scene scene = new Scene(root, 500, 700);
        applyPlatformSceneTweaks(scene);
        
        // Load CSS stylesheet
        scene.getStylesheets().add(getClass().getResource("/styles/main.css").toExternalForm());
        
        StageIconHelper.applyAppIcon(primaryStage);
        registerGlobalStageIconPropagation();
        
        primaryStage.setTitle("TMT - " + i18n.getString("login.button"));
        primaryStage.setScene(scene);
        primaryStage.setResizable(false);
        primaryStage.centerOnScreen();
        primaryStage.show();

        // Defer heavy startup work so login appears immediately.
        startBackgroundInitialization();
        
        // Closing may hide the window; Quit in the tray always exits.
        primaryStage.setOnCloseRequest(event -> {
            if (!confirmSettingsNavigationAway()) {
                event.consume();
                return;
            }
            if (new ConfigService().getBooleanSetting("minimize_to_tray_on_close", false)) {
                event.consume();
                if (!SystemTrayService.getInstance().hide(primaryStage, this::quitFromTray)) {
                    InAppAlerts.warning(primaryStage.getScene().getRoot(),
                        i18n.getString("tray.unavailable.title"),
                        i18n.getString("tray.unavailable.message"));
                }
                return;
            }
            Platform.exit();
        });
    }

    private boolean confirmSettingsNavigationAway() {
        app.ui.controllers.MainController controller = app.ui.controllers.MainController.getInstance();
        return !app.config.SessionManager.getInstance().isLoggedIn() || controller == null
            || controller.confirmSettingsNavigationAway();
    }

    private void quitFromTray() {
        if (confirmSettingsNavigationAway()) {
            Platform.exit();
        }
    }

    @Override
    public void stop() throws Exception {
        SystemTrayService.getInstance().dispose();
        // Called by JavaFX on normal exit — ensure full JVM shutdown so H2 releases its lock
        QRScannerService.getInstance().stopMonitoring();
        QRScannerService.getInstance().disconnect();
        BackupSchedulerService.getInstance().shutdown();
        HibernateUtil.shutdown();
        System.exit(0);
    }

    private void applyLocaleFromStartupCache(I18nManager i18n) {
        try {
            String languageValue = StartupPreferences.getLastLanguage("DE");
            i18n.setLocale(I18nManager.localeFromLanguageCode(languageValue));
        } catch (Exception e) {
            // Keep default locale if settings are unavailable.
            LogManager.logSystemWarning("Could not apply saved locale - " + e.getMessage());
        }
    }
    
    private void initializeCoreData() {
        try {
            DataInitializationService dataInit = new DataInitializationService();
            dataInit.initializeDefaultDataIfFreshInstall();
            dataInit.ensureCurrentDropdownDefaults();
        } catch (Exception e) {
            LogManager.logSystemWarning("Could not initialize core data - " + e.getMessage());
        }
    }

    private void initializeDeferredServices() {
        try {
            // Create search performance indexes

            // Initialize H2 full-text search
            FullTextSearchService.initializeFullTextIndexes();

            // Pre-load dropdown values into cache
            ConfigService configService = new ConfigService();
            configService.warmupDropdownCache();
        } catch (Exception e) {
            LogManager.logSystemWarning("Could not initialize deferred services - " + e.getMessage());
        }
    }

    private void startBackgroundInitialization() {
        coreInitializationFuture = new CompletableFuture<>();
        Thread initThread = new Thread(() -> {
            try {
                initializeCoreData();
                coreInitializationFuture.complete(null);
            } catch (Exception e) {
                coreInitializationFuture.completeExceptionally(e);
            }

            initializeDeferredServices();
            try {
                BackupSchedulerService.getInstance().startScheduler();
            } catch (Exception e) {
                LogManager.logSystemWarning("Could not start backup scheduler - " + e.getMessage());
            }
        }, "tmt-startup-init");
        initThread.setDaemon(true);
        initThread.start();
    }

    public static CompletableFuture<Void> getCoreInitializationFuture() {
        return coreInitializationFuture;
    }
    
    private void loadBundledFont(String resourcePath) {
        try (InputStream is = getClass().getResourceAsStream(resourcePath)) {
            if (is != null) {
                Font.loadFont(is, 14);
            }
        } catch (Exception e) {
            // Font file not present.
        }
    }

    public static void main(String[] args) {
        configureWindowsTextRendering();

        // Establish a user-writable data directory before any class that writes files is loaded
        String appHome = Paths.get(System.getProperty("user.home"), ".tmt").toString();
        System.setProperty("app.home", appHome);
        try {
            Files.createDirectories(Paths.get(appHome, "data"));
            Files.createDirectories(Paths.get(appHome, "logs"));
        } catch (IOException e) {
            LogManager.logSystemWarning("Could not create app directories: " + e.getMessage());
        }
        launch(args);
    }

    static void configureWindowsTextRendering() {
        String osName = System.getProperty("os.name", "").toLowerCase();
        if (!osName.contains("win")) {
            return;
        }

        // Grayscale antialiasing avoids the colored/choppy edges that LCD text can
        // produce on some Windows displays. An explicit JVM setting still wins.
        if (System.getProperty("prism.lcdtext") == null) {
            System.setProperty("prism.lcdtext", "false");
        }
    }

    public static void applyPlatformSceneTweaks(Scene scene) {
        if (scene == null || scene.getRoot() == null) {
            return;
        }

        String osName = System.getProperty("os.name", "").toLowerCase();
        if (osName.contains("win") && !scene.getRoot().getStyleClass().contains("windows-os")) {
            scene.getRoot().getStyleClass().add("windows-os");
            return;
        }

        if (osName.contains("mac") && !scene.getRoot().getStyleClass().contains("mac-os")) {
            scene.getRoot().getStyleClass().add("mac-os");
        }
    }

    private void registerGlobalStageIconPropagation() {
        Window.getWindows().forEach(window -> {
            if (window instanceof Stage stage) {
                StageIconHelper.applyAppIcon(stage);
            }
        });

        Window.getWindows().addListener((ListChangeListener<Window>) change -> {
            while (change.next()) {
                if (!change.wasAdded()) {
                    continue;
                }
                for (Window window : change.getAddedSubList()) {
                    if (window instanceof Stage stage) {
                        StageIconHelper.applyAppIcon(stage);
                    }
                }
            }
        });
    }
}
