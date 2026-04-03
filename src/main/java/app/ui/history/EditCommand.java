package app.ui.history;

/**
 * Command interface for undo/redo functionality
 */
public interface EditCommand {
    /**
     * Execute the command (apply the change)
     */
    void execute();
    
    /**
     * Undo the command (revert the change)
     */
    void undo();
    
    /**
     * Get description of the command for debugging/logging
     */
    String getDescription();
}
