package app;

import app.utils.I18nManager;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

class MainCoverageTest {

    @Test
    void private_startup_helpers_execute_without_throwing() throws Exception {
        Main main = new Main();

        Method loadBundledFont = Main.class.getDeclaredMethod("loadBundledFont", String.class);
        loadBundledFont.setAccessible(true);
        assertDoesNotThrow(() -> loadBundledFont.invoke(main, "/fonts/SourceSans3-Regular.ttf"));
        assertDoesNotThrow(() -> loadBundledFont.invoke(main, "/fonts/does-not-exist.ttf"));

        Method initializeCoreData = Main.class.getDeclaredMethod("initializeCoreData");
        initializeCoreData.setAccessible(true);
        assertDoesNotThrow(() -> initializeCoreData.invoke(main));

        Method applyLocaleFromSettings = Main.class.getDeclaredMethod("applyLocaleFromSettings", I18nManager.class);
        applyLocaleFromSettings.setAccessible(true);
        assertDoesNotThrow(() -> applyLocaleFromSettings.invoke(main, I18nManager.getInstance()));

        Method initializeDeferredServices = Main.class.getDeclaredMethod("initializeDeferredServices");
        initializeDeferredServices.setAccessible(true);
        assertDoesNotThrow(() -> initializeDeferredServices.invoke(main));

        Method startBackgroundInitialization = Main.class.getDeclaredMethod("startBackgroundInitialization");
        startBackgroundInitialization.setAccessible(true);
        assertDoesNotThrow(() -> startBackgroundInitialization.invoke(main));
    }
}
