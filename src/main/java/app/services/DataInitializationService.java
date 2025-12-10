package app.services;

import app.entities.AppUser;
import app.config.HibernateUtil;
import org.hibernate.Session;
import org.hibernate.Transaction;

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

            transaction.commit();

        } catch (Exception e) {
            if (transaction != null && transaction.getStatus().canRollback()) {
                transaction.rollback();
            }
            System.err.println("❌ Error initializing database: " + e.getMessage());
            e.printStackTrace();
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
            System.err.println("Error checking database: " + e.getMessage());
            e.printStackTrace();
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
            System.err.println("Error clearing old dropdown categories: " + e.getMessage());
        }
    }
    
    private void initializeApplicationSettings() {
        ConfigService configService = new ConfigService();
        
        // Check if settings already exist - if so, don't reinitialize
        String existingLanguage = configService.getValue("general", "language", null);
        if (existingLanguage != null) {
            return;
        }
        
        
        // General Tab Settings - matches settings.fxml "general" tab
        configService.saveSettingWithCategory("general", "language", "English");
        configService.saveSettingWithCategory("general", "notify_email_activity", "true");
        configService.saveSettingWithCategory("general", "notify_backup", "true");
        configService.saveSettingWithCategory("general", "notify_export_import", "true");
        configService.saveSettingWithCategory("general", "deadline_reminder_days", "7");
        
        // Backup Tab Settings - matches settings.fxml "backup" tab
        configService.saveSettingWithCategory("backup", "auto_backup", "false");
        configService.saveSettingWithCategory("backup", "backup_frequency", "Daily");
        configService.saveSettingWithCategory("backup", "backup_time", "02:00");
        configService.saveSettingWithCategory("backup", "backup_location", "./backups");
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
}
