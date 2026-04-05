package app.config;

import app.entities.AppUser;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SessionManagerTest {

    @Test
    void singleton_login_logout_andCurrentUserAccess_work() {
        SessionManager managerA = SessionManager.getInstance();
        SessionManager managerB = SessionManager.getInstance();

        assertSame(managerA, managerB);

        managerA.logout();
        assertFalse(managerA.isLoggedIn());
        assertNull(managerA.getCurrentUser());
        assertNull(managerA.getCurrentUsername());
        assertNull(managerA.getCurrentUserRole());

        AppUser user = new AppUser("tester", "hash", "ADMIN");
        managerA.login(user);

        assertTrue(managerA.isLoggedIn());
        assertEquals("tester", managerA.getCurrentUsername());
        assertEquals("ADMIN", managerA.getCurrentUserRole());
        assertEquals(user, managerA.getCurrentUser());

        AppUser replacement = new AppUser("next", "hash2", "USER");
        managerA.setCurrentUser(replacement);
        assertEquals("next", managerA.getCurrentUsername());

        managerA.logout();
        assertFalse(managerA.isLoggedIn());
    }
}
