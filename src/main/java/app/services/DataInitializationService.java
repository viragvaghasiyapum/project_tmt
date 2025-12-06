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
}
