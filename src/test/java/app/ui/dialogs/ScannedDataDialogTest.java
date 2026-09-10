package app.ui.dialogs;

import app.support.JavaFxTestSupport;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ScannedDataDialogTest {

    private static final String VALID_JSON = """
        {
          "student_id": "STU90001",
          "name": "Anna",
          "surname": "Schmidt",
          "uni_email": "anna.schmidt@uni-marburg.de"
        }
        """;

    @BeforeAll
    static void initFx() {
        JavaFxTestSupport.initToolkit();
    }

    @Test
    void parsesValidJsonPayload() {
        JavaFxTestSupport.runOnFxThread(() -> {
            ScannedDataDialog dialog = new ScannedDataDialog(VALID_JSON);

            assertThat(dialog.isValidJson()).isTrue();
            Map<String, String> parsed = dialog.getParsedData();
            assertThat(parsed)
                .containsEntry("student_id", "STU90001")
                .containsEntry("name", "Anna");
            assertThat(dialog.getRawData()).isEqualTo(VALID_JSON);
        });
    }

    @Test
    void invalidPayload_isNotValidJson() {
        JavaFxTestSupport.runOnFxThread(() -> {
            ScannedDataDialog dialog = new ScannedDataDialog("not-json");

            assertThat(dialog.isValidJson()).isFalse();
            assertThat(dialog.getParsedData()).isEmpty();
        });
    }
}
