package app.ui.dialogs;

import app.support.JavaFxTestSupport;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AddEditThesisDialogTest {

    @BeforeAll
    static void initFx() {
        JavaFxTestSupport.initToolkit();
    }

    @Test
    void constructsAddDialogForNewThesis() {
        JavaFxTestSupport.runOnFxThread(() -> {
            AddEditThesisDialog dialog = new AddEditThesisDialog(null);

            assertThat(dialog.getTitle()).isNotBlank();
            assertThat(dialog.getDialogPane()).isNotNull();
            assertThat(dialog.getDialogPane().getButtonTypes()).isNotEmpty();
        });
    }
}
