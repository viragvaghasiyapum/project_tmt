package app.ui.controllers;

import app.support.JavaFxTestSupport;
import app.utils.I18nManager;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import java.lang.reflect.Field;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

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

    @Test
    void cancelledSettingsPromptDoesNotChangePageOrLoadDestination() {
        JavaFxTestSupport.runOnFxThread(() -> {
            try {
                FXMLLoader loader = new FXMLLoader(getClass().getResource("/ui/main.fxml"));
                loader.setResources(I18nManager.getInstance().getBundle());
                loader.load();
                MainController controller = loader.getController();
                SettingsController settings = mock(SettingsController.class);
                when(settings.confirmNavigationAway()).thenReturn(false);
                Field settingsField = MainController.class.getDeclaredField("settingsController");
                settingsField.setAccessible(true);
                settingsField.set(controller, settings);
                StackPane settingsHost = (StackPane) loader.getNamespace().get("settingsHost");
                settingsHost.setVisible(true);
                Node dashboard = (Node) loader.getNamespace().get("dashboardContent");
                dashboard.setVisible(false);
                Field activeNode = MainController.class.getDeclaredField("activeContentNode");
                activeNode.setAccessible(true);
                activeNode.set(controller, settingsHost);
                Label status = (Label) loader.getNamespace().get("statusLabel");
                String originalStatus = status.getText();

                ((Button) loader.getNamespace().get("importExportBtn")).fire();

                verify(settings).confirmNavigationAway();
                assertThat(settingsHost.isVisible()).isTrue();
                assertThat(((StackPane) loader.getNamespace().get("importExportHost")).getChildren()).isEmpty();
                assertThat(status.getText()).isEqualTo(originalStatus);
            } catch (Exception exception) {
                throw new RuntimeException(exception);
            }
        });
    }
}
