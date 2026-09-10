package app.utils;

import org.junit.jupiter.api.Test;

import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;

class I18nManagerTest {

    @Test
    void getString_returnsLocalizedValue() {
        I18nManager i18n = I18nManager.getInstance();

        assertThat(i18n.getString("login.button")).isNotBlank();
    }

    @Test
    void setLocale_switchesBundleLanguage() {
        I18nManager i18n = I18nManager.getInstance();
        i18n.setLocale(Locale.GERMAN);
        String german = i18n.getString("login.button");

        i18n.setLocale(Locale.ENGLISH);
        String english = i18n.getString("login.button");

        assertThat(german).isNotEqualTo(english);
        assertThat(english).isEqualToIgnoringCase("login");
    }

    @Test
    void normalizeLanguageCode_mapsLegacyNames() {
        assertThat(I18nManager.normalizeLanguageCode("english")).isEqualTo("EN");
        assertThat(I18nManager.normalizeLanguageCode("deutsch")).isEqualTo("DE");
        assertThat(I18nManager.normalizeLanguageCode(null)).isEqualTo("DE");
    }

    @Test
    void localeFromLanguageCode_returnsExpectedLocale() {
        assertThat(I18nManager.localeFromLanguageCode("EN")).isEqualTo(Locale.ENGLISH);
        assertThat(I18nManager.localeFromLanguageCode("DE")).isEqualTo(Locale.GERMAN);
    }

    @Test
    void normalizeLanguageCode_supportsAdditionalLanguages() {
        assertThat(I18nManager.normalizeLanguageCode("french")).isEqualTo("FR");
        assertThat(I18nManager.normalizeLanguageCode("spanish")).isEqualTo("ES");
        assertThat(I18nManager.normalizeLanguageCode("französisch")).isEqualTo("FR");
        assertThat(I18nManager.normalizeLanguageCode("custom")).isEqualTo("CUSTOM");
    }

    @Test
    void getString_withParams_formatsMessage() {
        I18nManager i18n = I18nManager.getInstance();
        String formatted = i18n.getString("validation.error.required", "Field");
        assertThat(formatted).contains("Field");
    }

    @Test
    void getString_missingKey_returnsPlaceholder() {
        I18nManager i18n = I18nManager.getInstance();
        assertThat(i18n.getString("nonexistent.key.xyz")).startsWith("???");
    }

    @Test
    void normalizeSupportedAppLanguageCode_limitsToEnOrDe() {
        assertThat(I18nManager.normalizeSupportedAppLanguageCode("FR")).isEqualTo("DE");
        assertThat(I18nManager.normalizeSupportedAppLanguageCode("EN")).isEqualTo("EN");
    }

    @Test
    void getBundle_andLocale_areConsistent() {
        I18nManager i18n = I18nManager.getInstance();
        i18n.setLocale(Locale.GERMAN);
        assertThat(i18n.getCurrentLocale()).isEqualTo(Locale.GERMAN);
        assertThat(i18n.getBundle()).isNotNull();
    }
}
