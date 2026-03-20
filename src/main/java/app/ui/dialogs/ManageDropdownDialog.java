package app.ui.dialogs;

import javafx.geometry.Insets;
import javafx.scene.control.*;

import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import app.services.ConfigService;
import app.utils.ValidationUtils;
import app.utils.I18nManager;
import app.ui.FontSizeManager;

import java.util.List;

/**
 * Dialog for managing dropdown values (examiners, reviewers, languages, degrees, fields of study)
 */
public class ManageDropdownDialog {
    
    private static final ConfigService configService = new ConfigService();
    private static final I18nManager i18n = I18nManager.getInstance();
    
    public static void show(String category, String title) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle(title);
        dialog.setHeaderText(i18n.getString("dialog.dropdown.header", title));
        dialog.getDialogPane().setPrefWidth(600);
        
        // Create content
        VBox content = new VBox(15);
        content.setPadding(new Insets(20));
        
        // List view for existing values
        ListView<String> listView = new ListView<>();
        listView.setPrefHeight(300);
        VBox.setVgrow(listView, Priority.ALWAYS);
        
        // Load existing values
        loadValues(listView, category);
        
        // Add/Edit/Delete controls
        HBox controls = new HBox(10);
        TextField newValueField = new TextField();
        newValueField.setPromptText(i18n.getString("dialog.dropdown.new.prompt"));
        newValueField.setPrefWidth(300);
        HBox.setHgrow(newValueField, Priority.ALWAYS);
        
        Button addBtn = new Button(i18n.getString("dialog.dropdown.button.add"));
        addBtn.setStyle("-fx-background-color: #28a745; -fx-text-fill: white;");
        
        Button editBtn = new Button(i18n.getString("dialog.dropdown.button.edit"));
        editBtn.setStyle("-fx-background-color: #007bff; -fx-text-fill: white;");
        editBtn.setDisable(true);
        
        Button deleteBtn = new Button(i18n.getString("dialog.dropdown.button.delete"));
        deleteBtn.setStyle("-fx-background-color: #dc3545; -fx-text-fill: white;");
        deleteBtn.setDisable(true);
        
        controls.getChildren().addAll(newValueField, addBtn, editBtn, deleteBtn);
        
        // Enable/disable buttons based on selection
        listView.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            boolean hasSelection = newVal != null;
            editBtn.setDisable(!hasSelection);
            deleteBtn.setDisable(!hasSelection);
            if (hasSelection) {
                newValueField.setText(newVal);
            }
        });
        
        // Add button action
        addBtn.setOnAction(e -> {
            String value = ValidationUtils.sanitize(newValueField.getText());
            if (!value.isEmpty()) {
                configService.addDropdownValue(category, value);
                loadValues(listView, category);
                newValueField.clear();
                showSuccess(title, i18n.getString("dialog.dropdown.success.added"));
            } else {
                showError(title, i18n.getString("dialog.dropdown.error.empty"));
            }
        });
        
        // Edit button action
        editBtn.setOnAction(e -> {
            String selectedValue = listView.getSelectionModel().getSelectedItem();
            String newValue = ValidationUtils.sanitize(newValueField.getText());
            if (selectedValue != null && !newValue.isEmpty()) {
                configService.updateDropdownValue(category, selectedValue, newValue);
                loadValues(listView, category);
                newValueField.clear();
                showSuccess(title, i18n.getString("dialog.dropdown.success.updated"));
            } else {
                showError(title, i18n.getString("dialog.dropdown.error.empty"));
            }
        });
        
        // Delete button action
        deleteBtn.setOnAction(e -> {
            String selectedValue = listView.getSelectionModel().getSelectedItem();
            if (selectedValue != null) {
                Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
                confirm.setTitle(i18n.getString("dialog.dropdown.delete.title"));
                confirm.setHeaderText(i18n.getString("dialog.dropdown.delete.header"));
                confirm.setContentText(i18n.getString("dialog.dropdown.delete.message", selectedValue));
                
                confirm.showAndWait().ifPresent(response -> {
                    if (response == ButtonType.OK) {
                        configService.deleteDropdownValue(category, selectedValue);
                        loadValues(listView, category);
                        newValueField.clear();
                        showSuccess(title, i18n.getString("dialog.dropdown.success.deleted"));
                    }
                });
            }
        });
        
        // Add enter key support for adding values
        newValueField.setOnAction(e -> addBtn.fire());
        
        content.getChildren().addAll(
            new Label(i18n.getString("dialog.dropdown.current")),
            listView,
            controls
        );
        
        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        
        // Apply font sizes
        FontSizeManager.getInstance().applyFontSizes(content);
        
        dialog.showAndWait();
    }
    
    private static void loadValues(ListView<String> listView, String category) {
        List<String> values = configService.getDropdownValues(category);
        ObservableList<String> items = FXCollections.observableArrayList(values);
        listView.setItems(items);
    }
    
    private static void showSuccess(String dialogTitle, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(dialogTitle);
        alert.setHeaderText(null);
        alert.setContentText(message);
        FontSizeManager.getInstance().applyToAlert(alert);
        alert.showAndWait();
    }
    
    private static void showError(String dialogTitle, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(dialogTitle);
        alert.setHeaderText(null);
        alert.setContentText(message);
        FontSizeManager.getInstance().applyToAlert(alert);
        alert.showAndWait();
    }
}
