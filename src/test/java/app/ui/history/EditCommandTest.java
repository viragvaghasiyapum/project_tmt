package app.ui.history;

import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class EditCommandTest {

    @Test
    void fieldEditCommand_implementsEditCommandContract() {
        AtomicReference<String> field = new AtomicReference<>("start");
        EditCommand command = new FieldEditCommand<>(
            field,
            "content",
            "start",
            "changed",
            AtomicReference::set,
            AtomicReference::get,
            null
        );

        command.execute();
        assertThat(field.get()).isEqualTo("changed");
        assertThat(command.getDescription()).contains("content");

        command.undo();
        assertThat(field.get()).isEqualTo("start");
    }
}
