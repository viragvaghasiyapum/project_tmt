package app;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Stage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import app.services.DataInitializationService;
import app.services.FullTextSearchService;
import app.services.ConfigService;
import app.services.BackupSchedulerService;
import app.utils.I18nManager;
import app.config.HibernateUtil;

public class Main extends Application {

    @Override
    public void start(Stage primaryStage) throws Exception {
        // Ensure UTF-8 encoding for European character support
        System.setProperty("file.encoding", "UTF-8");
        
        // Initialize i18n
        I18nManager i18n = I18nManager.getInstance();
        
        // Initialize database with sample data if empty
        initializeDatabase();

        // Apply locale from persisted setting (stored as canonical code)
        applyLocaleFromSettings(i18n);
        
        // Start automated backup scheduler
        BackupSchedulerService.getInstance().startScheduler();
        
        // Load login screen first with i18n support
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/ui/login.fxml"));
        loader.setResources(i18n.getBundle());
        Parent root = loader.load();
        Scene scene = new Scene(root, 500, 700);
        
        // Load CSS stylesheet
        scene.getStylesheets().add(getClass().getResource("/styles/main.css").toExternalForm());
        
        // Set application icon
        try {
            primaryStage.getIcons().add(new Image(getClass().getResourceAsStream("/icons/philipps-blue.png")));
        } catch (Exception e) {
            System.err.println("⚠️ Warning: Could not load application icon - " + e.getMessage());
        }
        
        primaryStage.setTitle("TMT - " + i18n.getString("login.button"));
        primaryStage.setScene(scene);
        primaryStage.setResizable(false);
        primaryStage.centerOnScreen();
        primaryStage.show();
        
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
            System.err.println("⚠️ Warning: Could not apply saved locale - " + e.getMessage());
        }
    }
    
    private void initializeDatabase() {
        try {
            DataInitializationService dataInit = new DataInitializationService();
            dataInit.initializeDefaultData();
            
            // Create search performance indexes
            // DatabaseIndexManager.optimizeDatabase();
            
            // Initialize H2 full-text search
            FullTextSearchService.initializeFullTextIndexes();
            
            // Pre-load dropdown values into cache
            ConfigService configService = new ConfigService();
            configService.warmupCache();
        } catch (Exception e) {
            System.err.println("⚠️ Warning: Could not initialize database - " + e.getMessage());
        }
    }
    
    public static void main(String[] args) {
        // Establish a user-writable data directory before any class that writes files is loaded
        String appHome = Paths.get(System.getProperty("user.home"), ".tmt").toString();
        System.setProperty("app.home", appHome);
        try {
            Files.createDirectories(Paths.get(appHome, "data"));
            Files.createDirectories(Paths.get(appHome, "logs"));
        } catch (IOException e) {
            System.err.println("Warning: Could not create app directories: " + e.getMessage());
        }
        launch(args);
    }
}