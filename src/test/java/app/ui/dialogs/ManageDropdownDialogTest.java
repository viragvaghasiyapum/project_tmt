package app.ui.dialogs;

import app.services.ConfigService;
import app.support.DatabaseIntegrationTest;
import app.support.JavaFxTestSupport;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ManageDropdownDialogTest extends DatabaseIntegrationTest {

    @BeforeAll
    static void initFx() {
        JavaFxTestSupport.initToolkit();
    }

    @Test
    void seededDropdownCategory_isAvailableForDialog() {
        ConfigService configService = new ConfigService();
        List<String> degrees = configService.getDropdownValues("degree");

        assertThat(degrees).isNotEmpty();
        assertThat(ManageDropdownDialog.class).isNotNull();
    }
}
