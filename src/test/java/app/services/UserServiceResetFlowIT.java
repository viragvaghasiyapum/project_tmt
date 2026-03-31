package app.services;

import app.entities.AppUser;
import app.integration.IntegrationTestBase;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UserServiceResetFlowIT extends IntegrationTestBase {

    static class NonSendingEmailService extends EmailService {
        @Override
        public boolean sendEmail(String to, String subject, String body) {
            return true;
        }
    }

    static class ThrowingEmailService extends EmailService {
        @Override
        public boolean sendEmail(String to, String subject, String body) {
            throw new RuntimeException("SMTP unavailable");
        }
    }

    static class TestableUserService extends UserService {
        private final EmailService emailService;

        TestableUserService(EmailService emailService) {
            this.emailService = emailService;
        }

        @Override
        protected EmailService createEmailService() {
            return emailService;
        }
    }

    @Test
    void resetPassword_updates_password_and_allows_login_with_new_value() throws Exception {
        TestableUserService service = new TestableUserService(new NonSendingEmailService());

        String username = "reset_ok_" + System.nanoTime();
        assertTrue(service.register(username, "beforeReset", "USER"));

        AppUser user = service.getUserByUsername(username);
        assertNotNull(user);
        assertTrue(service.updateEmail(user.getId(), username + "@uni.de"));

        String newPassword = service.resetPasswordAndSendEmail(username + "@uni.de");
        assertNotNull(newPassword);
        assertEquals(12, newPassword.length());

        assertNull(service.authenticate(username, "beforeReset"));
        assertNotNull(service.authenticate(username, newPassword));
    }

    @Test
    void resetPassword_throws_when_provided_email_does_not_match_registered_email() {
        UserService service = new UserService() {
            @Override
            public AppUser getUserByEmail(String email) {
                AppUser user = new AppUser();
                user.setId(1L);
                user.setUsername("mismatch");
                user.setEmail("registered@uni.de");
                user.setPasswordHash("hash");
                return user;
            }
        };

        Exception ex = assertThrows(Exception.class,
                () -> service.resetPasswordAndSendEmail("provided@uni.de"));
        assertTrue(ex.getMessage().contains("does not match"));
    }

    @Test
    void resetPassword_throws_wrapped_message_when_email_send_fails() {
        TestableUserService service = new TestableUserService(new ThrowingEmailService());

        String username = "reset_mail_fail_" + System.nanoTime();
        assertTrue(service.register(username, "secret", "USER"));

        AppUser user = service.getUserByUsername(username);
        assertNotNull(user);
        assertTrue(service.updateEmail(user.getId(), username + "@uni.de"));

        Exception ex = assertThrows(Exception.class,
                () -> service.resetPasswordAndSendEmail(username + "@uni.de"));
        assertTrue(ex.getMessage().contains("Failed to send reset email"));
    }
}
