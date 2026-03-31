package app;

import app.services.BackupSchedulerService;
import javafx.application.Platform;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.layout.Pane;
import javafx.stage.Stage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class MainMethodCoverageTest {

    @AfterEach
    void resetBackupSchedulerSingleton() {
        try {
            Field instanceField = BackupSchedulerService.class.getDeclaredField("instance");
            instanceField.setAccessible(true);
            instanceField.set(null, null);
        } catch (Exception ignored) {
        }
    }

    private static void ensureJavaFxStarted() throws Exception {
        try {
            CountDownLatch startup = new CountDownLatch(1);
            Platform.startup(startup::countDown);
            startup.await(3, TimeUnit.SECONDS);
        } catch (IllegalStateException ignored) {
            // JavaFX runtime already initialized.
        }
        Platform.setImplicitExit(false);
    }

    @Test
    void load_scene_style_and_stage_methods_execute_with_real_resources() throws Exception {
        ensureJavaFxStarted();

        Main main = new Main();
        Parent root = main.loadLoginRoot();
        assertNotNull(root);

        Scene scene = main.createLoginScene(root);
        assertEquals(500, scene.getWidth());
        assertEquals(700, scene.getHeight());

        main.applyMainStyles(scene);
        assertFalse(scene.getStylesheets().isEmpty());

        CountDownLatch done = new CountDownLatch(1);
        Throwable[] error = new Throwable[1];

        Platform.runLater(() -> {
            try {
                Stage stage = new Stage();
                main.configurePrimaryStage(stage, scene);

                assertEquals("TMT - Login", stage.getTitle());
                assertSame(scene, stage.getScene());
                assertFalse(stage.isResizable());

                main.setCloseHandler(stage);
                assertNotNull(stage.getOnCloseRequest());

                main.showPrimaryStage(stage);
                assertTrue(stage.isShowing());

                stage.hide();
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

    @Test
    void scheduler_methods_execute_without_throwing() {
        Main main = new Main();

        assertDoesNotThrow(main::startBackupScheduler);
        assertDoesNotThrow(main::stopBackupScheduler);
    }
}
