package app.services;

import app.entities.Config;
import app.config.HibernateUtil;
import org.hibernate.Session;
import org.hibernate.Transaction;
import org.hibernate.query.Query;

import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.ArrayList;

public class ConfigService {
    
    // Cache for dropdown values to avoid repeated DB queries
    private static final Map<String, List<String>> dropdownCache = new HashMap<>();
    private static boolean cacheInitialized = false;

    public List<Config> getAll() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Query<Config> query = session.createQuery("FROM Config", Config.class);
            return query.getResultList();
        } catch (Exception e) {
            System.err.println("Error fetching config: " + e.getMessage());
            e.printStackTrace();
            return List.of();
        }
    }

    public Config findById(Long id) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.get(Config.class, id);
        } catch (Exception e) {
            System.err.println("Error finding config: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }

    public Config findByKey(String category, String key) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Query<Config> query = session.createQuery(
                "FROM Config WHERE category = :category AND key = :key", Config.class);
            query.setParameter("category", category);
            query.setParameter("key", key);
            return query.uniqueResult();
        } catch (Exception e) {
            System.err.println("Error finding config by key: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }

    public List<Config> findByCategory(String category) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Query<Config> query = session.createQuery(
                "FROM Config WHERE category = :category", Config.class);
            query.setParameter("category", category);
            return query.getResultList();
        } catch (Exception e) {
            System.err.println("Error finding configs by category: " + e.getMessage());
            e.printStackTrace();
            return List.of();
        }
    }

    public void save(Config config) {
        Transaction transaction = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            transaction = session.beginTransaction();
            session.merge(config);
            transaction.commit();
        } catch (Exception e) {
            if (transaction != null) {
                transaction.rollback();
            }
            System.err.println("Error saving config: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public void delete(Config config) {
        Transaction transaction = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            transaction = session.beginTransaction();
            session.remove(session.contains(config) ? config : session.merge(config));
            transaction.commit();
        } catch (Exception e) {
            if (transaction != null) {
                transaction.rollback();
            }
            System.err.println("Error deleting config: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public String getValue(String category, String key, String defaultValue) {
        Config config = findByKey(category, key);
        return config != null ? config.getValue() : defaultValue;
    }

    public void setValue(String category, String key, String value, String type) {
        Config config = findByKey(category, key);
        if (config == null) {
            config = new Config(category, key, value, type);
        } else {
            config.setValue(value);
        }
        save(config);
    }
    
    /**
     * Get dropdown values as a list (with caching)
     */
    public List<String> getDropdownValues(String category) {
        // Return cached values if available
        if (dropdownCache.containsKey(category)) {
            return new ArrayList<>(dropdownCache.get(category));
        }
        
        // Load from database and cache
        List<Config> configs = findByCategory(category);
        List<String> values = configs.stream()
            .map(Config::getValue)
            .sorted()
            .toList();
        
        dropdownCache.put(category, new ArrayList<>(values));
        return new ArrayList<>(values);
    }
    
    /**
     * Add a new dropdown value (invalidates cache)
     */
    public void addDropdownValue(String category, String value) {
        if (value == null || value.trim().isEmpty()) {
            return;
        }
        
        // Check if value already exists
        String normalizedValue = value.trim();
        List<Config> existing = findByCategory(category);
        boolean exists = existing.stream()
            .anyMatch(c -> c.getValue().equalsIgnoreCase(normalizedValue));
        
        if (!exists) {
            Config config = new Config(category, normalizedValue, normalizedValue, "dropdown");
            save(config);
            // Invalidate cache for this category
            dropdownCache.remove(category);
        }
    }
    
    /**
     * Delete a dropdown value (invalidates cache)
     */
    public void deleteDropdownValue(String category, String value) {
        List<Config> configs = findByCategory(category);
        configs.stream()
            .filter(c -> c.getValue().equals(value))
            .findFirst()
            .ifPresent(this::delete);
        // Invalidate cache for this category
        dropdownCache.remove(category);
    }
    
    /**
     * Update a dropdown value (invalidates cache)
     */
    public void updateDropdownValue(String category, String oldValue, String newValue) {
        if (newValue == null || newValue.trim().isEmpty()) {
            return;
        }
        
        List<Config> configs = findByCategory(category);
        configs.stream()
            .filter(c -> c.getValue().equals(oldValue))
            .findFirst()
            .ifPresent(config -> {
                config.setValue(newValue.trim());
                save(config);
            });
        // Invalidate cache for this category
        dropdownCache.remove(category);
    }
    
    /**
     * Clear the entire dropdown cache (useful after bulk updates)
     */
    public static void clearDropdownCache() {
        dropdownCache.clear();
        cacheInitialized = false;
    }
    
    /**
     * Pre-load all dropdown categories into cache (optional optimization)
     */
    public void warmupCache() {
        if (!cacheInitialized) {
            getDropdownValues("examiner");
            getDropdownValues("reviewer");
            getDropdownValues("language");
            getDropdownValues("degree");
            getDropdownValues("field_of_study");
            cacheInitialized = true;
        }
    }
    
    /**
     * Get application setting value
     */
    public String getSetting(String key, String defaultValue) {
        return getValue("app_settings", key, defaultValue);
    }
    
    /**
     * Save application setting
     */
    public void saveSetting(String key, String value) {
        setValue("app_settings", key, value, "setting");
    }
    
    /**
     * Get boolean setting
     */
    public boolean getBooleanSetting(String key, boolean defaultValue) {
        String value = getSetting(key, String.valueOf(defaultValue));
        return Boolean.parseBoolean(value);
    }
    
    /**
     * Get integer setting
     */
    public int getIntSetting(String key, int defaultValue) {
        String value = getSetting(key, String.valueOf(defaultValue));
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }
}
