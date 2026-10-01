package app.ui.controllers;

import app.support.JavaFxTestSupport;
import app.utils.I18nManager;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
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
    void dashboardFillsHeightAndAlignsRowsAcrossWindowSizes() {
        JavaFxTestSupport.runOnFxThread(() -> {
            try {
                FXMLLoader loader = new FXMLLoader(getClass().getResource("/ui/main.fxml"));
                loader.setResources(I18nManager.getInstance().getBundle());
                BorderPane root = loader.load();
                new Scene(root, 1936, 1200);
                root.applyCss();
                root.layout();

                VBox contentArea = (VBox) loader.getNamespace().get("contentArea");
                VBox dashboard = (VBox) loader.getNamespace().get("dashboardContent");
                assertThat(dashboard.getHeight())
                    .isGreaterThanOrEqualTo(contentArea.getHeight() - 45);
                ScrollPane dashboardScroll = (ScrollPane) dashboard.getChildren().get(1);
                HBox columns = (HBox) dashboardScroll.getContent();
                VBox leftColumn = (VBox) columns.getChildren().get(0);
                VBox rightColumn = (VBox) columns.getChildren().get(1);
                assertThat(rightColumn.getHeight())
                    .isGreaterThanOrEqualTo(dashboardScroll.getViewportBounds().getHeight() - 20);
                for (int row = 0; row < 3; row++) {
                    Region leftTile = (Region) leftColumn.getChildren().get(row);
                    Region rightTile = (Region) rightColumn.getChildren().get(row);
                    assertThat(leftTile.getHeight()).isCloseTo(rightTile.getHeight(),
                        org.assertj.core.data.Offset.offset(1.0));
                }
                HBox lifecycleRow = (HBox) leftColumn.getChildren().get(0);
                for (Node tile : lifecycleRow.getChildren()) {
                    assertThat(((Region) tile).getHeight()).isCloseTo(lifecycleRow.getHeight(),
                        org.assertj.core.data.Offset.offset(1.0));
                }

                root.resize(1400, 850);
                root.layout();
                for (int row = 0; row < 3; row++) {
                    Region leftTile = (Region) leftColumn.getChildren().get(row);
                    Region rightTile = (Region) rightColumn.getChildren().get(row);
                    assertThat(leftTile.getHeight()).isCloseTo(rightTile.getHeight(),
                        org.assertj.core.data.Offset.offset(1.0));
                }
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
