package app;

import app.ui.JavaFxTestSupport;
import app.utils.I18nManager;
import javafx.application.Platform;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class MainDeepTest extends JavaFxTestSupport {

    @Test
    void start_method_executes_on_fx_thread() throws Exception {
        Main main = new Main();
        CountDownLatch latch = new CountDownLatch(1);
        final Throwable[] error = new Throwable[1];

        Platform.runLater(() -> {
            try {
                Stage stage = new Stage();
                main.start(stage);
            } catch (Throwable t) {
                error[0] = t;
            } finally {
                latch.countDown();
            }
        });

        assertTrue(latch.await(20, TimeUnit.SECONDS));
        assertNull(error[0]);
    }


    @Test
    void private_helper_methods_execute_without_throwing() throws Exception {
        Main main = new Main();

        Method applyLocale = Main.class.getDeclaredMethod("applyLocaleFromSettings", I18nManager.class);
        applyLocale.setAccessible(true);

        Method initCore = Main.class.getDeclaredMethod("initializeCoreData");
        initCore.setAccessible(true);

        Method initDeferred = Main.class.getDeclaredMethod("initializeDeferredServices");
        initDeferred.setAccessible(true);

        Method startBg = Main.class.getDeclaredMethod("startBackgroundInitialization");
        startBg.setAccessible(true);

        Method registerIcons = Main.class.getDeclaredMethod("registerGlobalStageIconPropagation");
        registerIcons.setAccessible(true);

        assertDoesNotThrow(() -> applyLocale.invoke(main, I18nManager.getInstance()));
        assertDoesNotThrow(() -> initCore.invoke(main));
        assertDoesNotThrow(() -> initDeferred.invoke(main));
        assertDoesNotThrow(() -> startBg.invoke(main));

        CountDownLatch latch = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                assertDoesNotThrow(() -> registerIcons.invoke(main));
            } finally {
                latch.countDown();
            }
        });
        assertTrue(latch.await(3, TimeUnit.SECONDS));
    }
}
