package app.config;

import org.hibernate.Session;
import org.hibernate.Transaction;

/**
 * Database index manager - creates optimized indexes for search performance
 * Run this once on application startup or during deployment
 */
public class DatabaseIndexManager {
    
    /**
     * Create all performance indexes
     * Safe to run multiple times (uses IF NOT EXISTS)
     */
    public static void createSearchIndexes() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Transaction tx = session.beginTransaction();
            
            try {
                // Thesis table indexes (H2-compatible - no function-based indexes)
                // Note: H2 doesn't support LOWER() in indexes, so we index the column directly
                // The LOWER() in queries will still work but won't use index optimally
                
                executeIndex(session, "idx_thesis_title", 
                    "CREATE INDEX IF NOT EXISTS idx_thesis_title ON thesis(title)");
                
                executeIndex(session, "idx_thesis_examiner", 
                    "CREATE INDEX IF NOT EXISTS idx_thesis_examiner ON thesis(examiner)");
                
                executeIndex(session, "idx_thesis_reviewer", 
                    "CREATE INDEX IF NOT EXISTS idx_thesis_reviewer ON thesis(reviewer)");
                
                executeIndex(session, "idx_thesis_comment", 
                    "CREATE INDEX IF NOT EXISTS idx_thesis_comment ON thesis(comment)");
                
                executeIndex(session, "idx_thesis_start_date", 
                    "CREATE INDEX IF NOT EXISTS idx_thesis_start_date ON thesis(start_date)");
                
                executeIndex(session, "idx_thesis_end_date", 
                    "CREATE INDEX IF NOT EXISTS idx_thesis_end_date ON thesis(end_date)");
                
                executeIndex(session, "idx_thesis_submitted_date", 
                    "CREATE INDEX IF NOT EXISTS idx_thesis_submitted_date ON thesis(submitted_date)");

                executeIndex(session, "idx_thesis_deadline_pending",
                    "CREATE INDEX IF NOT EXISTS idx_thesis_deadline_pending ON thesis(submitted_date, end_date, deadline_email_sent)");

                executeIndex(session, "idx_thesis_registration_pending",
                    "CREATE INDEX IF NOT EXISTS idx_thesis_registration_pending ON thesis(registration_email_sent)");

                executeIndex(session, "idx_thesis_submission_pending",
                    "CREATE INDEX IF NOT EXISTS idx_thesis_submission_pending ON thesis(submission_email_sent)");
                
                executeIndex(session, "idx_thesis_requirement_met", 
                    "CREATE INDEX IF NOT EXISTS idx_thesis_requirement_met ON thesis(requirement_met)");
                
                executeIndex(session, "idx_thesis_alumni_part", 
                    "CREATE INDEX IF NOT EXISTS idx_thesis_alumni_part ON thesis(alumni_participation)");
                
                executeIndex(session, "idx_thesis_student_id", 
                    "CREATE INDEX IF NOT EXISTS idx_thesis_student_id ON thesis(student_id)");
                
                // Composite index for common queries
                executeIndex(session, "idx_thesis_examiner_dates", 
                    "CREATE INDEX IF NOT EXISTS idx_thesis_examiner_dates ON thesis(examiner, start_date, requirement_met)");
                
                // Student table indexes
                executeIndex(session, "idx_student_name", 
                    "CREATE INDEX IF NOT EXISTS idx_student_name ON students(name)");
                
                executeIndex(session, "idx_student_surname", 
                    "CREATE INDEX IF NOT EXISTS idx_student_surname ON students(surname)");
                
                executeIndex(session, "idx_student_student_id", 
                    "CREATE INDEX IF NOT EXISTS idx_student_student_id ON students(student_id)");
                
                executeIndex(session, "idx_student_uni_email", 
                    "CREATE INDEX IF NOT EXISTS idx_student_uni_email ON students(uni_email)");
                
                executeIndex(session, "idx_student_degree", 
                    "CREATE INDEX IF NOT EXISTS idx_student_degree ON students(degree)");
                
                executeIndex(session, "idx_student_field_of_study", 
                    "CREATE INDEX IF NOT EXISTS idx_student_field_of_study ON students(field_of_study)");
                
                tx.commit();
                LogManager.logSystemInfo("Database indexes created successfully");
                
            } catch (Exception e) {
                tx.rollback();
                LogManager.logSystemError("Error creating indexes: ", e);
                LogManager.logSystemError("Unexpected error", e);
            }
            
        } catch (Exception e) {
            LogManager.logSystemError("Error opening session for index creation: ", e);
            LogManager.logSystemError("Unexpected error", e);
        }
    }
    
    /**
     * Execute index creation and log result
     */
    private static void executeIndex(Session session, String indexName, String sql) {
        try {
            session.createNativeMutationQuery(sql).executeUpdate();
            LogManager.logSystemInfo("Index ensured: " + indexName);
        } catch (Exception e) {
            // Index might already exist or SQL might not be supported
            LogManager.logSystemWarning("Index skipped: " + indexName + " (reason: " + e.getMessage() + ")");
        }
    }
    
    /**
     * Check if indexes exist and report status
     */
    public static void verifyIndexes() {
        LogManager.logSystemInfo("Verifying database indexes...");
        
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            String sql = "SELECT TABLE_NAME, INDEX_NAME FROM INFORMATION_SCHEMA.INDEXES " +
                        "WHERE TABLE_NAME IN ('THESIS', 'STUDENTS') " +
                        "ORDER BY TABLE_NAME, INDEX_NAME";
            
            var results = session.createNativeQuery(sql, Object[].class).getResultList();
            
            LogManager.logSystemInfo("Existing indexes:");
            for (Object[] row : results) {
                LogManager.logSystemInfo("  " + row[0] + "." + row[1]);
            }
            
            LogManager.logSystemInfo("Total indexes: " + results.size());
            
        } catch (Exception e) {
            LogManager.logSystemError("Error verifying indexes: ", e);
        }
    }
    
    /**
     * Analyze table statistics for query optimizer
     */
    public static void analyzeStatistics() {
        LogManager.logSystemInfo("Analyzing table statistics...");
        
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Transaction tx = session.beginTransaction();
            
            try {
                session.createNativeMutationQuery("ANALYZE TABLE thesis").executeUpdate();
                session.createNativeMutationQuery("ANALYZE TABLE students").executeUpdate();
                
                tx.commit();
                LogManager.logSystemInfo("Statistics updated");
                
            } catch (Exception e) {
                tx.rollback();
                LogManager.logSystemError("Error analyzing statistics: ", e);
            }
            
        } catch (Exception e) {
            LogManager.logSystemError("Error in statistics analysis: ", e);
        }
    }
    
    
    /**
     * Run all optimization tasks
     */
    public static void optimizeDatabase() {
        createSearchIndexes();
        analyzeStatistics();
        verifyIndexes();
    }
}
