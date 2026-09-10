package app.entities;

import app.support.ReflectionTestHelper;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ConfigTest {

    @Test
    void categoryConstructor_setsFields() {
        Config config = new Config("general", "ui_font_size", "18");

        assertThat(config.getCategory()).isEqualTo("general");
        assertThat(config.getKey()).isEqualTo("ui_font_size");
        assertThat(config.getValue()).isEqualTo("18");
    }

    @Test
    void exerciseBeanProperties_roundTripsValues() throws Exception {
        Config config = new Config();
        ReflectionTestHelper.exerciseBeanProperties(config);

        assertThat(config.getCategory()).isEqualTo("sample");
        assertThat(config.getKey()).isEqualTo("sample");
        assertThat(config.getValue()).isEqualTo("sample");
    }

    @Test
    void toString_containsCategoryAndKey() {
        Config config = new Config("backup", "auto_backup", "false");

        assertThat(config.toString())
            .contains("backup")
            .contains("auto_backup");
    }
}
