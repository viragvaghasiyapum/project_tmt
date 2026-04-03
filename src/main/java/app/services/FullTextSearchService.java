package app.services;

import app.config.HibernateUtil;
import app.config.LogManager;
import org.hibernate.Session;
import org.hibernate.query.NativeQuery;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.util.List;

/**
 * Service for H2 Full-Text Search functionality
 * Provides fuzzy matching, relevance ranking, and stemming
 */
public class FullTextSearchService {
    
    /**
     * Initialize H2 full-text search indexes
     * Call this once during application startup
     */
    public static void initializeFullTextIndexes() {
        // Don't use static flag - always check and recreate if needed
        // H2 embedded database may be fresh on each run
        
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            session.beginTransaction();
            
            // Get JDBC connection
            session.doWork(connection -> {
                try {
                    // Initialize full-text search (creates FT schema)
                    executeUpdate(connection, "CREATE ALIAS IF NOT EXISTS FT_INIT FOR \"org.h2.fulltext.FullText.init\"");
                    executeUpdate(connection, "CALL FT_INIT()");
                    
                    // Drop existing indexes if they exist (this also clears old data)
                    try {
                        executeUpdate(connection, "CALL FT_DROP_INDEX('PUBLIC', 'THESIS')");
                    } catch (Exception e) {
                        // Ignore - index may not exist yet
                    }
                    
                    // Create full-text index on THESIS table (now includes all student fields)
                    executeUpdate(connection, 
                        "CALL FT_CREATE_INDEX('PUBLIC', 'THESIS', 'TITLE,EXAMINER,REVIEWER,COMMENT,NAME,SURNAME,STUDENT_ID,UNI_EMAIL,PRIVATE_EMAIL')");
                    
                } catch (Exception e) {
                    LogManager.logSystemError("Error initializing full-text indexes: ", e);
                }
            });
            
            // COMMIT the transaction to persist triggers
            session.getTransaction().commit();
            
        } catch (Exception e) {
            LogManager.logSystemError("Failed to initialize full-text search: ", e);
        }
        
        // CRITICAL: Open NEW session and force reindex in separate transaction
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            session.beginTransaction();
            
            session.doWork(connection -> {
                try {
                    executeUpdate(connection, "CALL FT_REINDEX()");
                } catch (Exception e) {
                    LogManager.logSystemError("Error reindexing: ", e);
                }
            });
            
            session.getTransaction().commit();
            
        } catch (Exception e) {
            LogManager.logSystemError("Failed to reindex full-text search: ", e);
        }
    }
    
    /**
     * Search theses using H2 Full-Text Search (now includes student fields)
     * Supports partial matching with wildcards
     * 
     * @param keyword Search keyword (minimum 3 characters)
     * @return List of thesis IDs matching the search
     */
    public static List<Long> searchThesisIds(String keyword) {
        if (keyword == null || keyword.trim().length() < 3) {
            return List.of();
        }
        
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            // H2 full-text search only supports suffix wildcards (keyword*)
            // To match partial words, we'll use LIKE fallback if exact match fails
            String trimmedKeyword = keyword.trim();
            String searchPattern = trimmedKeyword + "*";
            
            // Search THESIS table using H2 Full-Text (now includes student fields)
            String ftQuery = """
                SELECT KEYS[1] as THESIS_ID
                FROM FT_SEARCH_DATA(?, 0, 0)
                WHERE SCHEMA='PUBLIC' AND \"TABLE\"='THESIS'
                ORDER BY SCORE DESC
            """;
            
            NativeQuery<Long> query = session.createNativeQuery(ftQuery, Long.class);
            query.setParameter(1, searchPattern);
            
            List<Long> results = query.getResultList();
            
            // No LIKE fallback - full-text search only for scalability
            // If FT returns empty, return empty (no full table scan)
            return results;
            
        } catch (Exception e) {
            return List.of();
        }
    }
    
    /**
     * Rebuild full-text indexes
     * Call this after bulk data imports or schema changes
     */
    public static void rebuildIndexes() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            session.beginTransaction();
            
            session.doWork(connection -> {
                try {
                    // Reindex all tables
                    executeUpdate(connection, "CALL FT_REINDEX()");
                } catch (Exception e) {
                    LogManager.logSystemError("Error rebuilding indexes: ", e);
                }
            });
            
            session.getTransaction().commit();
            
        } catch (Exception e) {
            LogManager.logSystemError("Failed to rebuild indexes: ", e);
        }
    }
    
    private static void executeUpdate(Connection conn, String sql) throws Exception {
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.execute();
        }
    }
}


