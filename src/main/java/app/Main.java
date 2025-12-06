package app;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import app.services.DataInitializationService;

public class Main extends Application {

    @Override
    public void start(Stage primaryStage) throws Exception {
        // Initialize database with sample data if empty
        initializeDatabase();
        
        // Load login screen first
        Parent root = FXMLLoader.load(getClass().getResource("/ui/login.fxml"));
        Scene scene = new Scene(root, 500, 700);
        
        // Load CSS stylesheet
        scene.getStylesheets().add(getClass().getResource("/styles/main.css").toExternalForm());
        
        primaryStage.setTitle("TMT - Login");
        primaryStage.setScene(scene);
        primaryStage.setResizable(false);
        primaryStage.show();
    }
    
    private void initializeDatabase() {
        try {
            DataInitializationService dataInit = new DataInitializationService();
            dataInit.initializeDefaultData();
        } catch (Exception e) {
            System.err.println("⚠️ Warning: Could not initialize database - " + e.getMessage());
        }
    }
    
    public static void main(String[] args) {
        launch(args);
    }
}

// public class Main extends Application {
//     @Override
//     public void start(Stage stage) {
//         stage.setTitle("JavaFX Test");
//         stage.setScene(new Scene(new Label("JavaFX is working!"), 300, 200));
//         stage.show();
//     }

//     public static void main(String[] args) {
//         launch(args);
//     }
// }