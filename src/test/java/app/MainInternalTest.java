package app;

import app.ui.JavaFxTestSupport;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.*;

class MainInternalTest extends JavaFxTestSupport {

    @Test
    void windows_text_rendering_configuration_handles_os_variants() throws Exception {
        Method configure = Main.class.getDeclaredMethod("configureWindowsTextRendering");
        configure.setAccessible(true);

        String oldOs = System.getProperty("os.name");
        String oldPrism = System.getProperty("prism.lcdtext");
        try {
            System.setProperty("os.name", "Linux");
            System.clearProperty("prism.lcdtext");
            configure.invoke(null);
            assertNull(System.getProperty("prism.lcdtext"));

            System.setProperty("os.name", "Windows 11");
            System.clearProperty("prism.lcdtext");
            configure.invoke(null);
            assertEquals("false", System.getProperty("prism.lcdtext"));

            System.setProperty("prism.lcdtext", "true");
            configure.invoke(null);
            assertEquals("true", System.getProperty("prism.lcdtext"));
        } finally {
            if (oldOs != null) {
                System.setProperty("os.name", oldOs);
            }
            if (oldPrism != null) {
                System.setProperty("prism.lcdtext", oldPrism);
            } else {
                System.clearProperty("prism.lcdtext");
            }
        }
    }

    @Test
    void load_bundled_font_missing_resource_does_not_throw() throws Exception {
        Main main = new Main();
        Method loadFont = Main.class.getDeclaredMethod("loadBundledFont", String.class);
        loadFont.setAccessible(true);

        assertDoesNotThrow(() -> loadFont.invoke(main, "/fonts/not-existing.ttf"));
    }

    @Test
    void main_method_sets_app_home_and_can_skip_javafx_launch() {
        String oldSkipLaunch = System.getProperty("tmt.skip.javafx.launch");
        String oldAppHome = System.getProperty("app.home");
        try {
            System.setProperty("tmt.skip.javafx.launch", "true");
            assertDoesNotThrow(() -> Main.main(new String[0]));
            assertNotNull(System.getProperty("app.home"));
        } finally {
            if (oldSkipLaunch != null) {
                System.setProperty("tmt.skip.javafx.launch", oldSkipLaunch);
            } else {
                System.clearProperty("tmt.skip.javafx.launch");
            }
            if (oldAppHome != null) {
                System.setProperty("app.home", oldAppHome);
            } else {
                System.clearProperty("app.home");
            }
        }
    }

}
