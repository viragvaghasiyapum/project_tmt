package app.config;

import app.entities.AppUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SessionManagerTest {

    private SessionManager sessionManager;

    @BeforeEach
    void setUp() {
        sessionManager = SessionManager.getInstance();
        sessionManager.logout();
    }

    @Test
    void loginSetsCurrentUser() {
        AppUser user = new AppUser("tester", "hash", "ADMIN", "tester@example.com");

        sessionManager.login(user);

        assertThat(sessionManager.isLoggedIn()).isTrue();
        assertThat(sessionManager.getCurrentUser()).isSameAs(user);
        assertThat(sessionManager.getCurrentUsername()).isEqualTo("tester");
        assertThat(sessionManager.getCurrentUserRole()).isEqualTo("ADMIN");
    }

    @Test
    void logoutClearsCurrentUser() {
        sessionManager.login(new AppUser("tester", "hash", "TEMP"));
        sessionManager.logout();

        assertThat(sessionManager.isLoggedIn()).isFalse();
        assertThat(sessionManager.getCurrentUser()).isNull();
        assertThat(sessionManager.getCurrentUsername()).isNull();
        assertThat(sessionManager.getCurrentUserRole()).isNull();
    }

    @Test
    void setCurrentUser_updatesSession() {
        AppUser user = new AppUser("setter", "hash", "ADMIN");
        sessionManager.setCurrentUser(user);

        assertThat(sessionManager.getCurrentUser()).isSameAs(user);
        assertThat(sessionManager.getCurrentUsername()).isEqualTo("setter");
    }
}
