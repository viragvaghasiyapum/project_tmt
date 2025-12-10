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
        // Clear old structure where dropdowns had their own categories
        Transaction transaction = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            transaction = session.beginTransaction();
            session.createMutationQuery(
                "DELETE FROM Config WHERE category IN ('examiner', 'reviewer', 'language', 'degree', 'field_of_study')")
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
        
        // Clear all existing application settings (not dropdown values)
        configService.clearApplicationSettings();
        
        // General Tab Settings
        configService.saveSettingWithType("general", "language", "English", "string");
        configService.saveSettingWithType("general", "notify_deadline_type", "true", "boolean");
        configService.saveSettingWithType("general", "notify_email_activity_type", "true", "boolean");
        configService.saveSettingWithType("general", "notify_backup_type", "true", "boolean");
        configService.saveSettingWithType("general", "notify_export_import_type", "true", "boolean");
        configService.saveSettingWithType("general", "deadline_reminder_days", "7", "integer");
        
        // Backup Tab Settings
        configService.saveSettingWithType("backup", "auto_backup", "false", "boolean");
        configService.saveSettingWithType("backup", "backup_frequency", "Daily", "string");
        configService.saveSettingWithType("backup", "backup_time", "02:00", "string");
        configService.saveSettingWithType("backup", "backup_location", "./backups", "string");
        configService.saveSettingWithType("backup", "backup_retention", "30", "integer");
        
        // Email & Templates Tab Settings
        configService.saveSettingWithType("email", "email_notifications", "false", "boolean");
        configService.saveSettingWithType("email", "smtp_server", "smtp.gmail.com", "string");
        configService.saveSettingWithType("email", "smtp_port", "587", "integer");
        configService.saveSettingWithType("email", "email_address", "", "string");
        configService.saveSettingWithType("email", "email_password", "", "string");
        configService.saveSettingWithType("email", "use_ssl", "true", "boolean");
        
        // Email Notification Preferences
        configService.saveSettingWithType("email", "notify_thesis_deadline", "true", "boolean");
        configService.saveSettingWithType("email", "notify_thesis_registration", "true", "boolean");
        configService.saveSettingWithType("email", "notify_thesis_submission_received", "true", "boolean");
        
        // Scheduler Settings
        configService.saveSettingWithType("scheduler", "scheduler_start_time", "09:00", "string");
        configService.saveSettingWithType("scheduler", "scheduler_frequency", "Once", "string");
        configService.saveSettingWithType("scheduler", "scheduler_interval_hours", "6", "integer");
        
        // Email Templates
        configService.saveSettingWithType("email", "thesis_reminder_template", 
            "Dear {student_name},\n\nThis is a reminder that your thesis \"{thesis_title}\" is due on {deadline}.\n\nPlease ensure timely submission.\n\nBest regards", "text");
        configService.saveSettingWithType("email", "registration_confirmation_template",
            "Dear {student_name},\n\nYour thesis registration has been confirmed.\n\nThesis Title: {thesis_title}\nSupervisor: {supervisor_name}\nStart Date: {start_date}\nEnd Date: {end_date}\n\nBest regards", "text");
        configService.saveSettingWithType("email", "submission_received_template",
            "Dear {student_name},\n\nWe have received your thesis submission.\n\nThesis Title: {thesis_title}\nSubmission Date: {submission_date}\n\nYour submission will be reviewed soon.\n\nBest regards", "text");
        
        // Document Templates
        configService.saveSettingWithType("email", "thesis_registration_confirmation_template_path", "", "string");
        configService.saveSettingWithType("email", "thesis_submission_received_template_path", "", "string");
    }
}
