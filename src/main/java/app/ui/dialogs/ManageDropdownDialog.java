package app.ui.dialogs;

import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import app.services.ConfigService;
import app.utils.ValidationUtils;
import app.ui.FontSizeManager;

import java.util.List;
import java.util.Optional;

/**
 * Dialog for managing dropdown values (examiners, reviewers, languages, degrees, fields of study)
 */
public class ManageDropdownDialog {
    
    private static final ConfigService configService = new ConfigService();
    
    public static void show(String category, String title) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle(title);
        dialog.setHeaderText("Manage " + title);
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
        newValueField.setPromptText("Enter new value...");
        newValueField.setPrefWidth(300);
        HBox.setHgrow(newValueField, Priority.ALWAYS);
        
        Button addBtn = new Button("Add");
        addBtn.setStyle("-fx-background-color: #28a745; -fx-text-fill: white;");
        
        Button editBtn = new Button("Edit");
        editBtn.setStyle("-fx-background-color: #007bff; -fx-text-fill: white;");
        editBtn.setDisable(true);
        
        Button deleteBtn = new Button("Delete");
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
                showSuccess("Value added successfully");
            } else {
                showError("Value cannot be empty");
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
                showSuccess("Value updated successfully");
            } else {
                showError("Value cannot be empty");
            }
        });
        
        // Delete button action
        deleteBtn.setOnAction(e -> {
            String selectedValue = listView.getSelectionModel().getSelectedItem();
            if (selectedValue != null) {
                Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
                confirm.setTitle("Confirm Delete");
                confirm.setHeaderText("Delete value?");
                confirm.setContentText("Are you sure you want to delete '" + selectedValue + "'?");
                
                confirm.showAndWait().ifPresent(response -> {
                    if (response == ButtonType.OK) {
                        configService.deleteDropdownValue(category, selectedValue);
                        loadValues(listView, category);
                        newValueField.clear();
                        showSuccess("Value deleted successfully");
                    }
                });
            }
        });
        
        // Add enter key support for adding values
        newValueField.setOnAction(e -> addBtn.fire());
        
        content.getChildren().addAll(
            new Label("Current Values:"),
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
    
    private static void showSuccess(String message) {
        app.services.DesktopNotificationService.getInstance()
            .notifyImportExport("Dropdown Management", "success", message);
    }
    
    private static void showError(String message) {
        app.services.DesktopNotificationService.getInstance()
            .notifyImportExport("Dropdown Management", "failed", message);
    }
}
