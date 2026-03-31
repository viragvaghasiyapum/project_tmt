package app.services;

import app.entities.AppUser;
import app.config.HibernateUtil;
import org.hibernate.Session;
import org.hibernate.Transaction;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import java.util.List;

public class UserService {

    protected EmailService createEmailService() {
        return new EmailService();
    }
    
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
            System.err.println("Error during authentication: " + e.getMessage());
            e.printStackTrace();
        }
        
        return null;
    }
    
    private boolean verifyPassword(String plainPassword, String hashedPassword) {
        return hashPassword(plainPassword).equals(hashedPassword);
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
                System.err.println("Username already exists: " + username);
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
            System.err.println("Error during registration: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }
    
    // Get user by ID
    public AppUser findById(Long id) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.get(AppUser.class, id);
        } catch (Exception e) {
            System.err.println("Error finding user: " + e.getMessage());
            e.printStackTrace();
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
            System.err.println("Error finding user by username: " + e.getMessage());
            e.printStackTrace();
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
            System.err.println("Error fetching users: " + e.getMessage());
            e.printStackTrace();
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
            System.err.println("Error updating user: " + e.getMessage());
            e.printStackTrace();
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
            System.err.println("Error deleting user: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    // Change password
    public boolean changePassword(AppUser user, String oldPassword, String newPassword) {
        if (!verifyPassword(oldPassword, user.getPasswordHash())) {
            System.err.println("Invalid old password");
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
                System.err.println("Username already exists: " + newUsername);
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
            System.err.println("Error updating username: " + e.getMessage());
            e.printStackTrace();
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
            System.err.println("Error updating password: " + e.getMessage());
            e.printStackTrace();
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
                System.err.println("Email already in use: " + newEmail);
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
                    System.err.println("Error during rollback: " + rollbackEx.getMessage());
                }
            }
            System.err.println("Error updating email: " + e.getMessage());
            e.printStackTrace();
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
            System.err.println("Error finding user by email: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }
    
    // Generate random password
    private String generateRandomPassword() {
        String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789!@#$%";
        StringBuilder password = new StringBuilder();
        java.util.Random random = new java.util.Random();
        for (int i = 0; i < 12; i++) {
            password.append(chars.charAt(random.nextInt(chars.length())));
        }
        return password.toString();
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
        
        // Send email with new password
        try {
            EmailService emailService = createEmailService();
            String subject = "Password Reset - Thesis Management Tool";
            String body = "Hello " + user.getUsername() + ",\n\n" +
                         "Your password has been reset successfully.\n\n" +
                         "Your new temporary password is: " + newPassword + "\n\n" +
                         "Please login and change your password immediately.\n\n" +
                         "Best regards,\n" +
                         "Thesis Management Tool";
            
            emailService.sendEmail(email, subject, body);
            return newPassword;
        } catch (Exception e) {
            throw new Exception("Failed to send reset email. Please check your email configuration: " + e.getMessage());
        }
    }
}
