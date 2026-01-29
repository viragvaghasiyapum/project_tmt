package app.services;

import app.config.HibernateUtil;
import org.hibernate.Session;
import org.hibernate.query.NativeQuery;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.List;

/**
 * Service for H2 Full-Text Search functionality
 * Provides fuzzy matching, relevance ranking, and stemming
 */
public class FullTextSearchService {
    
    private static boolean indexesInitialized = false;
    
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
                    
                    try {
                        executeUpdate(connection, "CALL FT_DROP_INDEX('PUBLIC', 'STUDENTS')");
                    } catch (Exception e) {
                        // Ignore - index may not exist yet
                    }
                    
                    // Create full-text index on THESIS table
                    executeUpdate(connection, 
                        "CALL FT_CREATE_INDEX('PUBLIC', 'THESIS', 'TITLE,EXAMINER,REVIEWER,COMMENT')");
                    
                    // Create full-text index on STUDENTS table
                    executeUpdate(connection, 
                        "CALL FT_CREATE_INDEX('PUBLIC', 'STUDENTS', 'NAME,SURNAME,STUDENT_ID,UNI_EMAIL')");
                    
                } catch (Exception e) {
                    System.err.println("Error initializing full-text indexes: " + e.getMessage());
                    e.printStackTrace();
                }
            });
            
            // COMMIT the transaction to persist triggers
            session.getTransaction().commit();
            
        } catch (Exception e) {
            System.err.println("Failed to initialize full-text search: " + e.getMessage());
            e.printStackTrace();
        }
        
        // CRITICAL: Open NEW session and force reindex in separate transaction
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            session.beginTransaction();
            
            session.doWork(connection -> {
                try {
                    executeUpdate(connection, "CALL FT_REINDEX()");
                } catch (Exception e) {
                    System.err.println("Error reindexing: " + e.getMessage());
                    e.printStackTrace();
                }
            });
            
            session.getTransaction().commit();
            indexesInitialized = true;
            
        } catch (Exception e) {
            System.err.println("Failed to reindex full-text search: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    /**
     * Search theses using H2 full-text search
     * Provides fuzzy matching, stemming, and relevance ranking
     * 
     * @param keyword Search keyword (minimum 3 characters)
     * @return List of thesis IDs matching the search, ordered by relevance
     */
    /**
     * Search theses using H2 Full-Text Search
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
            
            // Search THESIS table using H2 Full-Text
            // Note: When using DISTINCT with ORDER BY, the ordered column must be in SELECT
            String ftQuery = """
                SELECT KEYS[1] as THESIS_ID
                FROM FT_SEARCH_DATA(?, 0, 0)
                WHERE SCHEMA='PUBLIC' AND \"TABLE\"='THESIS'
                ORDER BY SCORE DESC
            """;
            
            NativeQuery<Long> query = session.createNativeQuery(ftQuery, Long.class);
            query.setParameter(1, searchPattern);
            
            List<Long> results = query.getResultList();
            
            // If no results with prefix match, try LIKE fallback for partial match
            if (results.isEmpty()) {
                String likeQuery = """
                    SELECT t.id FROM THESIS t
                    WHERE LOWER(t.title) LIKE LOWER(?) 
                       OR LOWER(t.examiner) LIKE LOWER(?)
                       OR LOWER(t.reviewer) LIKE LOWER(?)
                       OR LOWER(t.comment) LIKE LOWER(?)
                """;
                String likePattern = "%" + trimmedKeyword + "%";
                NativeQuery<Long> likeQueryObj = session.createNativeQuery(likeQuery, Long.class);
                likeQueryObj.setParameter(1, likePattern);
                likeQueryObj.setParameter(2, likePattern);
                likeQueryObj.setParameter(3, likePattern);
                likeQueryObj.setParameter(4, likePattern);
                results = likeQueryObj.getResultList();
            }
            
            return results;
            
        } catch (Exception e) {
            return List.of();
        }
    }
    
    /**
     * Search students using H2 Full-Text Search
     * Supports partial matching with wildcards
     * 
     * @param keyword Search keyword (minimum 3 characters)
     * @return List of student IDs matching the search
     */
    public static List<Long> searchStudentIds(String keyword) {
        if (keyword == null || keyword.trim().length() < 3) {
            return List.of();
        }
        
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            // H2 full-text search only supports suffix wildcards (keyword*)
            // To match partial words, we'll use LIKE fallback if exact match fails
            String trimmedKeyword = keyword.trim();
            String searchPattern = trimmedKeyword + "*";
            
            // Search STUDENTS table using H2 Full-Text
            // Note: When using DISTINCT with ORDER BY, the ordered column must be in SELECT
            String ftQuery = """
                SELECT KEYS[1] as STUDENT_ID
                FROM FT_SEARCH_DATA(?, 0, 0)
                WHERE SCHEMA='PUBLIC' AND \"TABLE\"='STUDENTS'
                ORDER BY SCORE DESC
            """;
            
            NativeQuery<Long> query = session.createNativeQuery(ftQuery, Long.class);
            query.setParameter(1, searchPattern);
            
            List<Long> results = query.getResultList();
            
            // If no results with prefix match, try LIKE fallback for partial match
            if (results.isEmpty()) {
                String likeQuery = """
                    SELECT s.id FROM STUDENTS s
                    WHERE LOWER(s.name) LIKE LOWER(?) 
                       OR LOWER(s.surname) LIKE LOWER(?)
                       OR LOWER(s.student_id) LIKE LOWER(?)
                       OR LOWER(s.uni_email) LIKE LOWER(?)
                """;
                String likePattern = "%" + trimmedKeyword + "%";
                NativeQuery<Long> likeQueryObj = session.createNativeQuery(likeQuery, Long.class);
                likeQueryObj.setParameter(1, likePattern);
                likeQueryObj.setParameter(2, likePattern);
                likeQueryObj.setParameter(3, likePattern);
                likeQueryObj.setParameter(4, likePattern);
                results = likeQueryObj.getResultList();
            }
            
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
                    System.err.println("Error rebuilding indexes: " + e.getMessage());
                }
            });
            
            session.getTransaction().commit();
            
        } catch (Exception e) {
            System.err.println("Failed to rebuild indexes: " + e.getMessage());
        }
    }
    
    /**
     * Get search statistics and index info (for debugging)
     */
    public static void printIndexStats() {
        System.out.println("Search indexes initialized: " + indexesInitialized);
    }
    
    private static void executeUpdate(Connection conn, String sql) throws Exception {
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.execute();
        }
    }
}


