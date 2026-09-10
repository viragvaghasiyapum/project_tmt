package app.services;

import app.entities.AppUser;
import app.support.DatabaseIntegrationTest;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class UserServiceIntegrationTest extends DatabaseIntegrationTest {

    private final UserService userService = new UserService();

    @Test
    void authenticatesSeededAdminUser() {
        AppUser user = userService.authenticate("admin", "admin");

        assertThat(user).isNotNull();
        assertThat(user.getUsername()).isEqualTo("admin");
        assertThat(user.getRole()).isEqualTo("ADMIN");
    }

    @Test
    void rejectsInvalidCredentials() {
        assertThat(userService.authenticate("admin", "wrong-password")).isNull();
        assertThat(userService.authenticate("unknown-user", "admin")).isNull();
    }

    @Test
    void registersAndFindsNewUser() {
        assertThat(userService.register("test.user", "secret123", "TEMP")).isTrue();

        AppUser loaded = userService.getUserByUsername("test.user");
        assertThat(loaded).isNotNull();
        assertThat(userService.authenticate("test.user", "secret123")).isNotNull();
    }

    @Test
    void preventsDuplicateRegistration() {
        assertThat(userService.register("dup.user", "secret123", "TEMP")).isTrue();
        assertThat(userService.register("dup.user", "other", "TEMP")).isFalse();
    }

    @Test
    void updatesPasswordAndUsername() {
        assertThat(userService.register("change.me", "old-pass", "TEMP")).isTrue();
        AppUser user = userService.getUserByUsername("change.me");
        assertThat(user).isNotNull();

        assertThat(userService.changePassword(user, "old-pass", "new-pass")).isTrue();
        assertThat(userService.authenticate("change.me", "new-pass")).isNotNull();

        assertThat(userService.updateUsername(user.getId(), "changed.user")).isTrue();
        assertThat(userService.getUserByUsername("changed.user")).isNotNull();
    }

    @Test
    void recoveryKeyFlowRotatesPassword() {
        assertThat(userService.register("recover.me", "start-pass", "TEMP")).isTrue();
        AppUser user = userService.getUserByUsername("recover.me");
        assertThat(userService.setRecoveryKey(user.getId(), "recovery-key")).isTrue();

        assertThat(userService.resetPasswordWithRecoveryKey("recover.me", "recovery-key", "reset-pass"))
            .isTrue();
        assertThat(userService.authenticate("recover.me", "reset-pass")).isNotNull();
    }

    @Test
    void listsAndDeletesUsers() {
        assertThat(userService.register("delete.me", "pass", "TEMP")).isTrue();
        AppUser user = userService.getUserByUsername("delete.me");

        List<AppUser> all = userService.getAll();
        assertThat(all).extracting(AppUser::getUsername).contains("delete.me");

        userService.delete(user);
        assertThat(userService.getUserByUsername("delete.me")).isNull();
    }

    @Test
    void updatePasswordById() {
        assertThat(userService.register("pass.id", "old", "TEMP")).isTrue();
        AppUser user = userService.getUserByUsername("pass.id");
        assertThat(userService.updatePassword(user.getId(), "new-secret")).isTrue();
        assertThat(userService.authenticate("pass.id", "new-secret")).isNotNull();
    }

    @Test
    void rotatePasswordAndRecoveryKey() {
        assertThat(userService.register("rotate.me", "start", "TEMP")).isTrue();
        AppUser user = userService.getUserByUsername("rotate.me");
        String recoveryKey = userService.updatePasswordAndRotateRecoveryKey(user.getId(), "rotated");
        assertThat(recoveryKey).isNotBlank();
        assertThat(userService.authenticate("rotate.me", "rotated")).isNotNull();
    }

    @Test
    void updatesEmailAndFindsByEmail() {
        assertThat(userService.register("email.user", "pass", "TEMP")).isTrue();
        AppUser user = userService.getUserByUsername("email.user");
        assertThat(userService.updateEmail(user.getId(), "email.user@uni-marburg.de")).isTrue();

        AppUser byEmail = userService.getUserByEmail("email.user@uni-marburg.de");
        assertThat(byEmail).isNotNull();
        assertThat(byEmail.getUsername()).isEqualTo("email.user");
    }
}
