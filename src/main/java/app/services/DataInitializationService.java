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
            
            // Initialize default dropdown values if not exists
            initializeDropdownValues();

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
}
