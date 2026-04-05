package app.services;

import app.entities.AppUser;
import app.integration.IntegrationTestBase;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DataInitializationServiceIT extends IntegrationTestBase {

    @Test
    void initializeDefaultData_createsAdmin_settings_and_dropdowns() {
        DataInitializationService service = new DataInitializationService();

        assertTrue(service.isDatabaseEmpty());

        service.initializeDefaultData();

        UserService userService = new UserService();
        AppUser admin = userService.getUserByUsername("admin");
        assertNotNull(admin);

        ConfigService configService = new ConfigService();
        assertFalse(configService.getDropdownValues("examiner").isEmpty());
        assertFalse(configService.getDropdownValues("reviewer").isEmpty());
        assertNotNull(configService.getValue("general", "language", null));

        service.initializeDefaultData();
        assertEquals(1, userService.getAll().stream().filter(u -> "admin".equals(u.getUsername())).count());
    }
}
