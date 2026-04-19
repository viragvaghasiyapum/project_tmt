package app.ui;

import javafx.scene.Parent;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.text.Text;
import app.services.ConfigService;

/**
 * Manages font sizes across the application.
 * Applies font sizes to UI elements including dialogs and alerts.
 */
public class FontSizeManager {
    
    private static FontSizeManager instance;
    private ConfigService configService;
    
    private double fontSize = 18.0;
    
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
        String sizeSetting = configService.getValue("general", "ui_font_size", "OFF");
        fontSize = parseFontSize(sizeSetting);
    }
    
    /**
     * Check if font size override is disabled (user selected "Off")
     */
    public boolean isDisabled() {
        String sizeSetting = configService.getValue("general", "ui_font_size", "OFF");
        if (sizeSetting == null) return true;

        String trimmed = sizeSetting.trim();
        String upper = trimmed.toUpperCase();
        return upper.equals("OFF") || upper.startsWith("OFF") || upper.startsWith("AUS");
    }
    
    /**
     * Parse font size from setting string.
     */
    private double parseFontSize(String setting) {
        if (setting == null) return 18.0;

        String upper = setting.trim().toUpperCase();
        switch (upper) {
            case "SMALL":
                return 18.0;
            case "MEDIUM":
                return 18.0;
            case "LARGE":
                return 22.0;
            case "XLARGE":
                return 22.0;
            case "OFF":
                return 18.0;
            default:
                break;
        }

        if (upper.startsWith("MEDIUM") || upper.startsWith("MITTEL") || upper.startsWith("SMALL") || upper.startsWith("KLEIN")) {
            return 18.0;
        }
        if (upper.startsWith("LARGE") || upper.startsWith("GROSS") || upper.startsWith("XLARGE") || upper.startsWith("EXTRA")) {
            return 22.0;
        }
        if (upper.startsWith("OFF") || upper.startsWith("AUS")) {
            return 18.0;
        }
        
        // Extract number from format "Medium (13px)"
        int start = setting.indexOf('(');
        int end = setting.indexOf("px");
        
        if (start != -1 && end != -1) {
            try {
                return Double.parseDouble(setting.substring(start + 1, end));
            } catch (NumberFormatException e) {
                return 18.0;
            }
        }
        return 18.0;
    }
    
    /**
     * Apply font sizes to a root node and all its children
     */
    public void applyFontSizes(Parent root) {
        if (root == null) return;
        
        // If disabled, clean up any existing inline font-size and return
        if (isDisabled()) {
            cleanupInlineFontSizes(root);
            return;
        }
        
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
        
        // Skip dashboard tile elements that have their own CSS font sizes
        if (node.getStyleClass().contains("tile-number") || 
            node.getStyleClass().contains("tile-title") || 
            node.getStyleClass().contains("tile-subtitle") ||
            node.getStyleClass().contains("tile-icon") ||
            node.getStyleClass().contains("email-count-number") ||
            node.getStyleClass().contains("email-count-label") ||
            node.getStyleClass().contains("scheduler-time") ||
            node.getStyleClass().contains("scheduler-card-label")) {
            return;
        }
        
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
     * Remove all inline font-size styles to let CSS take over
     */
    private void cleanupInlineFontSizes(Parent root) {
        if (root == null) return;
        
        cleanupNode(root);
        
        for (Node child : root.getChildrenUnmodifiable()) {
            if (child instanceof Parent) {
                cleanupInlineFontSizes((Parent) child);
            } else {
                cleanupNode(child);
            }
        }
    }
    
    /**
     * Remove inline font-size from a single node
     */
    private void cleanupNode(Node node) {
        if (node == null) return;
        
        String style = node.getStyle();
        if (style != null && !style.isEmpty()) {
            String cleaned = style.replaceAll("-fx-font-size:\\s*[^;]+;?", "").trim();
            if (!cleaned.equals(style)) {
                node.setStyle(cleaned.isEmpty() ? null : cleaned);
            }
        }
    }
    
    /**
     * Apply font size to a TableView
     */
    public void applyToTableView(TableView<?> tableView) {
        if (tableView == null) return;
        
        // If disabled, just return
        if (isDisabled()) return;
        
        // Apply style to force all cells to use font size
        // Use CSS that targets all cells including header
        String tableStyle = tableView.getStyle();
        if (tableStyle == null) tableStyle = "";
        tableStyle = tableStyle.replaceAll("-fx-font-size:\\s*[^;]+;?", "");
        tableView.setStyle(tableStyle + " -fx-font-size: " + fontSize + "px; -fx-cell-size: " + (fontSize + 12) + "px;");
        
        // Apply to all columns headers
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
        if (isDisabled()) return;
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
        if (isDisabled()) return;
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
        if (isDisabled()) return;
        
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
