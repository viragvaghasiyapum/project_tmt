package app.services;

import app.integration.IntegrationTestBase;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ConfigServiceDropdownAdditionalIT extends IntegrationTestBase {

    @Test
    void dropdown_and_setting_helpers_cover_additional_branches() {
        ConfigService service = new ConfigService();

        ConfigService.clearDropdownCache();
        ConfigService.clearSettingsCache();

        service.addDropdownValue("language", " "); // ignored branch
        assertTrue(service.getDropdownValues("language").isEmpty());

        service.addDropdownValue("language", "German");
        service.addDropdownValue("language", "English");
        assertEquals(2, service.getDropdownValues("language").size());

        service.updateDropdownValue("language", "NotThere", "French"); // index -1 branch
        assertEquals(List.of("German", "English"), service.getDropdownValues("language"));

        service.saveSetting("custom_timeout", "15"); // save-to-general branch
        assertEquals("15", service.getSetting("custom_timeout", "0"));

        service.saveSettingWithCategory("scheduler", "enabled", "true");
        assertTrue(service.getBooleanSetting("enabled", false));

        service.reloadSettingsCache();
        assertEquals(15, service.getIntSetting("custom_timeout", 0));
    }
}
