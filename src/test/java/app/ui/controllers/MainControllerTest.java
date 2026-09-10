package app.ui.controllers;

import app.support.JavaFxTestSupport;
import app.utils.I18nManager;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MainControllerTest {

    @BeforeAll
    static void initFx() {
        JavaFxTestSupport.initToolkit();
    }

    @Test
    void loadsMainFxml() {
        JavaFxTestSupport.runOnFxThread(() -> {
            try {
                FXMLLoader loader = new FXMLLoader(getClass().getResource("/ui/main.fxml"));
                loader.setResources(I18nManager.getInstance().getBundle());
                Parent root = loader.load();

                assertThat(root).isNotNull();
                Object controller = loader.getController();
                assertThat(controller).isNotNull().isInstanceOf(MainController.class);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
    }
}
