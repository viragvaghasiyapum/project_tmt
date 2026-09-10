package app.ui.history;

import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class FieldEditCommandTest {

    @Test
    void executeAndUndo_changeFieldValue() {
        AtomicReference<String> field = new AtomicReference<>("old");
        FieldEditCommand<AtomicReference<String>, String> command = new FieldEditCommand<>(
            field,
            "name",
            "old",
            "new",
            AtomicReference::set,
            AtomicReference::get,
            null
        );

        command.execute();
        assertThat(field.get()).isEqualTo("new");

        command.undo();
        assertThat(field.get()).isEqualTo("old");
    }

    @Test
    void getDescription_containsFieldName() {
        FieldEditCommand<String, String> command = new FieldEditCommand<>(
            "entity",
            "title",
            "A",
            "B",
            (entity, value) -> {},
            entity -> "A",
            null
        );

        assertThat(command.getDescription()).contains("title");
    }

    @Test
    void onUpdate_runsAfterExecuteAndUndo() {
        AtomicReference<String> field = new AtomicReference<>("old");
        AtomicReference<String> lastUpdate = new AtomicReference<>("");
        FieldEditCommand<AtomicReference<String>, String> command = new FieldEditCommand<>(
            field,
            "name",
            "old",
            "new",
            AtomicReference::set,
            AtomicReference::get,
            () -> lastUpdate.set(field.get())
        );

        command.execute();
        assertThat(lastUpdate.get()).isEqualTo("new");
        command.undo();
        assertThat(lastUpdate.get()).isEqualTo("old");
        assertThat(command.getOldValue()).isEqualTo("old");
        assertThat(command.getNewValue()).isEqualTo("new");
    }
}
