package app.ui.controllers;

import app.entities.AppUser;
import app.config.LogManager;
import app.services.UserService;
import app.config.SessionManager;
import app.utils.ValidationUtils;
import app.utils.I18nManager;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

import java.io.IOException;

public class LoginController {
    
    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private Label errorLabel;
    @FXML private Button loginButton;
    @FXML private StackPane loadingPane;
    
    private UserService userService;
    private I18nManager i18n;
    
    @FXML
    public void initialize() {
        userService = new UserService();
        i18n = I18nManager.getInstance();
        
        // Focus on username field when loaded
        Platform.runLater(() -> usernameField.requestFocus());
    }
    
    @FXML
    private void handleLogin() {
        String username = ValidationUtils.sanitize(usernameField.getText());
        String password = passwordField.getText(); // Don't sanitize passwords
        
        // Validation
        if (username.isEmpty() || password.isEmpty()) {
            showError(i18n.getString("login.error.empty"));
            return;
        }
        
        // Show loading
        showLoading(true);
        
        // Simulate network delay for better UX
        new Thread(() -> {
            try {
                Thread.sleep(500); // Simulate authentication delay
                
                // Authenticate
                AppUser user = userService.authenticate(username, password);
                
                Platform.runLater(() -> {
                    showLoading(false);
                    
                    if (user != null) {
                        // Login successful
                        SessionManager.getInstance().login(user);
                        
                        // Navigate to main application
                        openMainApplication();
                    } else {
                        // Login failed
                        showError(i18n.getString("login.error.invalid"));
                        passwordField.clear();
                        passwordField.requestFocus();
                    }
                });
            } catch (InterruptedException e) {
                Platform.runLater(() -> {
                    showLoading(false);
                    showError(i18n.getString("login.error.general"));
                });
            }
        }).start();
    }
    
    @FXML
    private void handleRegister() {
        // Show registration dialog
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(i18n.getString("login.register.disabled.title"));
        alert.setHeaderText(i18n.getString("login.register.disabled.title"));
        alert.setContentText(i18n.getString("login.register.disabled.message"));
        alert.showAndWait();
        
        /*
        // TODO: Implement full registration dialog with all fields
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Register");
        // Add registration form fields
        */
    }
    
    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
        
        // Auto-hide error after 5 seconds
        new Thread(() -> {
            try {
                Thread.sleep(5000);
                Platform.runLater(() -> {
                    errorLabel.setVisible(false);
                    errorLabel.setManaged(false);
                });
            } catch (InterruptedException e) {
                // Ignore
            }
        }).start();
    }
    
    private void showLoading(boolean show) {
        loadingPane.setVisible(show);
        loginButton.setDisable(show);
        usernameField.setDisable(show);
        passwordField.setDisable(show);
    }
    
    private void openMainApplication() {
        try {
            // Load main application window with i18n support
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/ui/main.fxml"));
            loader.setResources(i18n.getBundle());
            Parent root = loader.load();
            
            // Get the current stage
            Stage stage = (Stage) loginButton.getScene().getWindow();
            
            // Set new scene
            Scene scene = new Scene(root, 1400, 900);
            
            // Load CSS stylesheet
            scene.getStylesheets().add(getClass().getResource("/styles/main.css").toExternalForm());
            
            stage.setScene(scene);
            stage.setTitle(i18n.getString("main.title", SessionManager.getInstance().getCurrentUsername()));
            stage.setMinWidth(800);
            stage.setMinHeight(600);
            stage.setResizable(true);
            stage.centerOnScreen();
            
        } catch (IOException e) {
            LogManager.logSystemError("Unexpected error", e);
            showError(i18n.getString("login.error.general"));
        }
    }
}
