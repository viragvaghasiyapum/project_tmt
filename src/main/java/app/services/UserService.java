package app.services;

import app.entities.User;
import app.config.HibernateUtil;
import org.hibernate.Session;
import org.hibernate.Transaction;
import org.hibernate.query.Query;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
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
    public User authenticate(String username, String password) {
        // Database disabled - using in-memory authentication
        System.out.println("🔐 Authentication attempt for: " + username);
        
        // Default admin user for testing
        if ("admin".equals(username) && "admin".equals(password)) {
            User admin = new User("admin", hashPassword("admin"), "admin@tmt.com", "Administrator");
            admin.setRole("ADMIN");
            admin.setLastLogin(LocalDateTime.now());
            System.out.println("✅ Authentication successful (in-memory admin)");
            return admin;
        }
        
        // Test user
        if ("user".equals(username) && "user".equals(password)) {
            User user = new User("user", hashPassword("user"), "user@tmt.com", "Regular User");
            user.setRole("USER");
            user.setLastLogin(LocalDateTime.now());
            System.out.println("✅ Authentication successful (in-memory user)");
            return user;
        }
        
        System.out.println("❌ Authentication failed - Invalid credentials");
        return null;
        
        /*
        // Database authentication code (uncomment when DB is enabled)
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            String hql = "FROM User WHERE username = :username AND isActive = true";
            Query<User> query = session.createQuery(hql, User.class);
            query.setParameter("username", username);
            
            User user = query.uniqueResult();
            
            if (user != null && verifyPassword(password, user.getPassword())) {
                // Update last login
                Transaction transaction = session.beginTransaction();
                user.setLastLogin(LocalDateTime.now());
                session.update(user);
                transaction.commit();
                
                return user;
            }
        } catch (Exception e) {
            System.err.println("Error during authentication: " + e.getMessage());
        }
        return null;
        */
    }
    
    private boolean verifyPassword(String plainPassword, String hashedPassword) {
        return hashPassword(plainPassword).equals(hashedPassword);
    }
    
    // Register new user
    public boolean register(String username, String password, String email, String fullName) {
        // Database disabled - registration simulated
        System.out.println("📝 User registration simulated: " + username);
        return true;
        
        /*
        // Database registration code (uncomment when DB is enabled)
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            // Check if username already exists
            String checkHql = "SELECT COUNT(*) FROM User WHERE username = :username";
            Query<Long> checkQuery = session.createQuery(checkHql, Long.class);
            checkQuery.setParameter("username", username);
            
            if (checkQuery.uniqueResult() > 0) {
                System.err.println("Username already exists: " + username);
                return false;
            }
            
            // Create new user
            Transaction transaction = session.beginTransaction();
            User newUser = new User(username, hashPassword(password), email, fullName);
            session.save(newUser);
            transaction.commit();
            
            return true;
        } catch (Exception e) {
            System.err.println("Error during registration: " + e.getMessage());
            return false;
        }
        */
    }
    
    // Get all users (admin function)
    public List<User> getAllUsers() {
        // Database disabled - using empty list
        System.out.println("👥 Get all users simulated");
        return List.of();
        
        /*
        // Database code (uncomment when DB is enabled)
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Query<User> query = session.createQuery("FROM User", User.class);
            return query.getResultList();
        } catch (Exception e) {
            System.err.println("Error fetching users: " + e.getMessage());
            return List.of();
        }
        */
    }
    
    // Update user
    public boolean updateUser(User user) {
        System.out.println("✏️ Update user simulated: " + user.getUsername());
        return true;
        
        /*
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Transaction transaction = session.beginTransaction();
            session.update(user);
            transaction.commit();
            return true;
        } catch (Exception e) {
            System.err.println("Error updating user: " + e.getMessage());
            return false;
        }
        */
    }
    
    // Change password
    public boolean changePassword(String username, String oldPassword, String newPassword) {
        User user = authenticate(username, oldPassword);
        if (user != null) {
            user.setPassword(hashPassword(newPassword));
            return updateUser(user);
        }
        return false;
    }
}
