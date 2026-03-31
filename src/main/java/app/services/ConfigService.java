package app.services;

import app.entities.Config;
import app.config.HibernateUtil;
import org.hibernate.Session;
import org.hibernate.Transaction;
import org.hibernate.query.Query;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.ArrayList;

public class ConfigService {
    
    private static final Gson gson = new Gson();
    private static final Type LIST_TYPE = new TypeToken<List<String>>(){}.getType();
    
    // Cache for dropdown values to avoid repeated DB queries
    private static final Map<String, List<String>> dropdownCache = new HashMap<>();
    private static boolean cacheInitialized = false;
    
    // Cache for application settings (general, backup, email categories)
    private static final Map<String, String> settingsCache = new HashMap<>();
    private static boolean settingsCacheInitialized = false;

    public List<Config> getAll() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Query<Config> query = session.createQuery("FROM Config", Config.class);
            query.setReadOnly(true);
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
        // Check cache first for settings categories
        if (isSettingsCategory(category)) {
            if (!settingsCacheInitialized) {
                loadSettingsCache();
            }
            String cacheKey = category + ":" + key;
            if (settingsCache.containsKey(cacheKey)) {
                // Return Config object from cached value
                Config config = new Config();
                config.setCategory(category);
                config.setKey(key);
                config.setValue(settingsCache.get(cacheKey));
                return config;
            }
        }
        
        // Query database for non-cached categories or cache miss
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Query<Config> query = session.createQuery(
                "FROM Config WHERE category = :category AND key = :key", Config.class);
            query.setParameter("category", category);
            query.setParameter("key", key);
            query.setReadOnly(true);
            Config result = query.uniqueResult();
            
            // Cache the result if it's a settings category
            if (result != null && isSettingsCategory(category)) {
                String cacheKey = category + ":" + key;
                settingsCache.put(cacheKey, result.getValue());
            }
            
            return result;
        } catch (Exception e) {
            System.err.println("Error finding config by key: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }

    public List<Config> findByCategory(String category) {
        // Check cache first for settings categories
        if (isSettingsCategory(category)) {
            if (!settingsCacheInitialized) {
                loadSettingsCache();
            }
            
            // Build list from cache
            List<Config> configs = new ArrayList<>();
            String prefix = category + ":";
            for (Map.Entry<String, String> entry : settingsCache.entrySet()) {
                if (entry.getKey().startsWith(prefix)) {
                    String key = entry.getKey().substring(prefix.length());
                    Config config = new Config();
                    config.setCategory(category);
                    config.setKey(key);
                    config.setValue(entry.getValue());
                    configs.add(config);
                }
            }
            if (!configs.isEmpty()) {
                return configs;
            }
        }
        
        // Query database for non-cached categories or cache miss
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Query<Config> query = session.createQuery(
                "FROM Config WHERE category = :category", Config.class);
            query.setParameter("category", category);
            query.setReadOnly(true);
            List<Config> results = query.getResultList();
            
            // Cache the results if it's a settings category
            if (isSettingsCategory(category)) {
                for (Config config : results) {
                    String cacheKey = category + ":" + config.getKey();
                    settingsCache.put(cacheKey, config.getValue());
                }
            }
            
            return results;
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
            
            // Update settings cache if it's a settings config
            if (isSettingsCategory(config.getCategory())) {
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
            if (isSettingsCategory(config.getCategory())) {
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
        if (isSettingsCategory(category)) {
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

    public void setValue(String category, String key, String value) {
        Transaction transaction = null;
        Session session = null;
        try {
            session = HibernateUtil.getSessionFactory().openSession();
            transaction = session.beginTransaction();
            
            // Query for existing config within the same transaction
            Query<Config> query = session.createQuery(
                "FROM Config WHERE category = :category AND key = :key", Config.class);
            query.setParameter("category", category);
            query.setParameter("key", key);
            Config config = query.uniqueResult();
            
            if (config == null) {
                // Create new config - INSERT
                config = new Config(category, key, value);
                session.persist(config);
            } else {
                // Update existing config - UPDATE
                config.setValue(value);
                session.merge(config);
            }
            
            // COMMIT TO DATABASE FIRST
            session.flush(); // Force write to database
            transaction.commit();
            
            // ONLY AFTER successful database commit, update cache
            if (isSettingsCategory(category)) {
                String cacheKey = category + ":" + key;
                settingsCache.put(cacheKey, value);
            }
        } catch (Exception e) {
            if (transaction != null && transaction.getStatus().canRollback()) {
                transaction.rollback();
            }
            System.err.println("ERROR setting config value for " + category + ":" + key + " - " + e.getMessage());
            e.printStackTrace();
            throw new RuntimeException("Failed to save setting: " + category + ":" + key, e);
        } finally {
            if (session != null && session.isOpen()) {
                session.close();
            }
        }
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
        
        // Load from database - single config entry with JSON serialized list
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Query<Config> query = session.createQuery(
                "FROM Config WHERE category = 'form_dropdown_values' AND key = :key", Config.class);
            query.setParameter("key", dropdownType);
            query.setReadOnly(true);
            
            List<String> values = query.uniqueResultOptional()
                .map(config -> {
                    try {
                        return gson.<List<String>>fromJson(config.getValue(), LIST_TYPE);
                    } catch (Exception e) {
                        System.err.println("Error deserializing dropdown JSON: " + e.getMessage());
                        return new ArrayList<String>();
                    }
                })
                .orElse(new ArrayList<>());
            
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
        
        // Add to list and serialize as JSON
        existing.add(normalizedValue);
        String jsonValue = gson.toJson(existing);
        saveSettingWithCategory("form_dropdown_values", dropdownType, jsonValue);
        
        // Invalidate cache
        dropdownCache.remove(dropdownType);
    }
    
    /**
     * Delete a dropdown value (invalidates cache)
     */
    public void deleteDropdownValue(String dropdownType, String value) {
        List<String> existing = getDropdownValues(dropdownType);
        existing.remove(value);
        
        String jsonValue = gson.toJson(existing);
        saveSettingWithCategory("form_dropdown_values", dropdownType, jsonValue);
        
        // Invalidate cache
        dropdownCache.remove(dropdownType);
    }
    
    /**
     * Update a dropdown value (invalidates cache)
     */
    public void updateDropdownValue(String dropdownType, String oldValue, String newValue) {
        if (newValue == null || newValue.trim().isEmpty()) {
            return;
        }
        
        List<String> existing = getDropdownValues(dropdownType);
        int index = existing.indexOf(oldValue);
        if (index != -1) {
            existing.set(index, newValue.trim());
            String jsonValue = gson.toJson(existing);
            saveSettingWithCategory("form_dropdown_values", dropdownType, jsonValue);
            
            // Invalidate cache
            dropdownCache.remove(dropdownType);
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
            // Preload all dropdown types from form_dropdown_values (stored as JSON)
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
        String[] categories = {"general", "backup", "email", "email_and_templates", "scheduler"};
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
        String[] categories = {"general", "backup", "email", "email_and_templates", "scheduler"};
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
        setValue("general", key, value);
    }
    
    /**
     * Save setting with specific category
     */
    public void saveSettingWithCategory(String category, String key, String value) {
        setValue(category, key, value);
    }
    
    /**
     * Clear all application settings (not dropdown values)
     */
    public void clearApplicationSettings() {
        Transaction transaction = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            transaction = session.beginTransaction();
            session.createMutationQuery(
                "DELETE FROM Config WHERE category IN ('general', 'backup', 'email', 'email_and_templates', 'scheduler')")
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
     * Check if category is a settings category (should be cached)
     */
    private boolean isSettingsCategory(String category) {
        return category != null && (
            category.equals("general") ||
            category.equals("backup") ||
            category.equals("email") ||
            category.equals("email_and_templates") ||
            category.equals("scheduler")
        );
    }
    
    /**
     * Load all application settings into cache
     */
    private void loadSettingsCache() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Query<Config> query = session.createQuery(
                "FROM Config WHERE category IN ('general', 'backup', 'email', 'email_and_templates', 'scheduler')", Config.class);
            query.setReadOnly(true);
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
