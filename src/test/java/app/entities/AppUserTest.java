package app.entities;

import app.support.ReflectionTestHelper;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AppUserTest {

    @Test
    void defaultConstructor_setsTempRole() {
        AppUser user = new AppUser();

        assertThat(user.getRole()).isEqualTo("TEMP");
    }

    @Test
    void threeArgConstructor_setsFields() {
        AppUser user = new AppUser("alice", "secret-hash", "ADMIN");

        assertThat(user.getUsername()).isEqualTo("alice");
        assertThat(user.getPasswordHash()).isEqualTo("secret-hash");
        assertThat(user.getRole()).isEqualTo("ADMIN");
    }

    @Test
    void fourArgConstructor_setsEmail() {
        AppUser user = new AppUser("bob", "hash", "TEMP", "bob@uni-marburg.de");

        assertThat(user.getEmail()).isEqualTo("bob@uni-marburg.de");
    }

    @Test
    void exerciseBeanProperties_roundTripsValues() throws Exception {
        AppUser user = new AppUser();
        ReflectionTestHelper.exerciseBeanProperties(user);

        assertThat(user.getUsername()).isEqualTo("sample");
        assertThat(user.getRole()).isEqualTo("sample");
    }

    @Test
    void toString_containsUsernameAndRole() {
        AppUser user = new AppUser("carol", "hash", "ADMIN");

        assertThat(user.toString())
            .contains("carol")
            .contains("ADMIN")
            .contains("AppUser");
    }
}
