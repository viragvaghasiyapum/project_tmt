package app.ui.controllers;

import app.entities.AppUser;
import app.services.UserService;
import app.config.SessionManager;
import app.utils.ValidationUtils;
import app.ui.FontSizeManager;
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
    @FXML private CheckBox rememberMeCheckbox;
    @FXML private Label errorLabel;
    @FXML private Button loginButton;
    @FXML private StackPane loadingPane;
    
    private UserService userService;
    
    @FXML
    public void initialize() {
        userService = new UserService();
        
        // Focus on username field when loaded
        Platform.runLater(() -> usernameField.requestFocus());
    }
    
    @FXML
    private void handleLogin() {
        // BYPASS: Auto-login with admin credentials for development
        Platform.runLater(() -> {
            // Create a default admin user for bypass
            AppUser bypassUser = new AppUser();
            bypassUser.setUsername("admin");
            bypassUser.setRole("ADMIN");
            
            // Set session
            SessionManager.getInstance().login(bypassUser);
            
            // Navigate to main application
            openMainApplication();
        });
        return;
        
        /* ORIGINAL LOGIN CODE - COMMENTED OUT
        String username = ValidationUtils.sanitize(usernameField.getText());
        String password = passwordField.getText(); // Don't sanitize passwords
        
        // Validation
        if (username.isEmpty() || password.isEmpty()) {
            showError("Please enter both username and password");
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
                        showError("Invalid username or password");
                        passwordField.clear();
                        passwordField.requestFocus();
                    }
                });
            } catch (InterruptedException e) {
                Platform.runLater(() -> {
                    showLoading(false);
                    showError("An error occurred during login");
                });
            }
        }).start();
        */
    }
    
    @FXML
    private void handleForgotPassword() {
        // Show dialog to collect email
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Forgot Password");
        dialog.setHeaderText("Password Recovery");
        dialog.setContentText("Enter your email address:");
        FontSizeManager.getInstance().applyToDialog(dialog);
        
        dialog.showAndWait().ifPresent(email -> {
            String sanitizedEmail = ValidationUtils.sanitizeEmail(email);
            
            if (sanitizedEmail.isEmpty()) {
                app.services.DesktopNotificationService.getInstance()
                    .notifyImportExport("Forgot Password", "failed", "Please enter a valid email address.");
                return;
            }
            
            if (!ValidationUtils.isValidEmail(sanitizedEmail)) {
                app.services.DesktopNotificationService.getInstance()
                    .notifyImportExport("Forgot Password", "failed", "Please enter a valid email address format.");
                return;
            }
            
            try {
                // Attempt to reset password and send email
                String newPassword = userService.resetPasswordAndSendEmail(sanitizedEmail);
                
                if (newPassword != null) {
                    app.services.DesktopNotificationService.getInstance()
                        .notifyImportExport("Forgot Password", "success", 
                            "A new password has been generated and sent to your email address. Please check your email.");
                }
                
            } catch (Exception e) {
                app.services.DesktopNotificationService.getInstance()
                    .notifyImportExport("Forgot Password", "failed", "Password reset failed: " + e.getMessage());
            }
        });
    }
    
    @FXML
    private void handleRegister() {
        // Show registration dialog
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Information");
        alert.setHeaderText("Information");
        alert.setContentText("This feature is currently disabled.\n\nPlease contact your administrator to create a new account.");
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
            // Load main application window
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/ui/main.fxml"));
            Parent root = loader.load();
            
            // Get the current stage
            Stage stage = (Stage) loginButton.getScene().getWindow();
            
            // Set new scene
            Scene scene = new Scene(root, 1400, 900);
            
            // Load CSS stylesheet
            scene.getStylesheets().add(getClass().getResource("/styles/main.css").toExternalForm());
            
            stage.setScene(scene);
            stage.setTitle("TMT - Thesis Management Tool - " + SessionManager.getInstance().getCurrentUsername());
            stage.setMinWidth(800);
            stage.setMinHeight(600);
            stage.setResizable(true);
            stage.centerOnScreen();
            
        } catch (IOException e) {
            e.printStackTrace();
            showError("An error occurred");
        }
    }
}
