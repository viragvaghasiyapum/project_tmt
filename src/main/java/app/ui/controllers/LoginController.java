package app.ui.controllers;

import app.Main;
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
import javafx.scene.layout.GridPane;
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
        
        // Prefill the single admin username so the user only needs to type the password.
        usernameField.setText("admin");
        // Username is already filled in, so put the cursor straight in the password field.
        Platform.runLater(() -> passwordField.requestFocus());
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

                // Ensure first-run core data setup completed before auth queries.
                Main.getCoreInitializationFuture().join();
                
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
    }

    @FXML
    private void handleForgotPassword() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(i18n.getString("login.forgot.title"));
        dialog.setHeaderText(i18n.getString("login.forgot.header"));

        ButtonType resetButtonType = new ButtonType(i18n.getString("login.forgot.reset.button"), ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(resetButtonType, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);

        TextField usernameInput = new TextField();
        usernameInput.setPromptText(i18n.getString("login.username.prompt"));

        TextField recoveryKeyInput = new TextField();
        recoveryKeyInput.setPromptText(i18n.getString("login.forgot.recovery.prompt"));

        PasswordField newPasswordInput = new PasswordField();
        newPasswordInput.setPromptText(i18n.getString("login.forgot.newpassword.prompt"));

        PasswordField confirmPasswordInput = new PasswordField();
        confirmPasswordInput.setPromptText(i18n.getString("login.forgot.confirmpassword.prompt"));

        grid.add(new Label(i18n.getString("login.username")), 0, 0);
        grid.add(usernameInput, 1, 0);
        grid.add(new Label(i18n.getString("login.forgot.recovery.label")), 0, 1);
        grid.add(recoveryKeyInput, 1, 1);
        grid.add(new Label(i18n.getString("login.forgot.newpassword.label")), 0, 2);
        grid.add(newPasswordInput, 1, 2);
        grid.add(new Label(i18n.getString("login.forgot.confirmpassword.label")), 0, 3);
        grid.add(confirmPasswordInput, 1, 3);

        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(buttonType -> {
            if (buttonType != resetButtonType) {
                return null;
            }

            String username = ValidationUtils.sanitize(usernameInput.getText());
            String recoveryKey = recoveryKeyInput.getText() != null ? recoveryKeyInput.getText().trim() : "";
            String newPassword = newPasswordInput.getText();
            String confirmPassword = confirmPasswordInput.getText();

            if (username.isEmpty() || recoveryKey.isEmpty() || newPassword == null || newPassword.isEmpty()) {
                showError(i18n.getString("login.forgot.error.required"));
                return null;
            }

            if (newPassword.length() < 6) {
                showError(i18n.getString("login.forgot.error.passwordlength"));
                return null;
            }

            if (!newPassword.equals(confirmPassword)) {
                showError(i18n.getString("login.forgot.error.nomatch"));
                return null;
            }

            boolean updated = userService.resetPasswordWithRecoveryKey(username, recoveryKey, newPassword);
            if (!updated) {
                showError(i18n.getString("login.forgot.error.invalid"));
                return null;
            }

            Alert successAlert = new Alert(Alert.AlertType.INFORMATION);
            successAlert.setTitle(i18n.getString("alert.success.title"));
            successAlert.setHeaderText(i18n.getString("login.forgot.success.header"));
            successAlert.setContentText(i18n.getString("login.forgot.success.message"));
            successAlert.showAndWait();
            return buttonType;
        });

        dialog.showAndWait();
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
            Main.applyPlatformSceneTweaks(scene);
            
            // Load CSS stylesheet
            scene.getStylesheets().add(getClass().getResource("/styles/main.css").toExternalForm());
            
            stage.setScene(scene);
            stage.setTitle(i18n.getString("main.title", SessionManager.getInstance().getCurrentUsername()));
            stage.setMinWidth(800);
            stage.setMinHeight(600);
            stage.setResizable(true);
            stage.centerOnScreen();
            stage.setMaximized(true);

        } catch (IOException e) {
            LogManager.logSystemError("Unexpected error", e);
            showError(i18n.getString("login.error.general"));
        }
    }
}
