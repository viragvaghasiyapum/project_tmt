package app;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import app.services.DataInitializationService;
import app.services.FullTextSearchService;
import app.services.ConfigService;
import app.services.BackupSchedulerService;
import app.config.DatabaseIndexManager;

public class Main extends Application {

    @Override
    public void start(Stage primaryStage) throws Exception {
        // Ensure UTF-8 encoding for European character support
        System.setProperty("file.encoding", "UTF-8");
        
        // Initialize database with sample data if empty
        initializeDatabase();
        
        // Start automated backup scheduler
        BackupSchedulerService.getInstance().startScheduler();
        
        // Load login screen first
        Parent root = FXMLLoader.load(getClass().getResource("/ui/login.fxml"));
        Scene scene = new Scene(root, 500, 700);
        
        // Load CSS stylesheet
        scene.getStylesheets().add(getClass().getResource("/styles/main.css").toExternalForm());
        
        primaryStage.setTitle("TMT - Login");
        primaryStage.setScene(scene);
        primaryStage.setResizable(false);
        primaryStage.centerOnScreen();
        primaryStage.show();
        
        // Shutdown backup scheduler on close
        primaryStage.setOnCloseRequest(event -> {
            BackupSchedulerService.getInstance().shutdown();
        });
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
        launch(args);
    }
}