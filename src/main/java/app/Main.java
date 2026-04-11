package app;

import javafx.application.Application;
import javafx.collections.ListChangeListener;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.text.Font;
import javafx.stage.Stage;
import javafx.stage.Window;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import app.services.DataInitializationService;
import app.services.FullTextSearchService;
import app.services.ConfigService;
import app.services.BackupSchedulerService;
import app.ui.StageIconHelper;
import app.utils.I18nManager;
import app.config.HibernateUtil;
import app.config.LogManager;

public class Main extends Application {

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

        // Run core data initialization before login is shown.
        // This avoids first-run login races (e.g., admin/settings not yet seeded).
        initializeCoreData();

        // Apply locale from persisted setting (stored as canonical code)
        applyLocaleFromSettings(i18n);
        
        // Load login screen first with i18n support
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/ui/login.fxml"));
        loader.setResources(i18n.getBundle());
        Parent root = loader.load();
        Scene scene = new Scene(root, 500, 700);
        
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
        
        // Shutdown backup scheduler on close
        primaryStage.setOnCloseRequest(event -> {
            BackupSchedulerService.getInstance().shutdown();
            HibernateUtil.shutdown();
            javafx.application.Platform.exit();
            System.exit(0);
        });
    }

    @Override
    public void stop() throws Exception {
        // Called by JavaFX on normal exit — ensure full JVM shutdown so H2 releases its lock
        BackupSchedulerService.getInstance().shutdown();
        HibernateUtil.shutdown();
        System.exit(0);
    }

    private void applyLocaleFromSettings(I18nManager i18n) {
        try {
            ConfigService configService = new ConfigService();
            String languageValue = configService.getValue("general", "language", "DE");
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
        } catch (Exception e) {
            LogManager.logSystemWarning("Could not initialize core data - " + e.getMessage());
        }
    }

    private void initializeDeferredServices() {
        try {
            // Create search performance indexes
            // DatabaseIndexManager.optimizeDatabase();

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
        Thread initThread = new Thread(() -> {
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

    private static void configureWindowsTextRendering() {
        String osName = System.getProperty("os.name", "").toLowerCase();
        if (!osName.contains("win")) {
            return;
        }

        // Prevent subpixel LCD antialiasing artifacts on some Windows HiDPI setups.
        if (System.getProperty("prism.lcdtext") == null) {
            System.setProperty("prism.lcdtext", "false");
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