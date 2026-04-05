package app.entities;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class AppUserTest {

    @Test
    void constructors_getters_setters_andToString_work() {
        AppUser defaultUser = new AppUser();
        assertEquals("TEMP", defaultUser.getRole());

        AppUser user = new AppUser("alice", "hash", "ADMIN", "alice@example.com");
        user.setId(10L);
        Instant now = Instant.now();
        user.setCreatedAt(now);
        user.setUpdatedAt(now);

        assertEquals(10L, user.getId());
        assertEquals("alice", user.getUsername());
        assertEquals("hash", user.getPasswordHash());
        assertEquals("ADMIN", user.getRole());
        assertEquals("alice@example.com", user.getEmail());
        assertEquals(now, user.getCreatedAt());
        assertEquals(now, user.getUpdatedAt());

        String asText = user.toString();
        assertTrue(asText.contains("AppUser{"));
        assertTrue(asText.contains("alice"));
        assertTrue(asText.contains("ADMIN"));
    }
}
