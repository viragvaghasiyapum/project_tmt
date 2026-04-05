package app.services;

import app.entities.Config;
import app.integration.IntegrationTestBase;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ConfigServiceAdditionalIT extends IntegrationTestBase {

    @Test
    void getAll_findById_save_delete_reload_and_warmup_paths_work() {
        ConfigService service = new ConfigService();

        Config cfg = new Config("general", "timezone", "UTC");
        service.save(cfg);

        List<Config> all = service.getAll();
        assertFalse(all.isEmpty());

        Config saved = service.findByKey("general", "timezone");
        assertNotNull(saved);

        Config persisted = all.stream()
            .filter(c -> "general".equals(c.getCategory()) && "timezone".equals(c.getKey()))
            .findFirst()
            .orElse(null);
        assertNotNull(persisted);

        Config byId = service.findById(persisted.getId());
        assertNotNull(byId);

        service.warmupCache();
        service.reloadSettingsCache();

        service.delete(persisted);
        assertNull(service.findByKey("general", "timezone"));
    }

    @Test
    void default_and_parse_fallback_branches_work() {
        ConfigService service = new ConfigService();

        assertEquals("fallback", service.getValue("general", "missing", "fallback"));
        service.setValue("general", "notInt", "x");

        assertEquals(42, service.getIntSetting("notInt", 42));
        assertFalse(service.getBooleanSetting("missingBool", false));
    }
}
