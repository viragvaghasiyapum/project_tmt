package app.services;

import app.entities.AppUser;
import app.entities.Config;
import app.config.LogManager;
import app.config.HibernateUtil;
import app.utils.I18nManager;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import org.hibernate.Session;
import org.hibernate.Transaction;

import java.lang.reflect.Type;
import java.util.Locale;
import java.util.List;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;

/**
 * Service to initialize the database with default data
 */
public class DataInitializationService {

    private static final Gson gson = new Gson();
    private static final Type STRING_LIST_TYPE = new TypeToken<List<String>>() {}.getType();

    private String hashPassword(String password) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(password.getBytes());
            return Base64.getEncoder().encodeToString(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("Error hashing password", e);
        }
    }

    public void initializeDefaultData() {
        Transaction transaction = null;
        Session session = null;
        try {
            session = HibernateUtil.getSessionFactory().openSession();
            transaction = session.beginTransaction();

            // Check if admin user exists
            Long adminCount = session.createQuery(
                "SELECT COUNT(u) FROM AppUser u WHERE u.username = :username", Long.class)
                .setParameter("username", "admin")
                .getSingleResult();

            if (adminCount == 0) {
                // Create default admin user only
                AppUser admin = new AppUser("admin", hashPassword("admin"), "ADMIN");
                session.persist(admin);
            }
            
            // Clear old dropdown structure (migration)
            clearOldDropdownCategories(session);
            
            // Initialize default dropdown values if not exists
            initializeDropdownValues(session);
            
            // Initialize application settings
            initializeApplicationSettings(session);

            // Normalize legacy preferred language values in thesis records
            migrateLegacyPreferredLanguageValues(session);

            transaction.commit();

        } catch (Exception e) {
            if (transaction != null && transaction.getStatus().canRollback()) {
                transaction.rollback();
            }
            LogManager.logSystemError("[ERROR] Error initializing database: ", e);
        } finally {
            if (session != null && session.isOpen()) {
                session.close();
            }
        }
    }

    public boolean isDatabaseEmpty() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Long userCount = session.createQuery("SELECT COUNT(u) FROM AppUser u", Long.class)
                    .getSingleResult();
            return userCount == null || userCount == 0;
        } catch (Exception e) {
            LogManager.logSystemError("Error checking database: ", e);
            return true;
        }
    }
    
    private void initializeDropdownValues(Session session) {
        ensureDropdownDefaults(session, "examiner", List.of(
            "Prof. Dr. John Smith",
            "Prof. Dr. Jane Doe",
            "Dr. Robert Johnson"
        ));

        ensureDropdownDefaults(session, "reviewer", List.of(
            "Prof. Dr. Alice Brown",
            "Prof. Dr. Bob White",
            "Dr. Carol Green"
        ));

        ensureDropdownDefaults(session, "language", List.of("EN", "DE", "FR"));
        ensureDropdownDefaults(session, "degree", List.of("Bachelor", "Master", "PhD"));
        ensureDropdownDefaults(session, "field_of_study", List.of(
            "Computer Science",
            "Business Administration",
            "Engineering",
            "Mathematics"
        ));
    }
    
    private void clearOldDropdownCategories(Session session) {
        session.createMutationQuery(
            "DELETE FROM Config WHERE category IN ('examiner', 'reviewer', 'language', 'degree', 'field_of_study')")
            .executeUpdate();
        session.createMutationQuery(
            "DELETE FROM Config WHERE category = 'form_dropdowns'")
            .executeUpdate();
    }
    
    private void initializeApplicationSettings(Session session) {
        String existingLanguage = getConfigValue(session, "general", "language");
        if (existingLanguage != null) {
            migrateLegacySettings(session);
            return;
        }
        
        
        // General Tab Settings - canonical values (locale-independent)
        upsertConfigValue(session, "general", "language", "DE");
        upsertConfigValue(session, "general", "ui_font_size", "OFF");
        upsertConfigValue(session, "general", "notify_email_activity", "true");
        upsertConfigValue(session, "general", "notify_backup", "true");
        upsertConfigValue(session, "general", "notify_export_import", "true");
        upsertConfigValue(session, "general", "deadline_reminder_days", "7");
        
        // Backup Tab Settings - matches settings.fxml "backup" tab
        upsertConfigValue(session, "backup", "auto_backup", "false");
        upsertConfigValue(session, "backup", "backup_frequency", "DAILY");
        upsertConfigValue(session, "backup", "backup_time", "02:00");
        upsertConfigValue(session, "backup", "backup_location",
            System.getProperty("app.home", System.getProperty("user.home")) + java.io.File.separator + "backups");
        upsertConfigValue(session, "backup", "backup_retention", "30");
        
        // Scheduler Tab Settings - matches settings.fxml "scheduler" tab
        upsertConfigValue(session, "scheduler", "scheduler_start_time", "09:00");
        upsertConfigValue(session, "scheduler", "scheduler_frequency", "Once");
        upsertConfigValue(session, "scheduler", "scheduler_interval", "6");
        
        // Email & Templates Tab Settings - matches settings.fxml "email_and_templates" tab
        // SMTP Configuration
        upsertConfigValue(session, "email_and_templates", "email_notifications", "false");
        upsertConfigValue(session, "email_and_templates", "smtp_server", "smtp.gmail.com");
        upsertConfigValue(session, "email_and_templates", "smtp_port", "587");
        upsertConfigValue(session, "email_and_templates", "email_address", "");
        upsertConfigValue(session, "email_and_templates", "email_password", "");
        upsertConfigValue(session, "email_and_templates", "use_ssl", "true");
        
        // Email Notification Preferences
        upsertConfigValue(session, "email_and_templates", "notify_thesis_deadline", "true");
        upsertConfigValue(session, "email_and_templates", "notify_thesis_registration", "true");
        upsertConfigValue(session, "email_and_templates", "notify_thesis_submission_received", "true");
        
        // Email Templates (TextArea content)
        upsertConfigValue(session, "email_and_templates", "thesis_reminder_template", 
            "Dear {student_name},\n\nThis is a reminder that your thesis \"{thesis_title}\" is due on {deadline}.\n\nPlease ensure timely submission.\n\nBest regards");
        upsertConfigValue(session, "email_and_templates", "registration_confirmation_template",
            "Dear {student_name},\n\nYour thesis registration has been confirmed.\n\nThesis Title: {thesis_title}\nSupervisor: {supervisor_name}\nStart Date: {start_date}\nEnd Date: {end_date}\n\nBest regards");
        upsertConfigValue(session, "email_and_templates", "submission_received_template",
            "Dear {student_name},\n\nWe have received your thesis submission.\n\nThesis Title: {thesis_title}\nSubmission Date: {submission_date}\n\nYour submission will be reviewed soon.\n\nBest regards");
        
        // Document Template Paths (file paths for PDF templates)
        upsertConfigValue(session, "email_and_templates", "thesis_template", "");
        upsertConfigValue(session, "email_and_templates", "certificate_template", "");
    }

    private void migrateLegacySettings(Session session) {
        // Language -> canonical code
        String rawLanguage = getConfigValueOrDefault(session, "general", "language", "DE");
        String canonicalLanguage = I18nManager.normalizeSupportedAppLanguageCode(rawLanguage);
        if (!canonicalLanguage.equalsIgnoreCase(rawLanguage)) {
            upsertConfigValue(session, "general", "language", canonicalLanguage);
        }

        // Font size -> canonical code
        String rawFontSize = getConfigValueOrDefault(session, "general", "ui_font_size", "OFF");
        String canonicalFontSize = normalizeFontSizeCode(rawFontSize);
        if (!canonicalFontSize.equalsIgnoreCase(rawFontSize)) {
            upsertConfigValue(session, "general", "ui_font_size", canonicalFontSize);
        }

        // Backup frequency -> canonical code
        String rawFrequency = getConfigValueOrDefault(session, "backup", "backup_frequency", "DAILY");
        String canonicalFrequency = normalizeBackupFrequencyCode(rawFrequency);
        if (!canonicalFrequency.equalsIgnoreCase(rawFrequency)) {
            upsertConfigValue(session, "backup", "backup_frequency", canonicalFrequency);
        }
    }

    private void ensureDropdownDefaults(Session session, String dropdownType, List<String> defaults) {
        Config config = findConfig(session, "form_dropdown_values", dropdownType);
        if (shouldInitializeDropdown(config)) {
            String jsonDefaults = gson.toJson(defaults);
            if (config == null) {
                session.persist(new Config("form_dropdown_values", dropdownType, jsonDefaults));
            } else {
                config.setValue(jsonDefaults);
            }
        }
    }

    private boolean shouldInitializeDropdown(Config config) {
        if (config == null || config.getValue() == null || config.getValue().isBlank()) {
            return true;
        }

        try {
            List<String> values = gson.fromJson(config.getValue(), STRING_LIST_TYPE);
            return values == null || values.isEmpty();
        } catch (Exception e) {
            return true;
        }
    }

    private Config findConfig(Session session, String category, String key) {
        return session.createQuery(
                "FROM Config WHERE category = :category AND key = :key", Config.class)
            .setParameter("category", category)
            .setParameter("key", key)
            .uniqueResult();
    }

    private String getConfigValue(Session session, String category, String key) {
        Config config = findConfig(session, category, key);
        return config != null ? config.getValue() : null;
    }

    private String getConfigValueOrDefault(Session session, String category, String key, String defaultValue) {
        String value = getConfigValue(session, category, key);
        return value != null ? value : defaultValue;
    }

    private void upsertConfigValue(Session session, String category, String key, String value) {
        Config config = findConfig(session, category, key);
        if (config == null) {
            session.persist(new Config(category, key, value));
            return;
        }
        config.setValue(value);
    }

    private String normalizeFontSizeCode(String value) {
        if (value == null) return "OFF";

        String upper = value.trim().toUpperCase(Locale.ROOT);
        if (upper.equals("OFF") || upper.equals("SMALL") || upper.equals("MEDIUM") || upper.equals("LARGE") || upper.equals("XLARGE")) {
            return upper;
        }

        if (value.contains("11px")) return "SMALL";
        if (value.contains("13px")) return "MEDIUM";
        if (value.contains("15px")) return "LARGE";
        if (value.contains("17px")) return "XLARGE";
        if (upper.startsWith("OFF") || upper.startsWith("AUS")) return "OFF";

        return "OFF";
    }

    private String normalizeBackupFrequencyCode(String value) {
        if (value == null) return "DAILY";

        String upper = value.trim().toUpperCase(Locale.ROOT);
        if (upper.equals("DAILY") || upper.equals("WEEKLY") || upper.equals("MONTHLY")) {
            return upper;
        }

        String lower = value.trim().toLowerCase(Locale.ROOT);
        if (lower.equals("daily") || lower.equals("täglich") || lower.equals("taeglich")) return "DAILY";
        if (lower.equals("weekly") || lower.equals("wöchentlich") || lower.equals("woechentlich")) return "WEEKLY";
        if (lower.equals("monthly") || lower.equals("monatlich")) return "MONTHLY";

        return "DAILY";
    }

    private void migrateLegacyPreferredLanguageValues(Session session) {
        // Keep migration explicit for known legacy values to avoid changing custom language codes.
        session.createMutationQuery(
            "UPDATE Thesis t SET t.preferredLang = 'DE' WHERE lower(t.preferredLang) IN ('de', 'german', 'deutsch')")
            .executeUpdate();

        session.createMutationQuery(
            "UPDATE Thesis t SET t.preferredLang = 'EN' WHERE lower(t.preferredLang) IN ('en', 'english', 'englisch')")
            .executeUpdate();

        session.createMutationQuery(
            "UPDATE Thesis t SET t.preferredLang = 'FR' WHERE lower(t.preferredLang) IN ('fr', 'french', 'franzoesisch', 'französisch')")
            .executeUpdate();

        session.createMutationQuery(
            "UPDATE Thesis t SET t.preferredLang = 'ES' WHERE lower(t.preferredLang) IN ('es', 'spanish', 'spanisch')")
            .executeUpdate();
    }
}
