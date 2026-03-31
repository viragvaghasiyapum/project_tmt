package app.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;

class DatabaseConfigTest {

    @Test
    void class_is_instantiable() {
        assertNotNull(new DatabaseConfig());
    }
}
