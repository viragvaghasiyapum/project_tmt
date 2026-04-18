package app.services;

import app.entities.AppUser;
import app.config.LogManager;
import app.config.HibernateUtil;
import org.hibernate.Session;
import org.hibernate.Transaction;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;

public class UserService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    
    // Simple password hashing using SHA-256 (for demo purposes)
    // In production, use BCrypt or similar
    private String hashPassword(String password) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(password.getBytes());
            return Base64.getEncoder().encodeToString(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("Error hashing password", e);
        }
    }
    
    // Authenticate user
    public AppUser authenticate(String username, String password) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            AppUser user = session.createQuery(
                "FROM AppUser WHERE username = :username", AppUser.class)
                .setParameter("username", username)
                .setReadOnly(true)
                .uniqueResult();
            
            if (user == null) {
                return null;
            }
            
            if (verifyPassword(password, user.getPasswordHash())) {
                return user;
            }
        } catch (Exception e) {
            LogManager.logSystemError("Error during authentication: ", e);
        }
        
        return null;
    }
    
    private boolean verifyPassword(String plainPassword, String hashedPassword) {
        return hashPassword(plainPassword).equals(hashedPassword);
    }

    private boolean verifyRecoveryKey(String plainRecoveryKey, String hashedRecoveryKey) {
        if (plainRecoveryKey == null || hashedRecoveryKey == null) {
            return false;
        }
        return hashPassword(plainRecoveryKey).equals(hashedRecoveryKey);
    }
    
    // Register new user
    public boolean register(String username, String password, String role) {
        Transaction transaction = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            // Check if username already exists using HQL
            Long count = session.createQuery(
                "SELECT COUNT(u) FROM AppUser u WHERE u.username = :username", Long.class)
                .setParameter("username", username)
                .setReadOnly(true)
                .getSingleResult();
            
            if (count > 0) {
                LogManager.logSystemWarning("Username already exists: " + username);
                return false;
            }
            
            // Create new user
            AppUser newUser = new AppUser(username, hashPassword(password), role);
            
            transaction = session.beginTransaction();
            session.persist(newUser);
            transaction.commit();
            
            return true;
        } catch (Exception e) {
            if (transaction != null) {
                transaction.rollback();
            }
            LogManager.logSystemError("Error during registration: ", e);
            return false;
        }
    }
    
    // Get user by ID
    public AppUser findById(Long id) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.get(AppUser.class, id);
        } catch (Exception e) {
            LogManager.logSystemError("Error finding user: ", e);
            return null;
        }
    }
    
    // Get user by username
    public AppUser getUserByUsername(String username) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery(
                "FROM AppUser WHERE username = :username", AppUser.class)
                .setParameter("username", username)
                .setReadOnly(true)
                .uniqueResult();
        } catch (Exception e) {
            LogManager.logSystemError("Error finding user by username: ", e);
            return null;
        }
    }
    
    // Get all users
    public List<AppUser> getAll() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery("FROM AppUser", AppUser.class)
                .setReadOnly(true)
                .getResultList();
        } catch (Exception e) {
            LogManager.logSystemError("Error fetching users: ", e);
            return List.of();
        }
    }
    
    // Update user
    public void update(AppUser user) {
        Transaction transaction = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            transaction = session.beginTransaction();
            session.merge(user);
            transaction.commit();
        } catch (Exception e) {
            if (transaction != null) {
                transaction.rollback();
            }
            LogManager.logSystemError("Error updating user: ", e);
        }
    }
    
    // Delete user
    public void delete(AppUser user) {
        Transaction transaction = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            transaction = session.beginTransaction();
            session.remove(user);
            transaction.commit();
        } catch (Exception e) {
            if (transaction != null) {
                transaction.rollback();
            }
            LogManager.logSystemError("Error deleting user: ", e);
        }
    }
    
    // Change password
    public boolean changePassword(AppUser user, String oldPassword, String newPassword) {
        if (!verifyPassword(oldPassword, user.getPasswordHash())) {
            LogManager.logSystemWarning("Invalid old password");
            return false;
        }
        
        user.setPasswordHash(hashPassword(newPassword));
        update(user);
        return true;
    }
    
    // Update username
    public boolean updateUsername(Long userId, String newUsername) {
        Transaction transaction = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            // Check if username already exists
            Long count = session.createQuery(
                "SELECT COUNT(u) FROM AppUser u WHERE u.username = :username AND u.id != :userId", Long.class)
                .setParameter("username", newUsername)
                .setParameter("userId", userId)
                .getSingleResult();
            
            if (count > 0) {
                LogManager.logSystemWarning("Username already exists: " + newUsername);
                return false;
            }
            
            transaction = session.beginTransaction();
            AppUser user = session.get(AppUser.class, userId);
            if (user != null) {
                user.setUsername(newUsername);
                session.merge(user);
                transaction.commit();
                return true;
            }
            return false;
        } catch (Exception e) {
            if (transaction != null) {
                transaction.rollback();
            }
            LogManager.logSystemError("Error updating username: ", e);
            return false;
        }
    }
    
    // Update password
    public boolean updatePassword(Long userId, String newPassword) {
        Transaction transaction = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            transaction = session.beginTransaction();
            AppUser user = session.get(AppUser.class, userId);
            if (user != null) {
                user.setPasswordHash(hashPassword(newPassword));
                session.merge(user);
                transaction.commit();
                return true;
            }
            return false;
        } catch (Exception e) {
            if (transaction != null) {
                transaction.rollback();
            }
            LogManager.logSystemError("Error updating password: ", e);
            return false;
        }
    }

    public boolean resetPasswordWithRecoveryKey(String username, String recoveryKey, String newPassword) {
        if (username == null || username.trim().isEmpty() ||
            recoveryKey == null || recoveryKey.trim().isEmpty() ||
            newPassword == null || newPassword.isEmpty()) {
            return false;
        }

        Transaction transaction = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            AppUser user = session.createQuery(
                "FROM AppUser WHERE username = :username", AppUser.class)
                .setParameter("username", username.trim())
                .uniqueResult();

            if (user == null || !verifyRecoveryKey(recoveryKey.trim(), user.getRecoveryKeyHash())) {
                return false;
            }

            transaction = session.beginTransaction();
            user.setPasswordHash(hashPassword(newPassword));
            session.merge(user);
            transaction.commit();
            return true;
        } catch (Exception e) {
            if (transaction != null) {
                transaction.rollback();
            }
            LogManager.logSystemError("Error resetting password with recovery key: ", e);
            return false;
        }
    }

    public boolean setRecoveryKey(Long userId, String recoveryKey) {
        if (recoveryKey == null || recoveryKey.trim().isEmpty()) {
            return false;
        }

        Transaction transaction = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            transaction = session.beginTransaction();
            AppUser user = session.get(AppUser.class, userId);
            if (user == null) {
                return false;
            }
            user.setRecoveryKeyHash(hashPassword(recoveryKey.trim()));
            session.merge(user);
            transaction.commit();
            return true;
        } catch (Exception e) {
            if (transaction != null) {
                transaction.rollback();
            }
            LogManager.logSystemError("Error setting recovery key: ", e);
            return false;
        }
    }
    
    // Update email
    public boolean updateEmail(Long userId, String newEmail) {
        Session session = null;
        Transaction transaction = null;
        try {
            session = HibernateUtil.getSessionFactory().openSession();
            // Check if email already exists for another user
            Long count = session.createQuery(
                "SELECT COUNT(u) FROM AppUser u WHERE u.email = :email AND u.id != :userId", Long.class)
                .setParameter("email", newEmail)
                .setParameter("userId", userId)
                .getSingleResult();
            
            if (count > 0) {
                LogManager.logSystemWarning("Email already in use: " + newEmail);
                return false;
            }
            
            transaction = session.beginTransaction();
            AppUser user = session.get(AppUser.class, userId);
            if (user != null) {
                user.setEmail(newEmail);
                session.merge(user);
                transaction.commit();
                return true;
            }
            return false;
        } catch (Exception e) {
            if (transaction != null) {
                try {
                    transaction.rollback();
                } catch (Exception rollbackEx) {
                    LogManager.logSystemError("Error during rollback", rollbackEx);
                }
            }
            LogManager.logSystemError("Error updating email: ", e);
            return false;
        } finally {
            if (session != null) {
                session.close();
            }
        }
    }
    
    // Get user by email
    public AppUser getUserByEmail(String email) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery(
                "FROM AppUser WHERE email = :email", AppUser.class)
                .setParameter("email", email)
                .uniqueResult();
        } catch (Exception e) {
            LogManager.logSystemError("Error finding user by email: ", e);
            return null;
        }
    }
    
    // Generate random password
    private String generateRandomPassword() {
        String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789!@#$%";
        StringBuilder password = new StringBuilder();
        for (int i = 0; i < 12; i++) {
            password.append(chars.charAt(SECURE_RANDOM.nextInt(chars.length())));
        }
        return password.toString();
    }

    private String generateRecoveryKey() {
        String chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
        StringBuilder key = new StringBuilder();
        for (int i = 0; i < 4; i++) {
            if (i > 0) {
                key.append('-');
            }
            for (int j = 0; j < 4; j++) {
                key.append(chars.charAt(SECURE_RANDOM.nextInt(chars.length())));
            }
        }
        return key.toString();
    }

    public String updatePasswordAndRotateRecoveryKey(Long userId, String newPassword) {
        Transaction transaction = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            transaction = session.beginTransaction();
            AppUser user = session.get(AppUser.class, userId);
            if (user == null) {
                return null;
            }

            String recoveryKey = generateRecoveryKey();
            user.setPasswordHash(hashPassword(newPassword));
            user.setRecoveryKeyHash(hashPassword(recoveryKey));
            session.merge(user);

            transaction.commit();
            return recoveryKey;
        } catch (Exception e) {
            if (transaction != null) {
                transaction.rollback();
            }
            LogManager.logSystemError("Error updating password and rotating recovery key: ", e);
            return null;
        }
    }
    
    // Reset password and send email
    public String resetPasswordAndSendEmail(String email) throws Exception {
        AppUser user = getUserByEmail(email);
        if (user == null) {
            throw new Exception("No account found with this email address. Please verify your email and try again.");
        }
        
        // Verify that the user has an email set and it matches
        if (user.getEmail() == null || user.getEmail().trim().isEmpty()) {
            throw new Exception("This account does not have an email address registered. Please contact an administrator.");
        }
        
        if (!user.getEmail().equalsIgnoreCase(email.trim())) {
            throw new Exception("The provided email does not match the email registered for this account.");
        }
        
        // Generate new password
        String newPassword = generateRandomPassword();
        
        // Update password in database
        boolean updated = updatePassword(user.getId(), newPassword);
        if (!updated) {
            throw new Exception("Failed to update password. Please try again or contact support.");
        }
        
        // Password updated successfully - return the new password
        // Note: Email sending has been removed. The caller should display the new password to the admin.
        return newPassword;
    }
}
