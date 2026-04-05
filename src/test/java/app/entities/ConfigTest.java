package app.entities;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class ConfigTest {

    @Test
    void constructors_getters_setters_andToString_work() {
        Config config = new Config("general", "theme", "dark");
        config.setId(1L);
        Instant now = Instant.now();
        config.setCreatedAt(now);
        config.setUpdatedAt(now);

        assertEquals(1L, config.getId());
        assertEquals("general", config.getCategory());
        assertEquals("theme", config.getKey());
        assertEquals("dark", config.getValue());
        assertEquals(now, config.getCreatedAt());
        assertEquals(now, config.getUpdatedAt());

        config.setCategory("backup");
        config.setKey("interval");
        config.setValue("30");

        assertEquals("backup", config.getCategory());
        assertEquals("interval", config.getKey());
        assertEquals("30", config.getValue());

        String asText = config.toString();
        assertTrue(asText.contains("Config{"));
        assertTrue(asText.contains("backup"));
        assertTrue(asText.contains("interval"));
    }
}
