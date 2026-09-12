package app.services;

import app.entities.AppUser;
import app.entities.Config;
import app.config.LogManager;
import app.config.HibernateUtil;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import org.hibernate.Session;
import org.hibernate.Transaction;

import java.lang.reflect.Type;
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

            // Ensure required default users exist
            ensureDefaultUser(session, "admin", "admin", "ADMIN", "admin-recovery");
            ensureDefaultUser(session, "temp", "temp", "TEMP", "temp-recovery");
            
            // Clear old dropdown structure (migration)
            clearOldDropdownCategories(session);
            
            // Initialize default dropdown values if not exists
            initializeDropdownValues(session);
            
            // Initialize application settings
            initializeApplicationSettings(session);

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

    public boolean initializeDefaultDataIfFreshInstall() {
        if (!isDatabaseEmpty()) {
            return false;
        }

        initializeDefaultData();
        return true;
    }

    /** Adds newly introduced dropdown categories without changing existing lists. */
    public void ensureCurrentDropdownDefaults() {
        Transaction transaction = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            transaction = session.beginTransaction();
            initializeDropdownValues(session);
            transaction.commit();
            ConfigService.clearDropdownCache();
        } catch (Exception exception) {
            if (transaction != null && transaction.getStatus().canRollback()) {
                transaction.rollback();
            }
            LogManager.logSystemError("Could not initialize current dropdown defaults", exception);
        }
    }

    public void initializeDefaultSettings() {
        Transaction transaction = null;
        Session session = null;
        try {
            session = HibernateUtil.getSessionFactory().openSession();
            transaction = session.beginTransaction();

            initializeApplicationSettings(session);

            transaction.commit();
        } catch (Exception e) {
            if (transaction != null && transaction.getStatus().canRollback()) {
                transaction.rollback();
            }
            LogManager.logSystemError("[ERROR] Error initializing default settings: ", e);
        } finally {
            if (session != null && session.isOpen()) {
                session.close();
            }
        }
    }

    public boolean isDatabaseEmpty() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Long thesisCount = session.createQuery("SELECT COUNT(t) FROM Thesis t", Long.class)
                    .getSingleResult();
            return thesisCount == null || thesisCount == 0;
        } catch (Exception e) {
            LogManager.logSystemError("Error checking database: ", e);
            return true;
        }
    }

    private void ensureDefaultUser(Session session, String username, String password, String role, String recoveryKey) {
        AppUser existingUser = session.createQuery(
            "FROM AppUser u WHERE u.username = :username", AppUser.class)
            .setParameter("username", username)
            .uniqueResult();

        if (existingUser != null) {
            if (existingUser.getRecoveryKeyHash() == null || existingUser.getRecoveryKeyHash().isBlank()) {
                existingUser.setRecoveryKeyHash(hashPassword(recoveryKey));
            }
            return;
        }

        AppUser user = new AppUser(username, hashPassword(password), role);
        user.setRecoveryKeyHash(hashPassword(recoveryKey));
        session.persist(user);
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
        ensureDropdownDefaults(session, "examination_regulations", List.of(
            "Summer 2018",
            "Winter 2023/24",
            "Other"
        ));
    }
    
    private void clearOldDropdownCategories(Session session) {
        session.createMutationQuery(
            "DELETE FROM Config WHERE category IN ('examiner', 'reviewer', 'language', 'degree', 'field_of_study', 'examination_regulations')")
            .executeUpdate();
        session.createMutationQuery(
            "DELETE FROM Config WHERE category = 'form_dropdowns'")
            .executeUpdate();
    }
    
    private void initializeApplicationSettings(Session session) {
        String existingLanguage = getConfigValue(session, "general", "language");
        if (existingLanguage != null) {
            migrateLegacyTemplateKeys(session);
            return;
        }
        
        
        // General Tab Settings - canonical values (locale-independent)
        upsertConfigValue(session, "general", "language", "DE");
        upsertConfigValue(session, "general", "ui_font_size", "OFF");
        upsertConfigValue(session, "general", "notify_backup", "true");
        upsertConfigValue(session, "general", "notify_export_import", "true");
        upsertConfigValue(session, "general", "deadline_reminder_days", "7");
        
        // Backup Tab Settings - matches settings.fxml "backup" tab
        upsertConfigValue(session, "backup", "auto_backup", "false");
        upsertConfigValue(session, "backup", "backup_frequency", "DAILY");
        upsertConfigValue(session, "backup", "backup_time", "02:00");
        upsertConfigValue(session, "backup", "backup_location", "");
        upsertConfigValue(session, "backup", "backup_retention", "30");
        
        // Email Templates (TextArea content)
        upsertConfigValue(session, "email_and_templates", "thesis_reminder_template", 
            "Dear {student_name},\n\nThis is a reminder that your thesis \"{thesis_title}\" is due on {deadline}.\n\nPlease ensure timely submission.\n\nBest regards");
        upsertConfigValue(session, "email_and_templates", "registration_confirmation_template",
            "Dear {student_name},\n\nYour thesis registration has been confirmed.\n\nThesis Title: {thesis_title}\nSupervisor: {supervisor_name}\nStart Date: {start_date}\nEnd Date: {end_date}\n\nBest regards");
        upsertConfigValue(session, "email_and_templates", "submission_received_template",
            "Dear {student_name},\n\nWe have received your thesis submission.\n\nThesis Title: {thesis_title}\nSubmission Date: {submission_date}\n\nYour submission will be reviewed soon.\n\nBest regards");

        migrateLegacyTemplateKeys(session);
    }

    private void migrateLegacyTemplateKeys(Session session) {
        String legacyDeadlineTemplate = getConfigValue(session, "email_and_templates", "deadline_reminder_template");
        if (legacyDeadlineTemplate != null && !legacyDeadlineTemplate.isBlank()) {
            String thesisReminderTemplate = getConfigValue(session, "email_and_templates", "thesis_reminder_template");
            if (thesisReminderTemplate == null || thesisReminderTemplate.isBlank()) {
                upsertConfigValue(session, "email_and_templates", "thesis_reminder_template", legacyDeadlineTemplate);
            }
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

    private void upsertConfigValue(Session session, String category, String key, String value) {
        Config config = findConfig(session, category, key);
        if (config == null) {
            session.persist(new Config(category, key, value));
            return;
        }
        config.setValue(value);
    }

}
