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
}
