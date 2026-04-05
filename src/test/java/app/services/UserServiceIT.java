package app.services;

import app.entities.AppUser;
import app.integration.IntegrationTestBase;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UserServiceIT extends IntegrationTestBase {

    @Test
    void register_authenticate_changePassword_and_query_methods_work() {
        UserService service = new UserService();

        assertTrue(service.register("alice", "secret", "ADMIN"));
        assertFalse(service.register("alice", "other", "ADMIN"));

        assertNull(service.authenticate("alice", "wrong"));

        AppUser user = service.authenticate("alice", "secret");
        assertNotNull(user);
        assertEquals("alice", user.getUsername());

        assertTrue(service.changePassword(user, "secret", "newSecret"));
        assertNull(service.authenticate("alice", "secret"));
        assertNotNull(service.authenticate("alice", "newSecret"));

        assertEquals(1, service.getAll().size());
        assertNotNull(service.findById(user.getId()));
        assertNotNull(service.getUserByUsername("alice"));
    }

    @Test
    void update_username_email_and_password_work_with_uniqueness_checks() {
        UserService service = new UserService();

        assertTrue(service.register("alice", "secret", "ADMIN"));
        assertTrue(service.register("bob", "secret", "USER"));

        AppUser alice = service.getUserByUsername("alice");
        AppUser bob = service.getUserByUsername("bob");

        assertNotNull(alice);
        assertNotNull(bob);

        assertTrue(service.updateEmail(alice.getId(), "alice@uni.de"));
        assertTrue(service.updateEmail(bob.getId(), "bob@uni.de"));

        assertFalse(service.updateUsername(alice.getId(), "bob"));
        assertTrue(service.updateUsername(alice.getId(), "alice.updated"));

        assertFalse(service.updateEmail(alice.getId(), "bob@uni.de"));
        assertTrue(service.updatePassword(alice.getId(), "afterReset"));

        assertNull(service.authenticate("alice.updated", "secret"));
        assertNotNull(service.authenticate("alice.updated", "afterReset"));

        assertNotNull(service.getUserByEmail("alice@uni.de"));
    }
}
