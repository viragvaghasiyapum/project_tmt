package app.ui.controllers;

import app.support.JavaFxTestSupport;
import app.utils.I18nManager;
import javafx.event.Event;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.input.ScrollEvent;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class DashboardControllerTest {

    @BeforeAll
    static void initFx() {
        JavaFxTestSupport.initToolkit();
    }

    @Test
    void loadsDashboardFxml() {
        JavaFxTestSupport.runOnFxThread(() -> {
            try {
                FXMLLoader loader = new FXMLLoader(getClass().getResource("/ui/dashboard.fxml"));
                loader.setResources(I18nManager.getInstance().getBundle());
                Parent root = loader.load();

                assertThat(root).isNotNull();
                Object controller = loader.getController();
                assertThat(controller).isNotNull().isInstanceOf(DashboardController.class);
                assertThat(loader.getNamespace().get("upcomingStartsList")).isInstanceOf(VBox.class);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
    }

    @Test
    void rightHandTilesShareHeightEvenWhenOneListHasManyRows() {
        JavaFxTestSupport.runOnFxThread(() -> {
            try {
                FXMLLoader loader = new FXMLLoader(getClass().getResource("/ui/dashboard.fxml"));
                loader.setResources(I18nManager.getInstance().getBundle());
                Region root = loader.load();
                new Scene(root, 1936, 1200);
                root.applyCss();
                root.layout();

                VBox starts = (VBox) loader.getNamespace().get("upcomingStartsTile");
                VBox deadlines = (VBox) loader.getNamespace().get("deadlineTile");
                VBox overdue = (VBox) loader.getNamespace().get("overdueTile");
                VBox overdueList = (VBox) loader.getNamespace().get("overdueList");
                VBox rightColumn = (VBox) starts.getParent();
                ScrollPane dashboardScroll = (ScrollPane) ((VBox) root).getChildren().get(1);
                assertThat(rightColumn.getHeight())
                    .isGreaterThanOrEqualTo(dashboardScroll.getViewportBounds().getHeight() - 20);
                assertThat(starts.getHeight()).isCloseTo(deadlines.getHeight(),
                    org.assertj.core.data.Offset.offset(1.0));
                assertThat(starts.getHeight()).isCloseTo(overdue.getHeight(),
                    org.assertj.core.data.Offset.offset(1.0));
                for (int i = 0; i < 20; i++) {
                    overdueList.getChildren().add(new Label("Overdue thesis " + i));
                }
                root.applyCss();
                root.layout();

                assertThat(starts.getHeight()).isGreaterThan(180);
                assertThat(starts.getHeight()).isCloseTo(deadlines.getHeight(),
                    org.assertj.core.data.Offset.offset(1.0));
                assertThat(starts.getHeight()).isCloseTo(overdue.getHeight(),
                    org.assertj.core.data.Offset.offset(1.0));
                assertThat(overdue.getBoundsInParent().getMaxY())
                    .isLessThanOrEqualTo(((VBox) overdue.getParent()).getHeight() + 1.0);
                for (VBox tile : new VBox[] {starts, deadlines, overdue}) {
                    ScrollPane listScroll = (ScrollPane) tile.getChildren().get(1);
                    assertThat(listScroll.getVbarPolicy()).isEqualTo(ScrollPane.ScrollBarPolicy.NEVER);
                    assertThat(listScroll.isPannable()).isTrue();
                }
                ScrollPane overdueScroll = (ScrollPane) overdue.getChildren().get(1);
                assertThat(overdueList.getLayoutBounds().getHeight())
                    .isGreaterThan(overdueScroll.getViewportBounds().getHeight());
                overdueScroll.setVvalue(0);
                Event.fireEvent(overdueList.getChildren().get(0), new ScrollEvent(
                    ScrollEvent.SCROLL, 0, 0, 0, 0,
                    false, false, false, false, false, false,
                    0, -120, 0, -120,
                    ScrollEvent.HorizontalTextScrollUnits.NONE, 0,
                    ScrollEvent.VerticalTextScrollUnits.NONE, 0,
                    0, null));
                assertThat(overdueScroll.getVvalue()).isGreaterThan(0);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
    }
}
