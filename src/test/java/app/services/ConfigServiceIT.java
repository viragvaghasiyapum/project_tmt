package app.services;

import app.entities.Config;
import app.integration.IntegrationTestBase;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ConfigServiceIT extends IntegrationTestBase {

    @Test
    void set_get_save_and_clear_settings_work() {
        ConfigService service = new ConfigService();

        service.setValue("general", "itemsPerPage", "50");
        service.setValue("backup", "enabled", "true");

        assertEquals("50", service.getValue("general", "itemsPerPage", "20"));
        assertEquals(50, service.getIntSetting("itemsPerPage", 20));
        assertTrue(service.getBooleanSetting("enabled", false));

        service.setValue("general", "itemsPerPage", "75");
        assertEquals("75", service.getValue("general", "itemsPerPage", "20"));

        service.saveSettingWithCategory("email", "smtpHost", "smtp.example.com");
        assertEquals("smtp.example.com", service.getValue("email", "smtpHost", "none"));

        Config byKey = service.findByKey("general", "itemsPerPage");
        assertNotNull(byKey);
        assertEquals("75", byKey.getValue());

        List<Config> generalConfigs = service.findByCategory("general");
        assertFalse(generalConfigs.isEmpty());

        service.clearApplicationSettings();
        assertEquals("fallback", service.getSetting("itemsPerPage", "fallback"));
    }

    @Test
    void dropdown_values_add_update_delete_and_deduplicate_work() {
        ConfigService service = new ConfigService();

        service.addDropdownValue("examiner", "Dr. A");
        service.addDropdownValue("examiner", "dr. a");

        List<String> values = service.getDropdownValues("examiner");
        assertEquals(1, values.size());
        assertEquals("Dr. A", values.getFirst());

        service.updateDropdownValue("examiner", "Dr. A", "Prof. A");
        values = service.getDropdownValues("examiner");
        assertEquals(List.of("Prof. A"), values);

        service.deleteDropdownValue("examiner", "Prof. A");
        values = service.getDropdownValues("examiner");
        assertTrue(values.isEmpty());
    }
}
