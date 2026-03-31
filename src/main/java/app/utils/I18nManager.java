package app.utils;

import java.text.MessageFormat;
import java.util.Locale;
import java.util.ResourceBundle;

/**
 * Internationalization manager for handling localized strings
 */
public class I18nManager {
    
    private static I18nManager instance;
    private ResourceBundle bundle;
    private Locale currentLocale;
    
    private static final String BUNDLE_NAME = "i18n.messages";
    
    private I18nManager() {
        // Default to German locale
        currentLocale = Locale.GERMAN;
        loadBundle();
    }
    
    public static I18nManager getInstance() {
        if (instance == null) {
            instance = new I18nManager();
        }
        return instance;
    }
    
    /**
     * Load or reload the resource bundle
     */
    private void loadBundle() {
        bundle = ResourceBundle.getBundle(BUNDLE_NAME, currentLocale);
    }
    
    /**
     * Get localized string by key
     * @param key The key in the properties file
     * @return The localized string
     */
    public String getString(String key) {
        try {
            return bundle.getString(key);
        } catch (Exception e) {
            return "???" + key + "???";
        }
    }
    
    /**
     * Get localized string with parameters
     * @param key The key in the properties file
     * @param params Parameters to replace in the string
     * @return The formatted localized string
     */
    public String getString(String key, Object... params) {
        try {
            String pattern = bundle.getString(key);
            return MessageFormat.format(pattern, params);
        } catch (Exception e) {
            return "???" + key + "???";
        }
    }
    
    /**
     * Change the current locale
     * @param locale The new locale
     */
    public void setLocale(Locale locale) {
        this.currentLocale = locale;
        loadBundle();
    }
    
    /**
     * Get the current locale
     * @return Current locale
     */
    public Locale getCurrentLocale() {
        return currentLocale;
    }
    
    /**
     * Get the resource bundle (useful for FXML integration)
     * @return The current resource bundle
     */
    public ResourceBundle getBundle() {
        return bundle;
    }

    /**
     * Normalize language selection/display value to canonical two-letter code.
     * Supports legacy stored display strings for backward compatibility.
     */
    public static String normalizeLanguageCode(String value) {
        if (value == null) {
            return "DE";
        }

        String raw = value.trim();
        if (raw.isEmpty()) {
            return "DE";
        }

        String upper = raw.toUpperCase(Locale.ROOT);
        if (upper.equals("EN") || upper.equals("DE") || upper.equals("FR") || upper.equals("ES")) {
            return upper;
        }

        String lower = raw.toLowerCase(Locale.ROOT);
        if (lower.equals("english") || lower.equals("englisch")) {
            return "EN";
        }
        if (lower.equals("german") || lower.equals("deutsch")) {
            return "DE";
        }
        if (lower.equals("french") || lower.equals("französisch") || lower.equals("franzoesisch")) {
            return "FR";
        }
        if (lower.equals("spanish") || lower.equals("spanisch")) {
            return "ES";
        }

        // Unknown values: preserve as uppercase to avoid destructive remapping.
        return upper;
    }

    /**
     * Map canonical language code to Java Locale.
     */
    public static Locale localeFromLanguageCode(String languageCode) {
        String code = normalizeSupportedAppLanguageCode(languageCode);
        switch (code) {
            case "EN":
                return Locale.ENGLISH;
            case "DE":
            default:
                return Locale.GERMAN;
        }
    }

    /**
     * App UI supports only EN/DE. Legacy values are normalized to nearest supported code.
     */
    public static String normalizeSupportedAppLanguageCode(String value) {
        String code = normalizeLanguageCode(value);
        return "EN".equals(code) ? "EN" : "DE";
    }
}
