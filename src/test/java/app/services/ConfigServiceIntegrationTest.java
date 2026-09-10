package app.services;

import app.entities.Config;
import app.support.DatabaseIntegrationTest;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ConfigServiceIntegrationTest extends DatabaseIntegrationTest {

    private final ConfigService configService = new ConfigService();

    @Test
    void getAll_returnsSeededConfigRows() {
        List<Config> configs = configService.getAll();

        assertThat(configs).isNotEmpty();
    }

    @Test
    void getValue_returnsSeededBackupSetting() {
        String autoBackup = configService.getValue("backup", "auto_backup", "true");

        assertThat(autoBackup).isEqualTo("false");
    }

    @Test
    void getDropdownValues_returnsSeededDegrees() {
        List<String> degrees = configService.getDropdownValues("degree");

        assertThat(degrees).contains("Master", "Bachelor");
    }

    @Test
    void warmupDropdownCache_loadsWithoutError() {
        configService.warmupDropdownCache();

        List<String> values = configService.getDropdownValues("degree");
        assertThat(values).isNotEmpty();
    }

    @Test
    void setAndReadCustomValue() {
        configService.setValue("general", "test_key", "test_value");
        assertThat(configService.getValue("general", "test_key", "")).isEqualTo("test_value");
    }

    @Test
    void typedSettingsHelpers() {
        assertThat(configService.getBooleanSetting("auto_backup", true)).isFalse();
        assertThat(configService.getIntSetting("deadline_reminder_days", 0)).isGreaterThan(0);
        assertThat(configService.getSetting("language", "DE")).isNotBlank();
    }

    @Test
    void findByCategory_returnsGeneralSettings() {
        List<Config> general = configService.findByCategory("general");
        assertThat(general).isNotEmpty();
    }

    @Test
    void addDropdownValue_persists() {
        configService.addDropdownValue("degree", "Magister");
        assertThat(configService.getDropdownValues("degree")).contains("Magister");
    }

    @Test
    void findByKey_returnsNullForUnknownEntry() {
        assertThat(configService.findByKey("unknown_category", "missing_key")).isNull();
    }

    @Test
    void findById_returnsSeededRow() {
        Config config = configService.getAll().get(0);
        Config loaded = configService.findById(config.getId());
        assertThat(loaded).isNotNull();
        assertThat(loaded.getId()).isEqualTo(config.getId());
    }
}
