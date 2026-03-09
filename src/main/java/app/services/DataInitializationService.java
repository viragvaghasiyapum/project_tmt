package app.services;

import app.entities.AppUser;
import app.config.LogManager;
import app.config.HibernateUtil;
import app.utils.I18nManager;
import org.hibernate.Session;
import org.hibernate.Transaction;

import java.util.Locale;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;

/**
 * Service to initialize the database with default data
 */
public class DataInitializationService {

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
            clearOldDropdownCategories();
            
            // Initialize default dropdown values if not exists
            initializeDropdownValues();
            
            // Initialize application settings
            initializeApplicationSettings();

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
    
    private void initializeDropdownValues() {
        ConfigService configService = new ConfigService();
        
        // Initialize default examiners
        if (configService.getDropdownValues("examiner").isEmpty()) {
            configService.addDropdownValue("examiner", "Prof. Dr. John Smith");
            configService.addDropdownValue("examiner", "Prof. Dr. Jane Doe");
            configService.addDropdownValue("examiner", "Dr. Robert Johnson");
        }
        
        // Initialize default reviewers
        if (configService.getDropdownValues("reviewer").isEmpty()) {
            configService.addDropdownValue("reviewer", "Prof. Dr. Alice Brown");
            configService.addDropdownValue("reviewer", "Prof. Dr. Bob White");
            configService.addDropdownValue("reviewer", "Dr. Carol Green");
        }
        
        // Initialize default languages
        if (configService.getDropdownValues("language").isEmpty()) {
            configService.addDropdownValue("language", "EN");
            configService.addDropdownValue("language", "DE");
            configService.addDropdownValue("language", "FR");
        }
        
        // Initialize default degrees
        if (configService.getDropdownValues("degree").isEmpty()) {
            configService.addDropdownValue("degree", "Bachelor");
            configService.addDropdownValue("degree", "Master");
            configService.addDropdownValue("degree", "PhD");
        }
        
        // Initialize default fields of study
        if (configService.getDropdownValues("field_of_study").isEmpty()) {
            configService.addDropdownValue("field_of_study", "Computer Science");
            configService.addDropdownValue("field_of_study", "Business Administration");
            configService.addDropdownValue("field_of_study", "Engineering");
            configService.addDropdownValue("field_of_study", "Mathematics");
        }
    }
    
    private void clearOldDropdownCategories() {
        // Clear old structure where dropdowns had their own categories OR form_dropdowns with numbered keys
        Transaction transaction = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            transaction = session.beginTransaction();
            // Clear old individual category structure
            session.createMutationQuery(
                "DELETE FROM Config WHERE category IN ('examiner', 'reviewer', 'language', 'degree', 'field_of_study')")
                .executeUpdate();
            // Clear old form_dropdowns with numbered keys (examiner_1, examiner_2, etc.)
            session.createMutationQuery(
                "DELETE FROM Config WHERE category = 'form_dropdowns'")
                .executeUpdate();
            transaction.commit();
        } catch (Exception e) {
            if (transaction != null) {
                transaction.rollback();
            }
            LogManager.logSystemError("Error clearing old dropdown categories: ", e);
        }
    }
    
    private void initializeApplicationSettings() {
        ConfigService configService = new ConfigService();
        
        // Check if settings already exist - if so, don't reinitialize
        String existingLanguage = configService.getValue("general", "language", null);
        if (existingLanguage != null) {
            migrateLegacySettings(configService);
            return;
        }
        
        
        // General Tab Settings - canonical values (locale-independent)
        configService.saveSettingWithCategory("general", "language", "DE");
        configService.saveSettingWithCategory("general", "ui_font_size", "OFF");
        configService.saveSettingWithCategory("general", "notify_email_activity", "true");
        configService.saveSettingWithCategory("general", "notify_backup", "true");
        configService.saveSettingWithCategory("general", "notify_export_import", "true");
        configService.saveSettingWithCategory("general", "deadline_reminder_days", "7");
        
        // Backup Tab Settings - matches settings.fxml "backup" tab
        configService.saveSettingWithCategory("backup", "auto_backup", "false");
        configService.saveSettingWithCategory("backup", "backup_frequency", "DAILY");
        configService.saveSettingWithCategory("backup", "backup_time", "02:00");
        configService.saveSettingWithCategory("backup", "backup_location",
            System.getProperty("app.home", System.getProperty("user.home")) + java.io.File.separator + "backups");
        configService.saveSettingWithCategory("backup", "backup_retention", "30");
        
        // Scheduler Tab Settings - matches settings.fxml "scheduler" tab
        configService.saveSettingWithCategory("scheduler", "scheduler_start_time", "09:00");
        configService.saveSettingWithCategory("scheduler", "scheduler_frequency", "Once");
        configService.saveSettingWithCategory("scheduler", "scheduler_interval", "6");
        
        // Email & Templates Tab Settings - matches settings.fxml "email_and_templates" tab
        // SMTP Configuration
        configService.saveSettingWithCategory("email_and_templates", "email_notifications", "false");
        configService.saveSettingWithCategory("email_and_templates", "smtp_server", "smtp.gmail.com");
        configService.saveSettingWithCategory("email_and_templates", "smtp_port", "587");
        configService.saveSettingWithCategory("email_and_templates", "email_address", "");
        configService.saveSettingWithCategory("email_and_templates", "email_password", "");
        configService.saveSettingWithCategory("email_and_templates", "use_ssl", "true");
        
        // Email Notification Preferences
        configService.saveSettingWithCategory("email_and_templates", "notify_thesis_deadline", "true");
        configService.saveSettingWithCategory("email_and_templates", "notify_thesis_registration", "true");
        configService.saveSettingWithCategory("email_and_templates", "notify_thesis_submission_received", "true");
        
        // Email Templates (TextArea content)
        configService.saveSettingWithCategory("email_and_templates", "thesis_reminder_template", 
            "Dear {student_name},\n\nThis is a reminder that your thesis \"{thesis_title}\" is due on {deadline}.\n\nPlease ensure timely submission.\n\nBest regards");
        configService.saveSettingWithCategory("email_and_templates", "registration_confirmation_template",
            "Dear {student_name},\n\nYour thesis registration has been confirmed.\n\nThesis Title: {thesis_title}\nSupervisor: {supervisor_name}\nStart Date: {start_date}\nEnd Date: {end_date}\n\nBest regards");
        configService.saveSettingWithCategory("email_and_templates", "submission_received_template",
            "Dear {student_name},\n\nWe have received your thesis submission.\n\nThesis Title: {thesis_title}\nSubmission Date: {submission_date}\n\nYour submission will be reviewed soon.\n\nBest regards");
        
        // Document Template Paths (file paths for PDF templates)
        configService.saveSettingWithCategory("email_and_templates", "thesis_template", "");
        configService.saveSettingWithCategory("email_and_templates", "certificate_template", "");
    }

    private void migrateLegacySettings(ConfigService configService) {
        // Language -> canonical code
        String rawLanguage = configService.getValue("general", "language", "DE");
        String canonicalLanguage = I18nManager.normalizeSupportedAppLanguageCode(rawLanguage);
        if (!canonicalLanguage.equalsIgnoreCase(rawLanguage)) {
            configService.saveSettingWithCategory("general", "language", canonicalLanguage);
        }

        // Font size -> canonical code
        String rawFontSize = configService.getValue("general", "ui_font_size", "OFF");
        String canonicalFontSize = normalizeFontSizeCode(rawFontSize);
        if (!canonicalFontSize.equalsIgnoreCase(rawFontSize)) {
            configService.saveSettingWithCategory("general", "ui_font_size", canonicalFontSize);
        }

        // Backup frequency -> canonical code
        String rawFrequency = configService.getValue("backup", "backup_frequency", "DAILY");
        String canonicalFrequency = normalizeBackupFrequencyCode(rawFrequency);
        if (!canonicalFrequency.equalsIgnoreCase(rawFrequency)) {
            configService.saveSettingWithCategory("backup", "backup_frequency", canonicalFrequency);
        }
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
