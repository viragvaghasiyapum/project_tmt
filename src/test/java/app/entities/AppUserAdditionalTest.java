package app.entities;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AppUserAdditionalTest {

    @Test
    void three_arg_constructor_sets_expected_fields() {
        AppUser user = new AppUser("bob", "hash123", "USER");

        assertEquals("bob", user.getUsername());
        assertEquals("hash123", user.getPasswordHash());
        assertEquals("USER", user.getRole());
    }
}
