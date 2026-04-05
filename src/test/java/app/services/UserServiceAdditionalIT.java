package app.services;

import app.integration.IntegrationTestBase;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UserServiceAdditionalIT extends IntegrationTestBase {

    @Test
    void update_methods_for_missing_user_ids_return_false() {
        UserService service = new UserService();

        assertFalse(service.updateUsername(999L, "newName"));
        assertFalse(service.updatePassword(999L, "newPass"));
        assertFalse(service.updateEmail(999L, "x@uni.de"));
    }

    @Test
    void resetPassword_throws_for_unknown_or_unconfigured_email() {
        UserService service = new UserService();

        Exception unknown = assertThrows(Exception.class,
                () -> service.resetPasswordAndSendEmail("missing@uni.de"));
        assertTrue(unknown.getMessage().contains("No account found"));

        String username = "tester_" + System.nanoTime();
        assertTrue(service.register(username, "secret", "USER"));

        Long userId = service.getUserByUsername(username).getId();
        assertTrue(service.updateEmail(userId, "   "));

        Exception noEmail = assertThrows(Exception.class,
            () -> service.resetPasswordAndSendEmail("   "));
        assertTrue(noEmail.getMessage().contains("does not have an email address registered"));
    }
}
