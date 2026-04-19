package app.services;

import app.config.LogManager;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

/**
 * Lightweight startup preferences persisted outside the DB for fast app boot.
 */
public final class StartupPreferences {

    private static final String FILE_NAME = "startup.properties";
    private static final String KEY_LANGUAGE = "language";

    private StartupPreferences() {
    }

    public static String getLastLanguage(String defaultValue) {
        Properties properties = load();
        String value = properties.getProperty(KEY_LANGUAGE);
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        return value;
    }

    public static void setLastLanguage(String languageCode) {
        if (languageCode == null || languageCode.isBlank()) {
            return;
        }

        try {
            Properties properties = load();
            properties.setProperty(KEY_LANGUAGE, languageCode.trim());

            Path file = getPreferencesFile();
            Files.createDirectories(file.getParent());
            try (OutputStream outputStream = Files.newOutputStream(file)) {
                properties.store(outputStream, "TMT startup preferences");
            }
        } catch (IOException e) {
            LogManager.logSystemWarning("Could not persist startup preferences - " + e.getMessage());
        }
    }

    private static Properties load() {
        Properties properties = new Properties();
        Path file = getPreferencesFile();
        if (!Files.exists(file)) {
            return properties;
        }

        try (InputStream inputStream = Files.newInputStream(file)) {
            properties.load(inputStream);
        } catch (IOException e) {
            LogManager.logSystemWarning("Could not read startup preferences - " + e.getMessage());
        }
        return properties;
    }

    private static Path getPreferencesFile() {
        String appHome = System.getProperty("app.home", ".");
        return Paths.get(appHome, "data", FILE_NAME);
    }
}
