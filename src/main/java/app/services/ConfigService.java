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
    
    // Cache for application settings (general, backup, email categories)
    private static final Map<String, String> settingsCache = new HashMap<>();
    private static boolean settingsCacheInitialized = false;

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
            
            // Invalidate settings cache if it's a settings config
            if (config.getCategory().equals("general") || 
                config.getCategory().equals("backup") || 
                config.getCategory().equals("email")) {
                String cacheKey = config.getCategory() + ":" + config.getKey();
                settingsCache.put(cacheKey, config.getValue());
            }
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
            
            // Remove from settings cache if it's a settings config
            if (config.getCategory().equals("general") || 
                config.getCategory().equals("backup") || 
                config.getCategory().equals("email")) {
                String cacheKey = config.getCategory() + ":" + config.getKey();
                settingsCache.remove(cacheKey);
            }
        } catch (Exception e) {
            if (transaction != null) {
                transaction.rollback();
            }
            System.err.println("Error deleting config: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public String getValue(String category, String key, String defaultValue) {
        // Check cache first for settings categories
        if (category.equals("general") || category.equals("backup") || category.equals("email")) {
            if (!settingsCacheInitialized) {
                loadSettingsCache();
            }
            String cacheKey = category + ":" + key;
            if (settingsCache.containsKey(cacheKey)) {
                return settingsCache.get(cacheKey);
            }
            return defaultValue;
        }
        
        // For other categories, query database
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
     * @param dropdownType - examiner, reviewer, language, degree, field_of_study
     */
    public List<String> getDropdownValues(String dropdownType) {
        // Return cached values if available
        if (dropdownCache.containsKey(dropdownType)) {
            return new ArrayList<>(dropdownCache.get(dropdownType));
        }
        
        // Load from database - query where category = 'form_dropdowns' and key LIKE 'dropdownType_%'
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Query<Config> query = session.createQuery(
                "FROM Config WHERE category = 'form_dropdowns' AND key LIKE :pattern", Config.class);
            query.setParameter("pattern", dropdownType + "_%");
            List<String> values = query.getResultList().stream()
                .map(Config::getValue)
                .sorted()
                .toList();
            
            dropdownCache.put(dropdownType, new ArrayList<>(values));
            return new ArrayList<>(values);
        } catch (Exception e) {
            System.err.println("Error fetching dropdown values: " + e.getMessage());
            return new ArrayList<>();
        }
    }
    
    /**
     * Add a new dropdown value (invalidates cache)
     * @param dropdownType - examiner, reviewer, language, degree, field_of_study
     */
    public void addDropdownValue(String dropdownType, String value) {
        if (value == null || value.trim().isEmpty()) {
            return;
        }
        
        String normalizedValue = value.trim();
        List<String> existing = getDropdownValues(dropdownType);
        
        // Check if value already exists
        if (existing.stream().anyMatch(v -> v.equalsIgnoreCase(normalizedValue))) {
            return;
        }
        
        // Find next available number for this dropdown type
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Query<String> query = session.createQuery(
                "SELECT c.key FROM Config c WHERE c.category = 'form_dropdowns' AND c.key LIKE :pattern", String.class);
            query.setParameter("pattern", dropdownType + "_%");
            List<String> keys = query.getResultList();
            
            int nextNum = 1;
            if (!keys.isEmpty()) {
                nextNum = keys.stream()
                    .map(k -> k.substring(dropdownType.length() + 1))
                    .mapToInt(Integer::parseInt)
                    .max()
                    .orElse(0) + 1;
            }
            
            String newKey = dropdownType + "_" + nextNum;
            Config config = new Config("form_dropdowns", newKey, normalizedValue, "dropdown_value");
            save(config);
            
            // Invalidate cache
            dropdownCache.remove(dropdownType);
        } catch (Exception e) {
            System.err.println("Error adding dropdown value: " + e.getMessage());
        }
    }
    
    /**
     * Delete a dropdown value (invalidates cache)
     */
    public void deleteDropdownValue(String dropdownType, String value) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Query<Config> query = session.createQuery(
                "FROM Config WHERE category = 'form_dropdowns' AND key LIKE :pattern AND value = :value", Config.class);
            query.setParameter("pattern", dropdownType + "_%");
            query.setParameter("value", value);
            query.uniqueResultOptional().ifPresent(this::delete);
            
            // Invalidate cache
            dropdownCache.remove(dropdownType);
        } catch (Exception e) {
            System.err.println("Error deleting dropdown value: " + e.getMessage());
        }
    }
    
    /**
     * Update a dropdown value (invalidates cache)
     */
    public void updateDropdownValue(String dropdownType, String oldValue, String newValue) {
        if (newValue == null || newValue.trim().isEmpty()) {
            return;
        }
        
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Query<Config> query = session.createQuery(
                "FROM Config WHERE category = 'form_dropdowns' AND key LIKE :pattern AND value = :value", Config.class);
            query.setParameter("pattern", dropdownType + "_%");
            query.setParameter("value", oldValue);
            query.uniqueResultOptional().ifPresent(config -> {
                config.setValue(newValue.trim());
                save(config);
            });
            
            // Invalidate cache
            dropdownCache.remove(dropdownType);
        } catch (Exception e) {
            System.err.println("Error updating dropdown value: " + e.getMessage());
        }
    }
    
    /**
     * Clear the entire dropdown cache (useful after bulk updates)
     */
    public static void clearDropdownCache() {
        dropdownCache.clear();
        cacheInitialized = false;
    }
    
    /**
     * Pre-load all dropdown categories and settings into cache (optional optimization)
     */
    public void warmupCache() {
        if (!cacheInitialized) {
            // Preload all dropdown types from form_dropdowns
            String[] types = {"examiner", "reviewer", "language", "degree", "field_of_study"};
            for (String type : types) {
                getDropdownValues(type);
            }
            cacheInitialized = true;
        }
        
        // Load settings cache
        if (!settingsCacheInitialized) {
            loadSettingsCache();
        }
    }
    
    /**
     * Get application setting value (backward compatibility - uses multiple categories)
     */
    public String getSetting(String key, String defaultValue) {
        // Initialize cache if not done yet
        if (!settingsCacheInitialized) {
            loadSettingsCache();
        }
        
        // Try to find in cache for each category
        String[] categories = {"general", "backup", "email"};
        for (String category : categories) {
            String cacheKey = category + ":" + key;
            if (settingsCache.containsKey(cacheKey)) {
                return settingsCache.get(cacheKey);
            }
        }
        return defaultValue;
    }
    
    /**
     * Save application setting (backward compatibility - tries to update existing or save to general)
     */
    public void saveSetting(String key, String value) {
        // Try to find in any category
        String[] categories = {"general", "backup", "email"};
        Config existing = null;
        for (String category : categories) {
            existing = findByKey(category, key);
            if (existing != null) {
                existing.setValue(value);
                save(existing);
                return;
            }
        }
        // If not found, save to general category
        setValue("general", key, value, "string");
    }
    
    /**
     * Save setting with specific category and type
     */
    public void saveSettingWithType(String category, String key, String value, String type) {
        setValue(category, key, value, type);
    }
    
    /**
     * Clear all application settings (not dropdown values)
     */
    public void clearApplicationSettings() {
        Transaction transaction = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            transaction = session.beginTransaction();
            session.createMutationQuery(
                "DELETE FROM Config WHERE category IN ('general', 'backup', 'email')")
                .executeUpdate();
            transaction.commit();
            
            // Clear settings cache
            clearSettingsCache();
        } catch (Exception e) {
            if (transaction != null) {
                transaction.rollback();
            }
            System.err.println("Error clearing application settings: " + e.getMessage());
            e.printStackTrace();
        }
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
    
    /**
     * Load all application settings into cache
     */
    private void loadSettingsCache() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Query<Config> query = session.createQuery(
                "FROM Config WHERE category IN ('general', 'backup', 'email')", Config.class);
            List<Config> configs = query.getResultList();
            
            settingsCache.clear();
            for (Config config : configs) {
                String cacheKey = config.getCategory() + ":" + config.getKey();
                settingsCache.put(cacheKey, config.getValue());
            }
            settingsCacheInitialized = true;
        } catch (Exception e) {
            System.err.println("Error loading settings cache: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    /**
     * Clear the settings cache
     */
    public static void clearSettingsCache() {
        settingsCache.clear();
        settingsCacheInitialized = false;
    }
    
    /**
     * Reload settings cache from database
     */
    public void reloadSettingsCache() {
        loadSettingsCache();
    }
}
