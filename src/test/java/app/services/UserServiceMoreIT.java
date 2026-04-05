package app.services;

import app.entities.AppUser;
import app.integration.IntegrationTestBase;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UserServiceMoreIT extends IntegrationTestBase {

    @Test
    void update_delete_and_lookup_edge_paths_work() {
        UserService service = new UserService();

        assertTrue(service.register("tempUser", "secret", "USER"));
        AppUser user = service.getUserByUsername("tempUser");
        assertNotNull(user);

        user.setRole("ADMIN");
        service.update(user);

        AppUser updated = service.getUserByUsername("tempUser");
        assertNotNull(updated);
        assertEquals("ADMIN", updated.getRole());

        assertNull(service.getUserByEmail("missing@uni.de"));

        service.delete(updated);
        assertNull(service.getUserByUsername("tempUser"));
    }
}
