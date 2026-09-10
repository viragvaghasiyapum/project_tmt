package app.ui;

import app.support.JavaFxTestSupport;
import javafx.stage.Stage;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatCode;

class StageIconHelperTest {

    @BeforeAll
    static void initFx() {
        JavaFxTestSupport.initToolkit();
    }

    @Test
    void applyAppIcon_onFxThread_doesNotThrow() {
        JavaFxTestSupport.runOnFxThread(() -> {
            Stage stage = new Stage();
            assertThatCode(() -> StageIconHelper.applyAppIcon(stage)).doesNotThrowAnyException();
        });
    }
}
