package app;

import javafx.application.Platform;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.layout.Pane;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class MainStartTest {

    static class TestableMain extends Main {
        boolean initialized;
        boolean schedulerStarted;
        boolean schedulerStopped;

        @Override
        protected void initializeDatabase() {
            initialized = true;
        }

        @Override
        protected void startBackupScheduler() {
            schedulerStarted = true;
        }

        @Override
        protected void stopBackupScheduler() {
            schedulerStopped = true;
        }

        @Override
        protected Parent loadLoginRoot() {
            return new Pane();
        }

        @Override
        protected void applyMainStyles(Scene scene) {
        }

        @Override
        protected void showPrimaryStage(Stage primaryStage) {
        }
    }

    @Test
    void start_initializes_database_sets_stage_and_wires_close_handler() throws Exception {
        try {
            CountDownLatch startup = new CountDownLatch(1);
            Platform.startup(startup::countDown);
            startup.await(3, TimeUnit.SECONDS);
        } catch (IllegalStateException ignored) {
        }

        TestableMain app = new TestableMain();
        CountDownLatch done = new CountDownLatch(1);
        Throwable[] error = new Throwable[1];

        Platform.runLater(() -> {
            try {
                Stage stage = new Stage();
                app.start(stage);

                assertTrue(app.initialized);
                assertTrue(app.schedulerStarted);
                assertEquals("TMT - Login", stage.getTitle());
                assertNotNull(stage.getScene());
                assertFalse(stage.isResizable());
                assertNotNull(stage.getOnCloseRequest());

                stage.getOnCloseRequest().handle(null);
                assertTrue(app.schedulerStopped);
            } catch (Throwable t) {
                error[0] = t;
            } finally {
                done.countDown();
            }
        });

        assertTrue(done.await(5, TimeUnit.SECONDS));
        if (error[0] != null) {
            fail(error[0]);
        }
    }
}
