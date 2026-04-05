package app.services;

import app.entities.AppUser;
import app.integration.IntegrationTestBase;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UserServiceCoverageTest extends IntegrationTestBase {

    @Test
    void register_auth_update_delete_reset_and_edge_paths_work() throws Exception {
        UserService service = new UserService();

        String u1 = "alice_" + System.nanoTime();
        String u2 = "bob_" + System.nanoTime();

        assertTrue(service.register(u1, "secret", "ADMIN"));
        assertFalse(service.register(u1, "other", "ADMIN"));
        assertTrue(service.register(u2, "secret", "USER"));

        assertNull(service.authenticate(u1, "wrong"));
        AppUser user = service.authenticate(u1, "secret");
        assertNotNull(user);

        assertTrue(service.changePassword(user, "secret", "newSecret"));
        assertNull(service.authenticate(u1, "secret"));
        assertNotNull(service.authenticate(u1, "newSecret"));

        AppUser u1Entity = service.getUserByUsername(u1);
        AppUser u2Entity = service.getUserByUsername(u2);
        assertNotNull(u1Entity);
        assertNotNull(u2Entity);

        assertTrue(service.updateEmail(u1Entity.getId(), u1 + "@uni.de"));
        assertTrue(service.updateEmail(u2Entity.getId(), u2 + "@uni.de"));
        assertFalse(service.updateEmail(u1Entity.getId(), u2 + "@uni.de"));

        assertFalse(service.updateUsername(u1Entity.getId(), u2));
        assertTrue(service.updateUsername(u1Entity.getId(), u1 + "_upd"));

        assertTrue(service.updatePassword(u1Entity.getId(), "afterReset"));
        assertNull(service.authenticate(u1 + "_upd", "newSecret"));
        assertNotNull(service.authenticate(u1 + "_upd", "afterReset"));

        assertFalse(service.updateUsername(999999L, "none"));
        assertFalse(service.updatePassword(999999L, "none"));
        assertFalse(service.updateEmail(999999L, "none@uni.de"));

        String resetPwd = service.resetPasswordAndSendEmail(u1 + "@uni.de");
        assertEquals(12, resetPwd.length());
        assertNotNull(service.authenticate(u1 + "_upd", resetPwd));

        Exception missing = assertThrows(Exception.class,
                () -> service.resetPasswordAndSendEmail("missing@uni.de"));
        assertTrue(missing.getMessage().contains("No account found"));

        assertTrue(service.updateEmail(u2Entity.getId(), "   "));
        Exception noEmail = assertThrows(Exception.class,
                () -> service.resetPasswordAndSendEmail("   "));
        assertTrue(noEmail.getMessage().contains("does not have an email address registered"));

        AppUser loaded = service.findById(u1Entity.getId());
        assertNotNull(loaded);
        loaded.setRole("USER");
        assertDoesNotThrow(() -> service.update(loaded));

        assertNotNull(service.getUserByEmail(u1 + "@uni.de"));
        assertNull(service.getUserByEmail("none@uni.de"));
        assertFalse(service.getAll().isEmpty());

        assertDoesNotThrow(() -> service.delete(loaded));
        assertNull(service.getUserByUsername(u1 + "_upd"));
    }
}
