package app.ui.history;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Manages undo/redo history for entity edits
 * Maintains a maximum of 20 commands in history
 */
public class EditHistoryManager {
    private static final int MAX_HISTORY_SIZE = 20;
    
    private final Deque<EditCommand> undoStack = new ArrayDeque<>(MAX_HISTORY_SIZE);
    private final Deque<EditCommand> redoStack = new ArrayDeque<>(MAX_HISTORY_SIZE);
    
    /**
     * Execute a command and add it to undo history
     * Clears redo stack as new edit invalidates redo history
     */
    public void executeCommand(EditCommand command) {
        command.execute();
        
        // Add to undo stack, remove oldest if at capacity
        if (undoStack.size() >= MAX_HISTORY_SIZE) {
            undoStack.removeFirst();
        }
        undoStack.push(command);
        
        // Clear redo stack as new edit invalidates redo history
        redoStack.clear();
    }
    
    /**
     * Undo the last command
     * @return true if undo was performed, false if nothing to undo
     */
    public boolean undo() {
        if (undoStack.isEmpty()) {
            return false;
        }
        
        EditCommand command = undoStack.pop();
        command.undo();
        redoStack.push(command);
        
        return true;
    }
    
    /**
     * Redo the last undone command
     * @return true if redo was performed, false if nothing to redo
     */
    public boolean redo() {
        if (redoStack.isEmpty()) {
            return false;
        }
        
        EditCommand command = redoStack.pop();
        command.execute();
        undoStack.push(command);
        
        return true;
    }
    
    /**
     * Check if undo is available
     */
    public boolean canUndo() {
        return !undoStack.isEmpty();
    }
    
    /**
     * Check if redo is available
     */
    public boolean canRedo() {
        return !redoStack.isEmpty();
    }
    
    /**
     * Clear all history
     */
    public void clear() {
        undoStack.clear();
        redoStack.clear();
    }
    
    /**
     * Get the description of the next undo command
     */
    public String getUndoDescription() {
        return undoStack.isEmpty() ? null : undoStack.peek().getDescription();
    }
    
    /**
     * Get the description of the next redo command
     */
    public String getRedoDescription() {
        return redoStack.isEmpty() ? null : redoStack.peek().getDescription();
    }
    
    /**
     * Get current size of undo history
     */
    public int getUndoSize() {
        return undoStack.size();
    }
    
    /**
     * Get current size of redo history
     */
    public int getRedoSize() {
        return redoStack.size();
    }
}
