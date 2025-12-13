package app.ui;

import javafx.scene.Parent;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.text.Text;
import app.services.ConfigService;

/**
 * Manages font sizes across the application.
 * Applies font sizes to UI elements including dialogs and alerts.
 */
public class FontSizeManager {
    
    private static FontSizeManager instance;
    private ConfigService configService;
    
    private double fontSize = 13.0;
    
    private FontSizeManager() {
        configService = new ConfigService();
        loadFontSizes();
    }
    
    public static FontSizeManager getInstance() {
        if (instance == null) {
            instance = new FontSizeManager();
        }
        return instance;
    }
    
    /**
     * Load font sizes from configuration
     */
    public void loadFontSizes() {
        String sizeSetting = configService.getValue("general", "ui_font_size", "Medium (13px)");
        fontSize = parseFontSize(sizeSetting);
    }
    
    /**
     * Parse font size from setting string (e.g., "Medium (13px)" -> 13.0)
     */
    private double parseFontSize(String setting) {
        if (setting == null) return 13.0;
        
        // Extract number from format "Medium (13px)"
        int start = setting.indexOf('(');
        int end = setting.indexOf("px");
        
        if (start != -1 && end != -1) {
            try {
                return Double.parseDouble(setting.substring(start + 1, end));
            } catch (NumberFormatException e) {
                return 13.0;
            }
        }
        return 13.0;
    }
    
    /**
     * Apply font sizes to a root node and all its children
     */
    public void applyFontSizes(Parent root) {
        if (root == null) return;
        
        // Apply recursively to all children
        applyToNode(root);
        
        for (Node child : root.getChildrenUnmodifiable()) {
            if (child instanceof Parent) {
                applyFontSizes((Parent) child);
            } else {
                applyToNode(child);
            }
        }
    }
    
    /**
     * Apply appropriate font size to a single node
     */
    private void applyToNode(Node node) {
        if (node == null) return;
        
        // Special handling for ComboBox
        if (node instanceof ComboBox) {
            applyToComboBox((ComboBox<?>) node);
            return;
        }
        
        // Apply font size to all UI elements
        if (isUIElement(node)) {
            setFontSize(node, fontSize);
        }
        
        // Handle containers that may have children
        if (node instanceof Parent) {
            Parent parent = (Parent) node;
            for (Node child : parent.getChildrenUnmodifiable()) {
                applyToNode(child);
            }
        }
    }
    
    /**
     * Check if node is a UI element that should have font size applied
     */
    private boolean isUIElement(Node node) {
        return node instanceof Button ||
               node instanceof Label ||
               node instanceof MenuButton ||
               node instanceof ComboBox ||
               node instanceof TextField ||
               node instanceof TextArea ||
               node instanceof CheckBox ||
               node instanceof RadioButton ||
               node instanceof Hyperlink ||
               node instanceof TitledPane ||
               node instanceof TableView ||
               node instanceof TableCell ||
               node instanceof Text;
    }
    
    /**
     * Set font size on a node using inline style
     */
    private void setFontSize(Node node, double fontSize) {
        if (node == null) return;
        
        String currentStyle = node.getStyle();
        
        // Remove existing font-size if present
        if (currentStyle != null) {
            currentStyle = currentStyle.replaceAll("-fx-font-size:\\s*[^;]+;?", "");
        } else {
            currentStyle = "";
        }
        
        // Add new font size
        String newStyle = currentStyle + " -fx-font-size: " + fontSize + "px;";
        node.setStyle(newStyle.trim());
    }
    
    /**
     * Apply font size to a TableView
     */
    public void applyToTableView(TableView<?> tableView) {
        if (tableView == null) return;
        
        // Apply to table itself
        setFontSize(tableView, fontSize);
        
        // Apply style to force all cells to use font size
        String tableStyle = tableView.getStyle();
        if (tableStyle == null) tableStyle = "";
        tableStyle = tableStyle.replaceAll("-fx-font-size:\\s*[^;]+;?", "");
        tableView.setStyle(tableStyle + " -fx-font-size: " + fontSize + "px;");
        
        // Apply to all columns
        for (TableColumn<?, ?> column : tableView.getColumns()) {
            applyToTableColumn(column);
        }
        
        // Force refresh to apply to existing cells
        tableView.refresh();
    }
    
    /**
     * Apply grid font size to a TableColumn recursively
     */
    private void applyToTableColumn(TableColumn<?, ?> column) {
        if (column == null) return;
        
        // TableColumn uses a different style property
        String currentStyle = column.getStyle();
        if (currentStyle != null) {
            currentStyle = currentStyle.replaceAll("-fx-font-size:\\s*[^;]+;?", "");
        } else {
            currentStyle = "";
        }
        String newStyle = currentStyle + " -fx-font-size: " + fontSize + "px;";
        column.setStyle(newStyle.trim());
        
        // Apply to nested columns
        for (TableColumn<?, ?> subColumn : column.getColumns()) {
            applyToTableColumn(subColumn);
        }
    }
    
    /**
     * Get current font size
     */
    public double getFontSize() {
        return fontSize;
    }
    
    /**
     * Apply font sizes to an Alert dialog
     */
    public void applyToAlert(Alert alert) {
        if (alert == null) return;
        DialogPane dialogPane = alert.getDialogPane();
        if (dialogPane != null) {
            // Apply via CSS to entire dialog pane
            String style = dialogPane.getStyle();
            if (style == null) style = "";
            style = style.replaceAll("-fx-font-size:\\s*[^;]+;?", "");
            dialogPane.setStyle(style + " -fx-font-size: " + fontSize + "px;");
            
            // Also apply to content
            applyFontSizes(dialogPane);
        }
    }
    
    /**
     * Apply font sizes to a Dialog
     */
    public void applyToDialog(Dialog<?> dialog) {
        if (dialog == null) return;
        DialogPane dialogPane = dialog.getDialogPane();
        if (dialogPane != null) {
            // Apply via CSS to entire dialog pane
            String style = dialogPane.getStyle();
            if (style == null) style = "";
            style = style.replaceAll("-fx-font-size:\\s*[^;]+;?", "");
            dialogPane.setStyle(style + " -fx-font-size: " + fontSize + "px;");
            
            // Also apply to content
            applyFontSizes(dialogPane);
        }
    }
    
    /**
     * Refresh font sizes from configuration and reapply
     */
    public void refresh() {
        loadFontSizes();
    }
    
    /**
     * Apply font size to ComboBox including its popup
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void applyToComboBox(ComboBox<?> comboBox) {
        if (comboBox == null) return;
        
        // Apply to ComboBox itself
        setFontSize(comboBox, fontSize);
        
        // Set button cell font (what shows when closed)
        comboBox.setButtonCell(new javafx.scene.control.ListCell() {
            @Override
            protected void updateItem(Object item, boolean empty) {
                super.updateItem(item, empty);
                setStyle("-fx-font-size: " + fontSize + "px;");
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(item.toString());
                }
            }
        });
        
        // Set cell factory for dropdown items
        comboBox.setCellFactory(lv -> new javafx.scene.control.ListCell() {
            @Override
            protected void updateItem(Object item, boolean empty) {
                super.updateItem(item, empty);
                setStyle("-fx-font-size: " + fontSize + "px;");
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(item.toString());
                }
            }
        });
    }
}
