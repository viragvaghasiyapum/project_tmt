package app.services;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.assertj.core.api.Assertions.assertThat;

class StartupPreferencesTest {

    private static Path appHome;

    @BeforeAll
    static void configureAppHome() throws Exception {
        appHome = Paths.get("target", "tmt-test-home").toAbsolutePath();
        System.setProperty("app.home", appHome.toString());
        Files.createDirectories(appHome.resolve("data"));
    }

    @Test
    void setAndGetLastLanguage_persistsValue() {
        StartupPreferences.setLastLanguage("EN");

        assertThat(StartupPreferences.getLastLanguage("DE")).isEqualTo("EN");

        StartupPreferences.setLastLanguage("DE");
        assertThat(StartupPreferences.getLastLanguage("EN")).isEqualTo("DE");
    }

    @Test
    void getLastLanguage_returnsDefaultWhenUnset() throws Exception {
        Path prefsFile = appHome.resolve("data").resolve("startup.properties");
        Files.deleteIfExists(prefsFile);

        assertThat(StartupPreferences.getLastLanguage("DE")).isEqualTo("DE");
    }
}
