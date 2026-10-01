package app.services;

import app.entities.Thesis;
import app.config.HibernateUtil;
import app.config.LogManager;
import app.utils.I18nManager;
import app.utils.ThesisValidation;
import org.hibernate.Session;
import org.hibernate.Transaction;
import org.hibernate.exception.ConstraintViolationException;
import org.hibernate.query.Query;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public class ThesisService {

    private static final int MIN_PARTIAL_FILTER_LENGTH = 3;
    private static final String EFFECTIVE_DEADLINE_HQL =
        "(CASE " +
        "WHEN t.extension2 IS NOT NULL " +
        "AND (t.extension1 IS NULL OR t.extension2 >= t.extension1) " +
        "AND (t.endDate IS NULL OR t.extension2 >= t.endDate) THEN t.extension2 " +
        "WHEN t.extension1 IS NOT NULL " +
        "AND (t.endDate IS NULL OR t.extension1 >= t.endDate) THEN t.extension1 " +
        "ELSE t.endDate END)";
    private static final String NOT_COMPLETED_HQL =
        "((t.certificateIssued = false OR t.certificateIssued IS NULL) " +
        "AND t.degreeCompletionDate IS NULL)";
    private static final Map<String, List<String>> distinctValuesCache = new HashMap<>();
    
    private final ConfigService configService;
    
    public ThesisService() {
        this.configService = new ConfigService();
    }

    /**
     * Roll back a transaction without letting the rollback itself throw. After a failed
     * commit (e.g. a unique-constraint violation) the underlying JDBC connection may
     * already be closed, in which case rollback() would raise IllegalStateException and
     * mask the original failure — so callers could return their intended failure result.
     */
    private void rollbackQuietly(Transaction transaction) {
        if (transaction == null || !transaction.getStatus().canRollback()) {
            return;
        }
        try {
            transaction.rollback();
        } catch (Exception rollbackError) {
            LogManager.logSystemError("Transaction rollback failed: ", rollbackError);
        }
    }
    
    public List<Thesis> getAll() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery("FROM Thesis", Thesis.class)
                .setReadOnly(true)
                .getResultList();
        } catch (Exception e) {
            LogManager.logSystemError("Error fetching thesis records: ", e);
            return List.of();
        }
    }
    
    /**
     * Stream all thesis records in batches for memory-efficient export.
     * Processes records without loading all into memory at once.
     * 
     * @param processor Consumer to process each thesis record
     * @param batchSize Number of records to fetch per batch (default 500)
     */
    public void streamAllTheses(java.util.function.Consumer<Thesis> processor, int batchSize) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            int offset = 0;
            List<Thesis> batch;
            
            do {
                batch = session.createQuery("FROM Thesis t ORDER BY t.id", Thesis.class)
                    .setFirstResult(offset)
                    .setMaxResults(batchSize)
                    .setReadOnly(true)
                    .getResultList();
                
                for (Thesis thesis : batch) {
                    processor.accept(thesis);
                }
                
                // Clear session to release memory
                session.clear();
                offset += batchSize;
                
            } while (!batch.isEmpty());
            
        } catch (Exception e) {
            LogManager.logSystemError("Error streaming thesis records: ", e);
        }
    }
    
    /**
     * Stream thesis records by date range in batches for memory-efficient export.
     * 
     * @param fromDate Start date filter
     * @param toDate End date filter  
     * @param processor Consumer to process each thesis record
     * @param batchSize Number of records to fetch per batch
     */
    public void streamThesesByDateRange(java.time.Instant fromDate, java.time.Instant toDate, 
                                         java.util.function.Consumer<Thesis> processor, int batchSize) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            int offset = 0;
            List<Thesis> batch;
            
            do {
                batch = session.createQuery(
                    "FROM Thesis t WHERE t.updatedAt >= :fromDate AND t.updatedAt <= :toDate ORDER BY t.id", 
                    Thesis.class)
                    .setParameter("fromDate", fromDate)
                    .setParameter("toDate", toDate)
                    .setFirstResult(offset)
                    .setMaxResults(batchSize)
                    .setReadOnly(true)
                    .getResultList();
                
                for (Thesis thesis : batch) {
                    processor.accept(thesis);
                }
                
                session.clear();
                offset += batchSize;
                
            } while (!batch.isEmpty());
            
        } catch (Exception e) {
            LogManager.logSystemError("Error streaming thesis records by date range: ", e);
        }
    }
    
    /**
     * Count all thesis records in the database.
     * 
     * @return Total count of all thesis records
     */
    public long countAll() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Long count = session.createQuery("SELECT COUNT(t) FROM Thesis t", Long.class)
                .getSingleResult();
            return count != null ? count : 0L;
        } catch (Exception e) {
            LogManager.logSystemError("Error counting all thesis records: ", e);
            return 0L;
        }
    }
    
    /**
     * Count thesis records by date range.
     * 
     * @param fromDate Start date filter
     * @param toDate End date filter
     * @return Count of matching thesis records
     */
    public long countThesesByDateRange(java.time.Instant fromDate, java.time.Instant toDate) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Long count = session.createQuery(
                "SELECT COUNT(t) FROM Thesis t WHERE t.updatedAt >= :fromDate AND t.updatedAt <= :toDate", 
                Long.class)
                .setParameter("fromDate", fromDate)
                .setParameter("toDate", toDate)
                .getSingleResult();
            return count != null ? count : 0L;
        } catch (Exception e) {
            LogManager.logSystemError("Error counting thesis records by date range: ", e);
            return 0L;
        }
    }
    
    public Thesis findById(Long id) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.get(Thesis.class, id);
        } catch (Exception e) {
            LogManager.logSystemError("Error finding thesis: ", e);
            return null;
        }
    }

    public List<Thesis> findByStudentId(String studentId) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Query<Thesis> query = session.createQuery(
                "FROM Thesis WHERE studentId = :studentId", Thesis.class);
            query.setParameter("studentId", studentId);
            return query.getResultList();
        } catch (Exception e) {
            LogManager.logSystemError("Error finding thesis by student ID: ", e);
            return List.of();
        }
    }

    public Thesis findByUniEmail(String uniEmail) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Query<Thesis> query = session.createQuery(
                "FROM Thesis WHERE uniEmail = :email", Thesis.class);
            query.setParameter("email", uniEmail);
            query.setReadOnly(true);
            return query.uniqueResult();
        } catch (Exception e) {
            LogManager.logSystemError("Error finding thesis by email: ", e);
            return null;
        }
    }
    
    /**
     * Find thesis by composite key (for import duplicate detection)
     * @param studentId Student ID
     * @param degree Degree program
     * @param fieldOfStudy Field of study
     * @param submittedDate Submitted date (can be null)
     * @return Matching thesis or null
     */
    public Thesis findByCompositeKey(String studentId, String degree, String fieldOfStudy, LocalDate submittedDate) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            String hql;
            Query<Thesis> query;
            
            if (submittedDate != null) {
                hql = "FROM Thesis WHERE studentId = :studentId AND degree = :degree AND fieldOfStudy = :fieldOfStudy AND submittedDate = :submittedDate";
                query = session.createQuery(hql, Thesis.class);
                query.setParameter("studentId", studentId);
                query.setParameter("degree", degree);
                query.setParameter("fieldOfStudy", fieldOfStudy);
                query.setParameter("submittedDate", submittedDate);
            } else {
                hql = "FROM Thesis WHERE studentId = :studentId AND degree = :degree AND fieldOfStudy = :fieldOfStudy AND submittedDate IS NULL";
                query = session.createQuery(hql, Thesis.class);
                query.setParameter("studentId", studentId);
                query.setParameter("degree", degree);
                query.setParameter("fieldOfStudy", fieldOfStudy);
            }
            
            query.setReadOnly(true);
            return query.uniqueResult();
        } catch (Exception e) {
            LogManager.logSystemError("Error finding thesis by composite key: ", e);
            return null;
        }
    }
    
    public boolean saveWithResult(Thesis thesis) {
        Transaction transaction = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            transaction = session.beginTransaction();
            session.merge(thesis);
            transaction.commit();
            clearDistinctValuesCache();
            return true;
        } catch (Exception e) {
            rollbackQuietly(transaction);
            LogManager.logSystemError("Error saving thesis: ", e);
            notifyPersistenceError("notification.thesis.save.failed", e);
            return false;
        }
    }

    public void save(Thesis thesis) {
        saveWithResult(thesis);
    }

    public boolean saveSanitizedWithResult(Thesis thesis) {
        Transaction transaction = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            ThesisValidation.sanitizeThesis(thesis);
            transaction = session.beginTransaction();
            session.merge(thesis);
            transaction.commit();
            clearDistinctValuesCache();
            return true;
        } catch (Exception e) {
            rollbackQuietly(transaction);
            LogManager.logSystemError("Error saving thesis: ", e);
            notifyPersistenceError("notification.thesis.save.failed", e);
            return false;
        }
    }

    public void saveSanitized(Thesis thesis) {
        saveSanitizedWithResult(thesis);
    }
    
    public void delete(Thesis thesis) {
        Transaction transaction = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            transaction = session.beginTransaction();
            session.remove(session.contains(thesis) ? thesis : session.merge(thesis));
            transaction.commit();
            clearDistinctValuesCache();
        } catch (Exception e) {
            rollbackQuietly(transaction);
            LogManager.logSystemError("Error deleting thesis: ", e);
            notifyPersistenceError("notification.thesis.delete.failed", e);
        }
    }

    private void notifyPersistenceError(String messageKey, Exception e) {
        I18nManager i18n = I18nManager.getInstance();

        if (isDuplicateConstraintViolation(e)) {
            DesktopNotificationService.getInstance().notify(
                i18n.getString("notification.thesis.title"),
                "failed",
                i18n.getString("validation.error.duplicate.combination")
            );
            return;
        }

        DesktopNotificationService.getInstance().notify(
            i18n.getString("notification.thesis.title"),
            "failed",
            i18n.getString(messageKey, e.getMessage())
        );
    }

    private boolean isDuplicateConstraintViolation(Throwable throwable) {
        Throwable current = throwable;
        while (current != null) {
            if (current instanceof ConstraintViolationException) {
                return true;
            }

            if (current instanceof java.sql.SQLIntegrityConstraintViolationException) {
                return true;
            }

            if (current instanceof SQLException sqlException) {
                if ("23505".equals(sqlException.getSQLState())) {
                    return true;
                }
            }

            String message = current.getMessage();
            if (message != null && message.toLowerCase().contains("uq_thesis_duplicate_key_norm")) {
                return true;
            }

            current = current.getCause();
        }
        return false;
    }

    /**
     * Get distinct non-empty values for a filterable thesis field.
     * Results are cached and automatically invalidated on thesis save/delete.
     */
    public List<String> getDistinctFieldValues(String fieldKey) {
        if (fieldKey == null || fieldKey.trim().isEmpty()) {
            return List.of();
        }

        String normalizedKey = fieldKey.trim();
        if (distinctValuesCache.containsKey(normalizedKey)) {
            return new ArrayList<>(distinctValuesCache.get(normalizedKey));
        }

        String entityField = mapDistinctFieldKey(normalizedKey);
        if (entityField == null) {
            return List.of();
        }

        String hql = "SELECT DISTINCT t." + entityField +
            " FROM Thesis t WHERE t." + entityField +
            " IS NOT NULL AND TRIM(t." + entityField + ") <> '' ORDER BY LOWER(t." + entityField + ")";

        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            List<String> values = session.createQuery(hql, String.class)
                .setReadOnly(true)
                .getResultList();

            List<String> safeValues = values != null ? values : List.of();
            distinctValuesCache.put(normalizedKey, new ArrayList<>(safeValues));
            return new ArrayList<>(safeValues);
        } catch (Exception e) {
            LogManager.logSystemError("Error fetching distinct values for field '" + normalizedKey + "': ", e);
            return List.of();
        }
    }

    public static void clearDistinctValuesCache() {
        distinctValuesCache.clear();
    }

    private String mapDistinctFieldKey(String fieldKey) {
        return switch (fieldKey) {
            case "degree" -> "degree";
            case "fieldOfStudy" -> "fieldOfStudy";
            case "examiner" -> "examiner";
            case "reviewer" -> "reviewer";
            case "preferredLang" -> "preferredLang";
            default -> null;
        };
    }
    
    /**
     * Full-text search using H2 FT indexes
     * Provides fuzzy matching, stemming, and relevance ranking
     * Falls back to LIKE search if FT not available
     * 
     * @param keyword Search keyword (minimum 3 characters)
     * @return List of matching theses, ordered by relevance
     */
    public List<Thesis> fullTextSearch(String keyword) {
        // Minimum 3 characters required
        if (keyword == null || keyword.trim().isEmpty() || keyword.trim().length() < 3) {
            return List.of();
        }
        
        try {
            // Get matching IDs from full-text search (searches all thesis fields including student fields)
            List<Long> thesisIds = FullTextSearchService.searchThesisIds(keyword);
            
            if (thesisIds.isEmpty()) {
                return List.of();
            }
            
            try (Session session = HibernateUtil.getSessionFactory().openSession()) {
                String hql = "FROM Thesis t WHERE t.id IN :thesisIds";
                Query<Thesis> query = session.createQuery(hql, Thesis.class);
                query.setParameter("thesisIds", thesisIds);
                query.setReadOnly(true);
                return query.getResultList();
            }
            
        } catch (Exception e) {
            // Don't fallback to LIKE search - too slow for large datasets
            // Log the error and return empty result
            LogManager.logSystemError("Full-text search failed: ", e);
            return List.of();
        }
    }

    public List<Thesis> findByExaminer(String examiner) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Query<Thesis> query = session.createQuery(
                "FROM Thesis WHERE examiner = :examiner", Thesis.class);
            query.setParameter("examiner", examiner);
            query.setReadOnly(true);
            return query.getResultList();
        } catch (Exception e) {
            LogManager.logSystemError("Error finding thesis by examiner: ", e);
            return List.of();
        }
    }

    public List<Thesis> findByReviewer(String reviewer) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Query<Thesis> query = session.createQuery(
                "FROM Thesis WHERE reviewer = :reviewer", Thesis.class);
            query.setParameter("reviewer", reviewer);
            query.setReadOnly(true);
            return query.getResultList();
        } catch (Exception e) {
            LogManager.logSystemError("Error finding thesis by reviewer: ", e);
            return List.of();
        }
    }

    /**
     * Get paginated thesis records with optional search/filter
     * 
     * @param offset Page number (0-based)
     * @param limit Number of records per page
     * @param searchKeyword Optional search keyword (null for no search)
     * @param sortField Field to sort by (null for default)
     * @param sortAscending Sort direction (true for ASC, false for DESC)
     * @return List of thesis records for the requested page
     */
    public List<Thesis> getPage(int offset, int limit, String searchKeyword, String sortField, boolean sortAscending) {
        return getPage(offset, limit, searchKeyword, null, sortField, sortAscending);
    }
    
    /**
     * Get paginated thesis records with advanced filtering
     * 
     * @param offset Page number (0-based)
     * @param limit Number of records per page
     * @param searchKeyword Optional search keyword (null for no search)
     * @param filters Optional filter criteria (null for no filters)
     * @param sortField Field to sort by (null for default)
     * @param sortAscending Sort direction (true for ASC, false for DESC)
     * @return List of thesis records for the requested page
     */
    public List<Thesis> getPage(int offset, int limit, String searchKeyword, FilterCriteria filters, String sortField, boolean sortAscending) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            StringBuilder hql = new StringBuilder("FROM Thesis t WHERE 1=1");
            List<Object> parameters = new ArrayList<>();
            
            // Add Full-Text Search condition if keyword provided
            if (searchKeyword != null && !searchKeyword.trim().isEmpty() && searchKeyword.trim().length() >= 3) {
                // Use H2 Full-Text Search for better performance and features
                List<Long> thesisIds = FullTextSearchService.searchThesisIds(searchKeyword);
                
                if (!thesisIds.isEmpty()) {
                    hql.append(" AND t.id IN ?").append(parameters.size() + 1);
                    parameters.add(thesisIds);
                } else {
                    // No matches found - return empty result by adding impossible condition
                    hql.append(" AND 1=0");
                }
            }
            
            // Add advanced filters
            if (filters != null) {
                addFilterConditions(hql, parameters, filters);
            }
            
            // Add sorting
            if (sortField != null && !sortField.isEmpty()) {
                String direction = sortAscending ? "ASC" : "DESC";
                String entityField = mapSortField(sortField);
                hql.append(" ORDER BY ").append(entityField).append(" ").append(direction);
            }
            
            Query<Thesis> query = session.createQuery(hql.toString(), Thesis.class);
            
            // Set parameters
            for (int i = 0; i < parameters.size(); i++) {
                query.setParameter(i + 1, parameters.get(i));
            }
            
            query.setFirstResult(offset * limit);
            query.setMaxResults(limit);
            query.setReadOnly(true);
            
            return query.getResultList();
        } catch (Exception e) {
            LogManager.logSystemError("Error fetching paginated thesis records: ", e);
            return List.of();
        }
    }

    /**
     * Count total thesis records with optional search/filter
     * 
     * @param searchKeyword Optional search keyword (null for no search)
     * @return Total count of matching records
     */
    public long count(String searchKeyword) {
        return count(searchKeyword, null);
    }
    
    /**
     * Count total thesis records with advanced filtering
     * 
     * @param searchKeyword Optional search keyword (null for no search)
     * @param filters Optional filter criteria (null for no filters)
     * @return Total count of matching records
     */
    public long count(String searchKeyword, FilterCriteria filters) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            StringBuilder hql = new StringBuilder("SELECT COUNT(t) FROM Thesis t WHERE 1=1");
            List<Object> parameters = new ArrayList<>();
            
            // Add Full-Text Search condition if keyword provided
            if (searchKeyword != null && !searchKeyword.trim().isEmpty() && searchKeyword.trim().length() >= 3) {
                // Use H2 Full-Text Search for better performance
                List<Long> thesisIds = FullTextSearchService.searchThesisIds(searchKeyword);
                
                if (!thesisIds.isEmpty()) {
                    hql.append(" AND t.id IN ?").append(parameters.size() + 1);
                    parameters.add(thesisIds);
                } else {
                    // No matches found - return 0
                    hql.append(" AND 1=0");
                }
            }
            
            // Add advanced filters
            if (filters != null) {
                addFilterConditions(hql, parameters, filters);
            }
            
            Query<Long> query = session.createQuery(hql.toString(), Long.class);
            
            // Set parameters
            for (int i = 0; i < parameters.size(); i++) {
                query.setParameter(i + 1, parameters.get(i));
            }
            
            return query.getSingleResult();
        } catch (Exception e) {
            LogManager.logSystemError("Error counting thesis records: ", e);
            return 0;
        }
    }
    
    /**
     * Add filter conditions to HQL query
     */
    private void addFilterConditions(StringBuilder hql, List<Object> parameters, FilterCriteria filters) {
        // Student ID optimized partial match:
        // - shorter than minimum: ignore partial filter
        // - longer inputs: prefix match to keep index-compatibility
        addOptimizedPrefixFilter(hql, parameters, "t.studentId", filters.getStudentId());
        
        // Student name (LIKE)
        String studentName = normalizePartialFilter(filters.getStudentName());
        if (studentName != null) {
            hql.append(" AND (LOWER(t.name) LIKE LOWER(?").append(parameters.size() + 1).append(")")
               .append(" OR LOWER(t.surname) LIKE LOWER(?").append(parameters.size() + 2).append("))");
            parameters.add("%" + studentName + "%");
            parameters.add("%" + studentName + "%");
        }
        
        // Student email (LIKE)
        String studentEmail = normalizePartialFilter(filters.getStudentEmail());
        if (studentEmail != null) {
            hql.append(" AND LOWER(t.uniEmail) LIKE LOWER(?").append(parameters.size() + 1).append(")");
            parameters.add("%" + studentEmail + "%");
        }
        
        // Degree (LIKE)
        String degree = normalizePartialFilter(filters.getDegree());
        if (degree != null) {
            hql.append(" AND LOWER(t.degree) LIKE LOWER(?").append(parameters.size() + 1).append(")");
            parameters.add("%" + degree + "%");
        }
        
        // Field of Study (LIKE)
        String fieldOfStudy = normalizePartialFilter(filters.getFieldOfStudy());
        if (fieldOfStudy != null) {
            hql.append(" AND LOWER(t.fieldOfStudy) LIKE LOWER(?").append(parameters.size() + 1).append(")");
            parameters.add("%" + fieldOfStudy + "%");
        }
        
        // Exam regulations optimized partial match (same strategy as Student ID)
        addOptimizedPrefixFilter(hql, parameters, "t.examinationRegulations", filters.getExamRegulations());
        
        // Title (LIKE)
        String title = normalizePartialFilter(filters.getTitle());
        if (title != null) {
            hql.append(" AND LOWER(t.title) LIKE LOWER(?").append(parameters.size() + 1).append(")");
            parameters.add("%" + title + "%");
        }
        
        // Examiner (LIKE)
        String examiner = normalizePartialFilter(filters.getExaminer());
        if (examiner != null) {
            hql.append(" AND LOWER(t.examiner) LIKE LOWER(?").append(parameters.size() + 1).append(")");
            parameters.add("%" + examiner + "%");
        }
        
        // Reviewer (LIKE)
        String reviewer = normalizePartialFilter(filters.getReviewer());
        if (reviewer != null) {
            hql.append(" AND LOWER(t.reviewer) LIKE LOWER(?").append(parameters.size() + 1).append(")");
            parameters.add("%" + reviewer + "%");
        }
        
        // Start Date Range
        if (filters.getStartDateFrom() != null) {
            hql.append(" AND t.startDate >= ?").append(parameters.size() + 1);
            parameters.add(filters.getStartDateFrom());
        }
        if (filters.getStartDateTo() != null) {
            hql.append(" AND t.startDate <= ?").append(parameters.size() + 1);
            parameters.add(filters.getStartDateTo());
        }
        
        // End Date Range
        if (filters.getEndDateFrom() != null) {
            hql.append(" AND t.endDate >= ?").append(parameters.size() + 1);
            parameters.add(filters.getEndDateFrom());
        }
        if (filters.getEndDateTo() != null) {
            hql.append(" AND t.endDate <= ?").append(parameters.size() + 1);
            parameters.add(filters.getEndDateTo());
        }
        
        // Submitted Date Range
        if (filters.getSubmittedDateFrom() != null) {
            hql.append(" AND t.submittedDate >= ?").append(parameters.size() + 1);
            parameters.add(filters.getSubmittedDateFrom());
        }
        if (filters.getSubmittedDateTo() != null) {
            hql.append(" AND t.submittedDate <= ?").append(parameters.size() + 1);
            parameters.add(filters.getSubmittedDateTo());
        }
        
        // Created At Range
        if (filters.getCreatedAtFrom() != null) {
            hql.append(" AND t.createdAt >= ?").append(parameters.size() + 1);
            parameters.add(filters.getCreatedAtFrom().atStartOfDay(java.time.ZoneId.systemDefault()).toInstant());
        }
        if (filters.getCreatedAtTo() != null) {
            hql.append(" AND t.createdAt <= ?").append(parameters.size() + 1);
            parameters.add(filters.getCreatedAtTo().atTime(23, 59, 59).atZone(java.time.ZoneId.systemDefault()).toInstant());
        }
        
        // Updated At Range
        if (filters.getUpdatedAtFrom() != null) {
            hql.append(" AND t.updatedAt >= ?").append(parameters.size() + 1);
            parameters.add(filters.getUpdatedAtFrom().atStartOfDay(java.time.ZoneId.systemDefault()).toInstant());
        }
        if (filters.getUpdatedAtTo() != null) {
            hql.append(" AND t.updatedAt <= ?").append(parameters.size() + 1);
            parameters.add(filters.getUpdatedAtTo().atTime(23, 59, 59).atZone(java.time.ZoneId.systemDefault()).toInstant());
        }
        
        // Preferred Language (LIKE)
        String preferredLang = normalizePartialFilter(filters.getPreferredLang());
        if (preferredLang != null) {
            hql.append(" AND LOWER(t.preferredLang) LIKE LOWER(?").append(parameters.size() + 1).append(")");
            parameters.add("%" + preferredLang + "%");
        }
        
        // Comment (LIKE) - Handle NULL values properly
        String comment = normalizePartialFilter(filters.getComment());
        if (comment != null) {
            hql.append(" AND t.comment IS NOT NULL AND LOWER(t.comment) LIKE LOWER(?").append(parameters.size() + 1).append(")");
            parameters.add("%" + comment + "%");
        }
        
        // Alumni Participation
        if (filters.getAlumniParticipation() != null) {
            if (filters.getAlumniParticipation()) {
                hql.append(" AND t.alumniParticipation = true");
            } else {
                hql.append(" AND (t.alumniParticipation = false OR t.alumniParticipation IS NULL)");
            }
        }
        
        // Requirement Met
        if (filters.getRequirementMet() != null) {
            if (filters.getRequirementMet()) {
                hql.append(" AND t.requirementMet = true");
            } else {
                hql.append(" AND (t.requirementMet = false OR t.requirementMet IS NULL)");
            }
        }
        
        // Certificate Issued
        if (filters.getCertificateIssued() != null) {
            if (filters.getCertificateIssued()) {
                hql.append(" AND t.certificateIssued = true");
            } else {
                hql.append(" AND (t.certificateIssued = false OR t.certificateIssued IS NULL)");
            }
        }
        
        // Email status filters: Use OR relationship for these three fields
        List<String> emailStatusConditions = new ArrayList<>();
        if (filters.getRegistrationEmailSent() != null) {
            if (filters.getRegistrationEmailSent()) {
                emailStatusConditions.add("t.registrationEmailSent = true");
            } else {
                emailStatusConditions.add("(t.registrationEmailSent = false OR t.registrationEmailSent IS NULL)");
            }
        }
        
        if (filters.getSubmissionEmailSent() != null) {
            if (filters.getSubmissionEmailSent()) {
                emailStatusConditions.add("t.submissionEmailSent = true");
            } else {
                emailStatusConditions.add("(t.submissionEmailSent = false OR t.submissionEmailSent IS NULL)");
            }
        }
        
        if (filters.getDeadlineEmailSent() != null) {
            if (filters.getDeadlineEmailSent()) {
                emailStatusConditions.add("t.deadlineEmailSent = true");
            } else {
                emailStatusConditions.add("(t.deadlineEmailSent = false OR t.deadlineEmailSent IS NULL)");
            }
        }
        
        // Combine email status filters with OR if any are present
        if (!emailStatusConditions.isEmpty()) {
            hql.append(" AND (").append(String.join(" OR ", emailStatusConditions)).append(")");
        }
        
        // Dashboard pending-email filters use the exact same eligibility rules as
        // their counters, so opening a counter cannot display unrelated records.
        String pendingEmailType = filters.getPendingEmailType();
        if ((pendingEmailType == null || pendingEmailType.isBlank())
                && Boolean.TRUE.equals(filters.getAnyPendingEmail())) {
            pendingEmailType = "any";
        }
        if (pendingEmailType != null && !pendingEmailType.isBlank()) {
            int reminderDays = 7;
            try {
                reminderDays = Integer.parseInt(configService.getValue("general", "deadline_reminder_days", "7"));
            } catch (Exception ignored) {
                // Use the documented default.
            }
            LocalDate reminderCutoff = LocalDate.now().plusDays(reminderDays);
            String registrationPending =
                "(t.registrationEmailSent = false OR t.registrationEmailSent IS NULL)";
            String submissionPending =
                "(t.submittedDate IS NOT NULL AND " +
                "(t.submissionEmailSent = false OR t.submissionEmailSent IS NULL))";
            String deadlinePending =
                "(" + NOT_COMPLETED_HQL + " AND t.submittedDate IS NULL AND " +
                EFFECTIVE_DEADLINE_HQL + " IS NOT NULL AND " + EFFECTIVE_DEADLINE_HQL +
                " <= ?" + (parameters.size() + 1) +
                " AND (t.deadlineEmailSent = false OR t.deadlineEmailSent IS NULL))";

            switch (pendingEmailType.toLowerCase()) {
                case "registration":
                    hql.append(" AND ").append(registrationPending);
                    break;
                case "submission":
                    hql.append(" AND ").append(submissionPending);
                    break;
                case "deadline":
                    hql.append(" AND ").append(deadlinePending);
                    parameters.add(reminderCutoff);
                    break;
                case "any":
                    hql.append(" AND (").append(registrationPending)
                       .append(" OR ").append(submissionPending)
                       .append(" OR ").append(deadlinePending).append(")");
                    parameters.add(reminderCutoff);
                    break;
                default:
                    LogManager.logSystemWarning("Unknown pending email type: " + pendingEmailType);
                    break;
            }
        }
        
        // Research Group (LIKE)
        String researchGroup = normalizePartialFilter(filters.getResearchGroup());
        if (researchGroup != null) {
            hql.append(" AND LOWER(t.researchGroup) LIKE LOWER(?").append(parameters.size() + 1).append(")");
            parameters.add("%" + researchGroup + "%");
        }
        
        // Extension 1 Range
        if (filters.getExtension1From() != null) {
            hql.append(" AND t.extension1 >= ?").append(parameters.size() + 1);
            parameters.add(filters.getExtension1From());
        }
        if (filters.getExtension1To() != null) {
            hql.append(" AND t.extension1 <= ?").append(parameters.size() + 1);
            parameters.add(filters.getExtension1To());
        }
        
        // Extension 2 Range
        if (filters.getExtension2From() != null) {
            hql.append(" AND t.extension2 >= ?").append(parameters.size() + 1);
            parameters.add(filters.getExtension2From());
        }
        if (filters.getExtension2To() != null) {
            hql.append(" AND t.extension2 <= ?").append(parameters.size() + 1);
            parameters.add(filters.getExtension2To());
        }
        
        // First Review Deadline Range
        if (filters.getFirstReviewDeadlineFrom() != null) {
            hql.append(" AND t.firstReviewDeadline >= ?").append(parameters.size() + 1);
            parameters.add(filters.getFirstReviewDeadlineFrom());
        }
        if (filters.getFirstReviewDeadlineTo() != null) {
            hql.append(" AND t.firstReviewDeadline <= ?").append(parameters.size() + 1);
            parameters.add(filters.getFirstReviewDeadlineTo());
        }
        
        // First Review Received Date Range
        if (filters.getFirstReviewReceivedDateFrom() != null) {
            hql.append(" AND t.firstReviewReceivedDate >= ?").append(parameters.size() + 1);
            parameters.add(filters.getFirstReviewReceivedDateFrom());
        }
        if (filters.getFirstReviewReceivedDateTo() != null) {
            hql.append(" AND t.firstReviewReceivedDate <= ?").append(parameters.size() + 1);
            parameters.add(filters.getFirstReviewReceivedDateTo());
        }
        
        // Defense Date Range
        if (filters.getDefenseDateFrom() != null) {
            hql.append(" AND t.defenseDate >= ?").append(parameters.size() + 1);
            parameters.add(filters.getDefenseDateFrom());
        }
        if (filters.getDefenseDateTo() != null) {
            hql.append(" AND t.defenseDate <= ?").append(parameters.size() + 1);
            parameters.add(filters.getDefenseDateTo());
        }
        
        // Degree Completion Date Range
        if (filters.getDegreeCompletionDateFrom() != null) {
            hql.append(" AND t.degreeCompletionDate >= ?").append(parameters.size() + 1);
            parameters.add(filters.getDegreeCompletionDateFrom());
        }
        if (filters.getDegreeCompletionDateTo() != null) {
            hql.append(" AND t.degreeCompletionDate <= ?").append(parameters.size() + 1);
            parameters.add(filters.getDegreeCompletionDateTo());
        }
        
        // Certificate Issue Date Range
        if (filters.getCertificateIssueDateFrom() != null) {
            hql.append(" AND t.certificateIssueDate >= ?").append(parameters.size() + 1);
            parameters.add(filters.getCertificateIssueDateFrom());
        }
        if (filters.getCertificateIssueDateTo() != null) {
            hql.append(" AND t.certificateIssueDate <= ?").append(parameters.size() + 1);
            parameters.add(filters.getCertificateIssueDateTo());
        }
        
        // Form Version (LIKE)
        String formVersion = normalizePartialFilter(filters.getFormVersion());
        if (formVersion != null) {
            hql.append(" AND LOWER(t.formVersion) LIKE LOWER(?").append(parameters.size() + 1).append(")");
            parameters.add("%" + formVersion + "%");
        }
        
        // Is External Thesis
        if (filters.getIsExternalThesis() != null) {
            if (filters.getIsExternalThesis()) {
                hql.append(" AND t.isExternalThesis = true");
            } else {
                hql.append(" AND (t.isExternalThesis = false OR t.isExternalThesis IS NULL)");
            }
        }
        
        // Thesis lifecycle status filter (from Dashboard) - mutually exclusive partition:
        // - active:       registered but not yet submitted (in progress)
        // - under_review: submitted, but not yet completed
        // - completed:    certificate issued OR degree completion recorded
        if (filters.getThesisStatus() != null && !filters.getThesisStatus().trim().isEmpty()) {
            switch (filters.getThesisStatus().toLowerCase()) {
                case "completed":
                    hql.append(" AND (t.certificateIssued = true OR t.degreeCompletionDate IS NOT NULL)");
                    break;
                case "active":
                    hql.append(" AND (t.certificateIssued = false OR t.certificateIssued IS NULL)")
                       .append(" AND t.degreeCompletionDate IS NULL AND t.submittedDate IS NULL");
                    break;
                case "under_review":
                    hql.append(" AND (t.certificateIssued = false OR t.certificateIssued IS NULL)")
                       .append(" AND t.degreeCompletionDate IS NULL AND t.submittedDate IS NOT NULL");
                    break;
            }
        }
        
        // Deadline Status filter (from Dashboard)
        // - upcoming: endDate IS NOT NULL AND submittedDate IS NULL AND endDate >= today AND endDate <= today+reminderDays
        // - overdue: endDate IS NOT NULL AND submittedDate IS NULL AND endDate < today
        if (filters.getDeadlineStatus() != null && !filters.getDeadlineStatus().trim().isEmpty()) {
            LocalDate today = LocalDate.now();
            switch (filters.getDeadlineStatus().toLowerCase()) {
                case "upcoming":
                    // Get reminder days from config (default 7)
                    int reminderDays = 7;
                    try {
                        reminderDays = Integer.parseInt(configService.getValue("general", "deadline_reminder_days", "7"));
                    } catch (Exception e) {
                        // Use default
                    }
                    LocalDate endDate = today.plusDays(reminderDays);
                    hql.append(" AND ").append(NOT_COMPLETED_HQL)
                       .append(" AND ").append(EFFECTIVE_DEADLINE_HQL).append(" IS NOT NULL AND t.submittedDate IS NULL")
                       .append(" AND ").append(EFFECTIVE_DEADLINE_HQL).append(" >= ?").append(parameters.size() + 1)
                       .append(" AND ").append(EFFECTIVE_DEADLINE_HQL).append(" <= ?").append(parameters.size() + 2);
                    parameters.add(today);
                    parameters.add(endDate);
                    break;
                case "overdue":
                    hql.append(" AND ").append(NOT_COMPLETED_HQL)
                       .append(" AND ").append(EFFECTIVE_DEADLINE_HQL).append(" IS NOT NULL AND t.submittedDate IS NULL")
                       .append(" AND ").append(EFFECTIVE_DEADLINE_HQL).append(" < ?").append(parameters.size() + 1);
                    parameters.add(today);
                    break;
            }
        }
    }

    private void addOptimizedPrefixFilter(StringBuilder hql, List<Object> parameters, String field, String rawValue) {
        String value = normalizePartialFilter(rawValue);
        if (value == null) {
            return;
        }

        hql.append(" AND LOWER(").append(field).append(") LIKE LOWER(?").append(parameters.size() + 1).append(")");
        parameters.add(value + "%");
    }

    private String normalizePartialFilter(String rawValue) {
        if (rawValue == null) {
            return null;
        }

        String value = rawValue.trim();
        if (value.length() < MIN_PARTIAL_FILTER_LENGTH) {
            return null;
        }

        return value;
    }

    /**
     * Map UI field names to entity field paths
     */
    private String mapSortField(String uiField) {
        return switch (uiField) {
            case "studentId" -> "t.studentId";
            case "studentName" -> "t.surname";
            case "name" -> "t.name";
            case "surname" -> "t.surname";
            case "studentEmail" -> "t.uniEmail";
            case "uniEmail" -> "t.uniEmail";
            case "privateEmail" -> "t.privateEmail";
            case "phone" -> "t.phone";
            case "postalAddress" -> "t.postalAddress";
            case "dob" -> "t.dob";
            case "birthPlace" -> "t.birthPlace";
            case "degree" -> "t.degree";
            case "fieldOfStudy" -> "t.fieldOfStudy";
            case "examRegulations" -> "t.examinationRegulations";
            case "examinationRegulations" -> "t.examinationRegulations";
            case "title" -> "t.title";
            case "examiner" -> "t.examiner";
            case "reviewer" -> "t.reviewer";
            case "startDate" -> "t.startDate";
            case "endDate" -> "t.endDate";
            case "submittedDate" -> "t.submittedDate";
            case "preferredLang" -> "t.preferredLang";
            case "alumniPart" -> "t.alumniParticipation";
            case "alumniParticipation" -> "t.alumniParticipation";
            case "requirementMet" -> "t.requirementMet";
            case "comment" -> "t.comment";
            case "researchGroup" -> "t.researchGroup";
            case "extension1" -> "t.extension1";
            case "extension2" -> "t.extension2";
            case "firstReviewDeadline" -> "t.firstReviewDeadline";
            case "firstReviewReceivedDate" -> "t.firstReviewReceivedDate";
            case "defenseDate" -> "t.defenseDate";
            case "degreeCompletionDate" -> "t.degreeCompletionDate";
            case "certificateIssued" -> "t.certificateIssued";
            case "certificateIssueDate" -> "t.certificateIssueDate";
            case "formVersion" -> "t.formVersion";
            case "isExternalThesis" -> "t.isExternalThesis";
            default -> "t.id"; // Default sort by ID
        };
    }
    
    /**
     * Count theses that need registration email (email not yet sent)
     * Optimized COUNT query for Dashboard
     */
    public long countThesesNeedingRegistrationEmail() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            String hql = "SELECT COUNT(t) FROM Thesis t WHERE t.registrationEmailSent = false OR t.registrationEmailSent IS NULL";
            return session.createQuery(hql, Long.class).getSingleResult();
        } catch (Exception e) {
            LogManager.logSystemError("Error counting theses needing registration email: ", e);
            return 0;
        }
    }
    
    /**
     * Count theses that need deadline reminder email (within reminder window)
     * Optimized COUNT query for Dashboard
     */
    public long countThesesNeedingDeadlineEmail(LocalDate withinDate) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            String hql = "SELECT COUNT(t) FROM Thesis t " +
                        "WHERE t.submittedDate IS NULL " +
                        "AND " + NOT_COMPLETED_HQL + " " +
                        "AND " + EFFECTIVE_DEADLINE_HQL + " IS NOT NULL " +
                        "AND " + EFFECTIVE_DEADLINE_HQL + " <= :withinDate " +
                        "AND (t.deadlineEmailSent = false OR t.deadlineEmailSent IS NULL)";
            return session.createQuery(hql, Long.class)
                    .setParameter("withinDate", withinDate)
                    .getSingleResult();
        } catch (Exception e) {
            LogManager.logSystemError("Error counting theses needing deadline email: ", e);
            return 0;
        }
    }
    
    /**
     * Count theses that need submission confirmation email
     * Optimized COUNT query for Dashboard
     */
    public long countThesesNeedingSubmissionEmail() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            String hql = "SELECT COUNT(t) FROM Thesis t " +
                        "WHERE t.submittedDate IS NOT NULL " +
                        "AND (t.submissionEmailSent = false OR t.submissionEmailSent IS NULL)";
            return session.createQuery(hql, Long.class).getSingleResult();
        } catch (Exception e) {
            LogManager.logSystemError("Error counting theses needing submission email: ", e);
            return 0;
        }
    }
    
    /**
     * Get dashboard lifecycle statistics without loading all entities.
     * Returns a mutually exclusive partition: [active, underReview, completed] where
     *   active      = registered but not yet submitted (in progress),
     *   underReview = submitted but not yet completed (assessment / certificate pending),
     *   completed   = certificate issued OR degree completion recorded.
     */
    public long[] getDashboardStats() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            String hql = """
                SELECT
                    COUNT(CASE WHEN (t.certificateIssued = false OR t.certificateIssued IS NULL)
                               AND t.degreeCompletionDate IS NULL AND t.submittedDate IS NULL THEN 1 END),
                    COUNT(CASE WHEN (t.certificateIssued = false OR t.certificateIssued IS NULL)
                               AND t.degreeCompletionDate IS NULL AND t.submittedDate IS NOT NULL THEN 1 END),
                    COUNT(CASE WHEN t.certificateIssued = true OR t.degreeCompletionDate IS NOT NULL THEN 1 END)
                FROM Thesis t
            """;

            Object[] result = session.createQuery(hql, Object[].class).getSingleResult();
            return new long[] {
                ((Number) result[0]).longValue(),
                ((Number) result[1]).longValue(),
                ((Number) result[2]).longValue()
            };
        } catch (Exception e) {
            LogManager.logSystemError("Error getting dashboard stats: ", e);
            return new long[] {0, 0, 0};
        }
    }
    
    /**
     * Get upcoming deadlines without loading all entities
     */
    public List<Thesis> getUpcomingDeadlines() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            // Get deadline reminder days from settings (default 7 days)
            int reminderDays = Integer.parseInt(configService.getValue("general", "deadline_reminder_days", "7"));
            
            LocalDate today = LocalDate.now();
            LocalDate endDate = today.plusDays(reminderDays);
            
            String hql = "FROM Thesis t WHERE " + EFFECTIVE_DEADLINE_HQL + " IS NOT NULL " +
                "AND " + NOT_COMPLETED_HQL + " AND t.submittedDate IS NULL " +
                "AND " + EFFECTIVE_DEADLINE_HQL + " >= :today " +
                "AND " + EFFECTIVE_DEADLINE_HQL + " <= :endDate " +
                "ORDER BY " + EFFECTIVE_DEADLINE_HQL + " ASC";
            
            return session.createQuery(hql, Thesis.class)
                    .setParameter("today", today)
                    .setParameter("endDate", endDate)
                    .setMaxResults(4)
                    .setReadOnly(true)
                    .getResultList();
        } catch (Exception e) {
            LogManager.logSystemError("Error getting upcoming deadlines: ", e);
            return List.of();
        }
    }

    /**
     * Registration emails still to send for theses starting within the given window.
     * The same eligibility rules are used by the dashboard drill-down filter.
     */
    public List<Thesis> getUpcomingRegistrationStarts(LocalDate fromDate, LocalDate throughDate) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            String hql = "FROM Thesis t WHERE t.startDate >= :fromDate " +
                "AND t.startDate <= :throughDate " +
                "AND " + NOT_COMPLETED_HQL + " AND t.submittedDate IS NULL " +
                "AND (t.registrationEmailSent = false OR t.registrationEmailSent IS NULL) " +
                "ORDER BY t.startDate ASC, t.id ASC";
            return session.createQuery(hql, Thesis.class)
                .setParameter("fromDate", fromDate)
                .setParameter("throughDate", throughDate)
                .setMaxResults(4)
                .setReadOnly(true)
                .getResultList();
        } catch (Exception e) {
            LogManager.logSystemError("Error getting upcoming registration starts: ", e);
            return List.of();
        }
    }
    
    public List<Thesis> getOverdueTheses() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            LocalDate today = LocalDate.now();
            
            String hql = "FROM Thesis t WHERE " + EFFECTIVE_DEADLINE_HQL + " IS NOT NULL " +
                "AND " + NOT_COMPLETED_HQL + " AND t.submittedDate IS NULL " +
                "AND " + EFFECTIVE_DEADLINE_HQL + " < :today " +
                "ORDER BY " + EFFECTIVE_DEADLINE_HQL + " ASC";
            
            return session.createQuery(hql, Thesis.class)
                    .setParameter("today", today)
                    .setMaxResults(4)
                    .setReadOnly(true)
                    .getResultList();
        } catch (Exception e) {
            LogManager.logSystemError("Error getting overdue theses: ", e);
            return List.of();
        }
    }
    
    /**
     * Bulk update registration email status for multiple thesis records
     * Optimized: Uses single UPDATE query instead of N entity updates
     */
    public int bulkUpdateRegistrationEmailSent(List<Thesis> theses, boolean sent) {
        if (theses == null || theses.isEmpty()) {
            return 0;
        }
        
        // Extract IDs from thesis objects
        List<Long> thesisIds = theses.stream()
            .map(Thesis::getId)
            .filter(id -> id != null)
            .collect(java.util.stream.Collectors.toList());
        
        if (thesisIds.isEmpty()) {
            return 0;
        }
        
        Transaction transaction = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            transaction = session.beginTransaction();
            
            // Single UPDATE query - much faster than N merges
            int updatedCount = session.createMutationQuery(
                "UPDATE Thesis t SET t.registrationEmailSent = :sent WHERE t.id IN :ids")
                .setParameter("sent", sent)
                .setParameter("ids", thesisIds)
                .executeUpdate();
            
            transaction.commit();
            LogManager.logSystemInfo("Bulk updated registration email status for " + updatedCount + " thesis records");
            return updatedCount;
        } catch (Exception e) {
            rollbackQuietly(transaction);
            LogManager.logSystemError("Error bulk updating registration email status: ", e);
            return -1;
        }
    }
    
    /**
     * Bulk update submission email status for multiple thesis records
     * Optimized: Uses single UPDATE query instead of N entity updates
     */
    public int bulkUpdateSubmissionEmailSent(List<Thesis> theses, boolean sent) {
        if (theses == null || theses.isEmpty()) {
            return 0;
        }
        
        // Extract IDs from thesis objects
        List<Long> thesisIds = theses.stream()
            .map(Thesis::getId)
            .filter(id -> id != null)
            .collect(java.util.stream.Collectors.toList());
        
        if (thesisIds.isEmpty()) {
            return 0;
        }
        
        Transaction transaction = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            transaction = session.beginTransaction();
            
            // Single UPDATE query - much faster than N merges
            int updatedCount = session.createMutationQuery(
                "UPDATE Thesis t SET t.submissionEmailSent = :sent WHERE t.id IN :ids")
                .setParameter("sent", sent)
                .setParameter("ids", thesisIds)
                .executeUpdate();
            
            transaction.commit();
            LogManager.logSystemInfo("Bulk updated submission email status for " + updatedCount + " thesis records");
            return updatedCount;
        } catch (Exception e) {
            rollbackQuietly(transaction);
            LogManager.logSystemError("Error bulk updating submission email status: ", e);
            return -1;
        }
    }
    
    /**
     * Bulk update deadline email status for multiple thesis records
     * Optimized: Uses single UPDATE query instead of N entity updates
     */
    public int bulkUpdateDeadlineEmailSent(List<Thesis> theses, boolean sent) {
        if (theses == null || theses.isEmpty()) {
            return 0;
        }
        
        // Extract IDs from thesis objects
        List<Long> thesisIds = theses.stream()
            .map(Thesis::getId)
            .filter(id -> id != null)
            .collect(java.util.stream.Collectors.toList());
        
        if (thesisIds.isEmpty()) {
            return 0;
        }
        
        Transaction transaction = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            transaction = session.beginTransaction();
            
            // Single UPDATE query - much faster than N merges
            int updatedCount = session.createMutationQuery(
                "UPDATE Thesis t SET t.deadlineEmailSent = :sent WHERE t.id IN :ids")
                .setParameter("sent", sent)
                .setParameter("ids", thesisIds)
                .executeUpdate();
            
            transaction.commit();
            LogManager.logSystemInfo("Bulk updated deadline email status for " + updatedCount + " thesis records");
            return updatedCount;
        } catch (Exception e) {
            rollbackQuietly(transaction);
            LogManager.logSystemError("Error bulk updating deadline email status: ", e);
            return -1;
        }
    }
    
    /**
     * Get all thesis records filtered by update date range
     * Optimized for CSV export - filters in database instead of in-memory
     */
    public List<Thesis> getAllByDateRange(java.time.Instant fromDate, java.time.Instant toDate) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            // Build query with date filtering
            String hql = "FROM Thesis t " +
                        "WHERE t.updatedAt >= :fromDate AND t.updatedAt <= :toDate";
            
            Query<Thesis> query = session.createQuery(hql, Thesis.class);
            query.setParameter("fromDate", fromDate);
            query.setParameter("toDate", toDate);
            query.setReadOnly(true);
            
            return query.getResultList();
        } catch (Exception e) {
            LogManager.logSystemError("Error fetching thesis records by date range: ", e);
            return List.of();
        }
    }
}
