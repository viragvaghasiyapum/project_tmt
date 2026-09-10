package app.ui.history;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class EditHistoryManagerTest {

    private EditHistoryManager historyManager;
    private final AtomicInteger value = new AtomicInteger(0);

    @BeforeEach
    void setUp() {
        historyManager = new EditHistoryManager();
        value.set(0);
    }

    private EditCommand incrementCommand() {
        return new EditCommand() {
            @Override
            public void execute() {
                value.incrementAndGet();
            }

            @Override
            public void undo() {
                value.decrementAndGet();
            }

            @Override
            public String getDescription() {
                return "increment";
            }
        };
    }

    @Test
    void undoAndRedo_restorePreviousState() {
        historyManager.executeCommand(incrementCommand());
        assertThat(value.get()).isEqualTo(1);

        assertThat(historyManager.undo()).isTrue();
        assertThat(value.get()).isZero();
        assertThat(historyManager.canRedo()).isTrue();

        assertThat(historyManager.redo()).isTrue();
        assertThat(value.get()).isEqualTo(1);
    }

    @Test
    void clear_removesHistory() {
        historyManager.executeCommand(incrementCommand());
        historyManager.clear();

        assertThat(historyManager.canUndo()).isFalse();
        assertThat(historyManager.canRedo()).isFalse();
        assertThat(historyManager.getUndoSize()).isZero();
    }

    @Test
    void newCommand_clearsRedoStack() {
        historyManager.executeCommand(incrementCommand());
        historyManager.undo();
        assertThat(historyManager.canRedo()).isTrue();

        historyManager.executeCommand(incrementCommand());
        assertThat(historyManager.canRedo()).isFalse();
    }

    @Test
    void descriptions_andUndoLimit() {
        for (int i = 0; i < 25; i++) {
            historyManager.executeCommand(incrementCommand());
        }
        assertThat(historyManager.getUndoSize()).isLessThanOrEqualTo(20);
        assertThat(historyManager.getUndoDescription()).isEqualTo("increment");
        assertThat(historyManager.getRedoDescription()).isNull();
    }

    @Test
    void undoAndRedo_whenEmpty_returnFalse() {
        assertThat(historyManager.undo()).isFalse();
        assertThat(historyManager.redo()).isFalse();
    }
}
