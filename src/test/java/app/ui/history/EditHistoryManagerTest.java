package app.ui.history;

import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class EditHistoryManagerTest {

    private static class CounterCommand implements EditCommand {
        private final AtomicInteger counter;
        private final int delta;
        private final String description;

        CounterCommand(AtomicInteger counter, int delta, String description) {
            this.counter = counter;
            this.delta = delta;
            this.description = description;
        }

        @Override
        public void execute() {
            counter.addAndGet(delta);
        }

        @Override
        public void undo() {
            counter.addAndGet(-delta);
        }

        @Override
        public String getDescription() {
            return description;
        }
    }

    @Test
    void execute_undo_redo_and_descriptions_work() {
        EditHistoryManager manager = new EditHistoryManager();
        AtomicInteger counter = new AtomicInteger(0);

        manager.executeCommand(new CounterCommand(counter, 5, "plus 5"));
        assertEquals(5, counter.get());
        assertTrue(manager.canUndo());
        assertFalse(manager.canRedo());
        assertEquals("plus 5", manager.getUndoDescription());

        assertTrue(manager.undo());
        assertEquals(0, counter.get());
        assertTrue(manager.canRedo());
        assertEquals("plus 5", manager.getRedoDescription());

        assertTrue(manager.redo());
        assertEquals(5, counter.get());
        assertTrue(manager.canUndo());
    }

    @Test
    void clear_and_capacity_limits_behaveAsExpected() {
        EditHistoryManager manager = new EditHistoryManager();
        AtomicInteger counter = new AtomicInteger(0);

        for (int i = 0; i < 25; i++) {
            manager.executeCommand(new CounterCommand(counter, 1, "inc " + i));
        }

        assertEquals(20, manager.getUndoSize());
        assertEquals(0, manager.getRedoSize());

        int undos = 0;
        while (manager.undo()) {
            undos++;
        }

        assertEquals(20, undos);
        assertFalse(manager.undo());

        manager.clear();
        assertFalse(manager.canUndo());
        assertFalse(manager.canRedo());
        assertNull(manager.getUndoDescription());
        assertNull(manager.getRedoDescription());
    }
}
