package app.services;

import app.entities.Thesis;
import app.entities.Student;
import app.config.HibernateUtil;
import org.hibernate.Session;
import org.hibernate.Transaction;
import org.hibernate.query.Query;

import java.time.LocalDate;
import java.util.List;
import java.util.ArrayList;

public class ThesisService {
    
    private final ConfigService configService;
    
    public ThesisService() {
        this.configService = new ConfigService();
    }
    
    public List<Thesis> getAll() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            // Use HQL with proper join fetch to avoid lazy loading issues
            return session.createQuery(
                "FROM Thesis t LEFT JOIN FETCH t.student", Thesis.class)
                .setReadOnly(true)
                .getResultList();
        } catch (Exception e) {
            System.err.println("Error fetching thesis records: " + e.getMessage());
            e.printStackTrace();
            return List.of();
        }
    }
    
    public Thesis findById(Long id) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.get(Thesis.class, id);
        } catch (Exception e) {
            System.err.println("Error finding thesis: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }

    public List<Thesis> findByStudent(Student student) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Query<Thesis> query = session.createQuery(
                "FROM Thesis WHERE student = :student", Thesis.class);
            query.setParameter("student", student);
            return query.getResultList();
        } catch (Exception e) {
            System.err.println("Error finding thesis by student: " + e.getMessage());
            e.printStackTrace();
            return List.of();
        }
    }

    public Thesis findByStudentIdAndTitle(String studentId, String title) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Query<Thesis> query = session.createQuery(
                "FROM Thesis t WHERE t.student.studentId = :studentId AND t.title = :title", Thesis.class);
            query.setParameter("studentId", studentId);
            query.setParameter("title", title);
            return query.uniqueResult();
        } catch (Exception e) {
            System.err.println("Error finding thesis by student ID and title: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }
    
    public void save(Thesis thesis) {
        Transaction transaction = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            transaction = session.beginTransaction();
            session.merge(thesis);
            transaction.commit();
        } catch (Exception e) {
            if (transaction != null) {
                transaction.rollback();
            }
            System.err.println("Error saving thesis: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    public void delete(Thesis thesis) {
        Transaction transaction = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            transaction = session.beginTransaction();
            session.remove(session.contains(thesis) ? thesis : session.merge(thesis));
            transaction.commit();
        } catch (Exception e) {
            if (transaction != null) {
                transaction.rollback();
            }
            System.err.println("Error deleting thesis: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    public List<Thesis> searchByKeyword(String keyword) {
        // Minimum 3 characters required for search
        if (keyword == null || keyword.trim().isEmpty() || keyword.trim().length() < 3) {
            return List.of();
        }
        
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            // Search: title, examiner, reviewer, comment, student name/ID only
            String hql = "FROM Thesis t WHERE " +
                        "LOWER(t.title) LIKE LOWER(:pattern) " +
                        "OR LOWER(t.examiner) LIKE LOWER(:pattern) " +
                        "OR LOWER(t.reviewer) LIKE LOWER(:pattern) " +
                        "OR LOWER(t.comment) LIKE LOWER(:pattern) " +
                        "OR LOWER(t.student.name) LIKE LOWER(:pattern) " +
                        "OR LOWER(t.student.surname) LIKE LOWER(:pattern) " +
                        "OR LOWER(t.student.studentId) LIKE LOWER(:pattern)";
            
            Query<Thesis> query = session.createQuery(hql, Thesis.class);
            query.setParameter("pattern", "%" + keyword + "%");
            query.setReadOnly(true);
            return query.getResultList();
        } catch (Exception e) {
            System.err.println("Error searching thesis records: " + e.getMessage());
            e.printStackTrace();
            return List.of();
        }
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
            // Get matching IDs from full-text search (includes both thesis and student matches)
            List<Long> thesisIds = FullTextSearchService.searchThesisIds(keyword);
            List<Long> studentIds = FullTextSearchService.searchStudentIds(keyword);
            
            if (thesisIds.isEmpty() && studentIds.isEmpty()) {
                return List.of();
            }
            
            try (Session session = HibernateUtil.getSessionFactory().openSession()) {
                String hql;
                Query<Thesis> query;
                
                if (!thesisIds.isEmpty() && !studentIds.isEmpty()) {
                    // Search both thesis and student matches
                    hql = "FROM Thesis t LEFT JOIN FETCH t.student " +
                          "WHERE t.id IN :thesisIds OR t.student.id IN :studentIds";
                    query = session.createQuery(hql, Thesis.class);
                    query.setParameter("thesisIds", thesisIds);
                    query.setParameter("studentIds", studentIds);
                } else if (!thesisIds.isEmpty()) {
                    // Only thesis matches
                    hql = "FROM Thesis t LEFT JOIN FETCH t.student WHERE t.id IN :thesisIds";
                    query = session.createQuery(hql, Thesis.class);
                    query.setParameter("thesisIds", thesisIds);
                } else {
                    // Only student matches
                    hql = "FROM Thesis t LEFT JOIN FETCH t.student WHERE t.student.id IN :studentIds";
                    query = session.createQuery(hql, Thesis.class);
                    query.setParameter("studentIds", studentIds);
                }
                
                query.setReadOnly(true);
                return query.getResultList();
            }
            
        } catch (Exception e) {
            // Fallback to regular search if FT fails
            System.err.println("Full-text search failed, falling back to LIKE search: " + e.getMessage());
            return searchByKeyword(keyword);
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
            System.err.println("Error finding thesis by examiner: " + e.getMessage());
            e.printStackTrace();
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
            System.err.println("Error finding thesis by reviewer: " + e.getMessage());
            e.printStackTrace();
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
            StringBuilder hql = new StringBuilder("FROM Thesis t LEFT JOIN FETCH t.student s WHERE 1=1");
            List<Object> parameters = new ArrayList<>();
            
            // Add Full-Text Search condition if keyword provided
            if (searchKeyword != null && !searchKeyword.trim().isEmpty() && searchKeyword.trim().length() >= 3) {
                // Use H2 Full-Text Search for better performance and features
                List<Long> thesisIds = FullTextSearchService.searchThesisIds(searchKeyword);
                List<Long> studentIds = FullTextSearchService.searchStudentIds(searchKeyword);
                
                if (!thesisIds.isEmpty() && !studentIds.isEmpty()) {
                    hql.append(" AND (t.id IN ?").append(parameters.size() + 1).append(" OR s.id IN ?").append(parameters.size() + 2).append(")");
                    parameters.add(thesisIds);
                    parameters.add(studentIds);
                } else if (!thesisIds.isEmpty()) {
                    hql.append(" AND t.id IN ?").append(parameters.size() + 1);
                    parameters.add(thesisIds);
                } else if (!studentIds.isEmpty()) {
                    hql.append(" AND s.id IN ?").append(parameters.size() + 1);
                    parameters.add(studentIds);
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
            System.err.println("Error fetching paginated thesis records: " + e.getMessage());
            e.printStackTrace();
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
            StringBuilder hql = new StringBuilder("SELECT COUNT(DISTINCT t) FROM Thesis t LEFT JOIN t.student s WHERE 1=1");
            List<Object> parameters = new ArrayList<>();
            
            // Add Full-Text Search condition if keyword provided
            if (searchKeyword != null && !searchKeyword.trim().isEmpty() && searchKeyword.trim().length() >= 3) {
                // Use H2 Full-Text Search for better performance
                List<Long> thesisIds = FullTextSearchService.searchThesisIds(searchKeyword);
                List<Long> studentIds = FullTextSearchService.searchStudentIds(searchKeyword);
                
                if (!thesisIds.isEmpty() && !studentIds.isEmpty()) {
                    hql.append(" AND (t.id IN ?").append(parameters.size() + 1).append(" OR s.id IN ?").append(parameters.size() + 2).append(")");
                    parameters.add(thesisIds);
                    parameters.add(studentIds);
                } else if (!thesisIds.isEmpty()) {
                    hql.append(" AND t.id IN ?").append(parameters.size() + 1);
                    parameters.add(thesisIds);
                } else if (!studentIds.isEmpty()) {
                    hql.append(" AND s.id IN ?").append(parameters.size() + 1);
                    parameters.add(studentIds);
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
            System.err.println("Error counting thesis records: " + e.getMessage());
            e.printStackTrace();
            return 0;
        }
    }
    
    /**
     * Add filter conditions to HQL query
     */
    private void addFilterConditions(StringBuilder hql, List<Object> parameters, FilterCriteria filters) {
        // Student ID range
        if (filters.getStudentIdFrom() != null && !filters.getStudentIdFrom().trim().isEmpty()) {
            hql.append(" AND s.studentId >= ?").append(parameters.size() + 1);
            parameters.add(filters.getStudentIdFrom());
        }
        if (filters.getStudentIdTo() != null && !filters.getStudentIdTo().trim().isEmpty()) {
            hql.append(" AND s.studentId <= ?").append(parameters.size() + 1);
            parameters.add(filters.getStudentIdTo());
        }
        
        // Student name (LIKE)
        if (filters.getStudentName() != null && !filters.getStudentName().trim().isEmpty()) {
            hql.append(" AND (LOWER(s.name) LIKE LOWER(?").append(parameters.size() + 1).append(")")
               .append(" OR LOWER(s.surname) LIKE LOWER(?").append(parameters.size() + 2).append("))");
            parameters.add("%" + filters.getStudentName() + "%");
            parameters.add("%" + filters.getStudentName() + "%");
        }
        
        // Student email (LIKE)
        if (filters.getStudentEmail() != null && !filters.getStudentEmail().trim().isEmpty()) {
            hql.append(" AND LOWER(s.uniEmail) LIKE LOWER(?").append(parameters.size() + 1).append(")");
            parameters.add("%" + filters.getStudentEmail() + "%");
        }
        
        // Degree (LIKE)
        if (filters.getDegree() != null && !filters.getDegree().trim().isEmpty()) {
            hql.append(" AND LOWER(s.degree) LIKE LOWER(?").append(parameters.size() + 1).append(")");
            parameters.add("%" + filters.getDegree() + "%");
        }
        
        // Field of Study (LIKE)
        if (filters.getFieldOfStudy() != null && !filters.getFieldOfStudy().trim().isEmpty()) {
            hql.append(" AND LOWER(s.fieldOfStudy) LIKE LOWER(?").append(parameters.size() + 1).append(")");
            parameters.add("%" + filters.getFieldOfStudy() + "%");
        }
        
        // Exam Regulations (LIKE)
        if (filters.getExamRegulations() != null && !filters.getExamRegulations().trim().isEmpty()) {
            hql.append(" AND LOWER(s.examinationRegulations) LIKE LOWER(?").append(parameters.size() + 1).append(")");
            parameters.add("%" + filters.getExamRegulations() + "%");
        }
        
        // Title (LIKE)
        if (filters.getTitle() != null && !filters.getTitle().trim().isEmpty()) {
            hql.append(" AND LOWER(t.title) LIKE LOWER(?").append(parameters.size() + 1).append(")");
            parameters.add("%" + filters.getTitle() + "%");
        }
        
        // Examiner (LIKE)
        if (filters.getExaminer() != null && !filters.getExaminer().trim().isEmpty()) {
            hql.append(" AND LOWER(t.examiner) LIKE LOWER(?").append(parameters.size() + 1).append(")");
            parameters.add("%" + filters.getExaminer() + "%");
        }
        
        // Reviewer (LIKE)
        if (filters.getReviewer() != null && !filters.getReviewer().trim().isEmpty()) {
            hql.append(" AND LOWER(t.reviewer) LIKE LOWER(?").append(parameters.size() + 1).append(")");
            parameters.add("%" + filters.getReviewer() + "%");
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
        if (filters.getPreferredLang() != null && !filters.getPreferredLang().trim().isEmpty()) {
            hql.append(" AND LOWER(t.preferredLang) LIKE LOWER(?").append(parameters.size() + 1).append(")");
            parameters.add("%" + filters.getPreferredLang() + "%");
        }
        
        // Comment (LIKE) - Handle NULL values properly
        if (filters.getComment() != null && !filters.getComment().trim().isEmpty()) {
            hql.append(" AND t.comment IS NOT NULL AND LOWER(t.comment) LIKE LOWER(?").append(parameters.size() + 1).append(")");
            parameters.add("%" + filters.getComment() + "%");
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
    }

    /**
     * Map UI field names to entity field paths
     */
    private String mapSortField(String uiField) {
        return switch (uiField) {
            case "studentId" -> "s.studentId";
            case "studentName" -> "s.surname";
            case "studentEmail" -> "s.uniEmail";
            case "degree" -> "s.degree";
            case "fieldOfStudy" -> "s.fieldOfStudy";
            case "examRegulations" -> "s.examinationRegulations";
            case "title" -> "t.title";
            case "examiner" -> "t.examiner";
            case "reviewer" -> "t.reviewer";
            case "startDate" -> "t.startDate";
            case "endDate" -> "t.endDate";
            case "submittedDate" -> "t.submittedDate";
            case "preferredLang" -> "t.preferredLang";
            case "alumniPart" -> "t.alumniParticipation";
            case "requirementMet" -> "t.requirementMet";
            case "comment" -> "t.comment";
            default -> "t.id"; // Default sort by ID
        };
    }
    
    /**
     * Get theses that need registration email (email not yet sent)
     * Optimized query for EmailSchedulerService
     */
    public List<Thesis> getThesesNeedingRegistrationEmail() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            String hql = "FROM Thesis t LEFT JOIN FETCH t.student " +
                        "WHERE t.registrationEmailSent = false";
            return session.createQuery(hql, Thesis.class)
                    .setReadOnly(true)
                    .getResultList();
        } catch (Exception e) {
            System.err.println("Error fetching theses needing registration email: " + e.getMessage());
            return List.of();
        }
    }
    
    /**
     * Get theses that need deadline reminder email
     * Optimized query for EmailSchedulerService
     */
    public List<Thesis> getThesesNeedingDeadlineEmail(LocalDate checkDate) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            String hql = "FROM Thesis t LEFT JOIN FETCH t.student " +
                        "WHERE t.submittedDate IS NULL " +
                        "AND t.endDate = :checkDate " +
                        "AND t.deadlineEmailSent = false";
            return session.createQuery(hql, Thesis.class)
                    .setParameter("checkDate", checkDate)
                    .setReadOnly(true)
                    .getResultList();
        } catch (Exception e) {
            System.err.println("Error fetching theses needing deadline email: " + e.getMessage());
            return List.of();
        }
    }
    
    /**
     * Get theses that need submission confirmation email
     * Optimized query for EmailSchedulerService
     */
    public List<Thesis> getThesesNeedingSubmissionEmail() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            String hql = "FROM Thesis t LEFT JOIN FETCH t.student " +
                        "WHERE t.submittedDate IS NOT NULL " +
                        "AND t.submissionEmailSent = false";
            return session.createQuery(hql, Thesis.class)
                    .setReadOnly(true)
                    .getResultList();
        } catch (Exception e) {
            System.err.println("Error fetching theses needing submission email: " + e.getMessage());
            return List.of();
        }
    }
    
    /**
     * Get dashboard statistics without loading all entities
     * Returns [completed, inProgress, inReview]
     */
    public long[] getDashboardStats() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            String hql = """
                SELECT 
                    COUNT(CASE WHEN t.submittedDate IS NOT NULL THEN 1 END),
                    COUNT(CASE WHEN t.submittedDate IS NULL AND t.endDate IS NULL THEN 1 END),
                    COUNT(CASE WHEN t.endDate IS NOT NULL AND t.submittedDate IS NULL THEN 1 END)
                FROM Thesis t
            """;
            
            Object[] result = session.createQuery(hql, Object[].class).getSingleResult();
            return new long[] {
                ((Number) result[0]).longValue(),
                ((Number) result[1]).longValue(),
                ((Number) result[2]).longValue()
            };
        } catch (Exception e) {
            System.err.println("Error getting dashboard stats: " + e.getMessage());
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
            
            String hql = """
                FROM Thesis t 
                LEFT JOIN FETCH t.student
                WHERE t.endDate IS NOT NULL 
                  AND t.submittedDate IS NULL
                  AND t.endDate >= :today
                  AND t.endDate <= :endDate
                ORDER BY t.endDate ASC
            """;
            
            return session.createQuery(hql, Thesis.class)
                    .setParameter("today", today)
                    .setParameter("endDate", endDate)
                    .setReadOnly(true)
                    .getResultList();
        } catch (Exception e) {
            System.err.println("Error getting upcoming deadlines: " + e.getMessage());
            return List.of();
        }
    }
    
    public List<Thesis> getOverdueTheses() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            LocalDate today = LocalDate.now();
            
            String hql = """
                FROM Thesis t 
                LEFT JOIN FETCH t.student
                WHERE t.endDate IS NOT NULL 
                  AND t.submittedDate IS NULL
                  AND t.endDate < :today
                ORDER BY t.endDate ASC
            """;
            
            return session.createQuery(hql, Thesis.class)
                    .setParameter("today", today)
                    .setReadOnly(true)
                    .getResultList();
        } catch (Exception e) {
            System.err.println("Error getting overdue theses: " + e.getMessage());
            return List.of();
        }
    }
    
    /**
     * Bulk update registration email status for multiple thesis records
     */
    public void bulkUpdateRegistrationEmailSent(List<Thesis> theses, boolean sent) {
        Transaction transaction = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            transaction = session.beginTransaction();
            
            for (Thesis thesis : theses) {
                Thesis managedThesis = session.merge(thesis);
                managedThesis.setRegistrationEmailSent(sent);
            }
            
            transaction.commit();
            System.out.println("Bulk updated registration email status for " + theses.size() + " thesis records");
        } catch (Exception e) {
            if (transaction != null) {
                transaction.rollback();
            }
            System.err.println("Error bulk updating registration email status: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    /**
     * Bulk update submission email status for multiple thesis records
     */
    public void bulkUpdateSubmissionEmailSent(List<Thesis> theses, boolean sent) {
        Transaction transaction = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            transaction = session.beginTransaction();
            
            for (Thesis thesis : theses) {
                Thesis managedThesis = session.merge(thesis);
                managedThesis.setSubmissionEmailSent(sent);
            }
            
            transaction.commit();
            System.out.println("Bulk updated submission email status for " + theses.size() + " thesis records");
        } catch (Exception e) {
            if (transaction != null) {
                transaction.rollback();
            }
            System.err.println("Error bulk updating submission email status: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    /**
     * Bulk update deadline email status for multiple thesis records
     */
    public void bulkUpdateDeadlineEmailSent(List<Thesis> theses, boolean sent) {
        Transaction transaction = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            transaction = session.beginTransaction();
            
            for (Thesis thesis : theses) {
                Thesis managedThesis = session.merge(thesis);
                managedThesis.setDeadlineEmailSent(sent);
            }
            
            transaction.commit();
            System.out.println("Bulk updated deadline email status for " + theses.size() + " thesis records");
        } catch (Exception e) {
            if (transaction != null) {
                transaction.rollback();
            }
            System.err.println("Error bulk updating deadline email status: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    /**
     * Get all thesis records filtered by update date range
     * Optimized for CSV export - filters in database instead of in-memory
     */
    public List<Thesis> getAllByDateRange(java.time.Instant fromDate, java.time.Instant toDate) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            // Build query with date filtering
            String hql = "FROM Thesis t LEFT JOIN FETCH t.student s " +
                        "WHERE (t.updatedAt >= :fromDate AND t.updatedAt <= :toDate) " +
                        "OR (s.updatedAt >= :fromDate AND s.updatedAt <= :toDate)";
            
            Query<Thesis> query = session.createQuery(hql, Thesis.class);
            query.setParameter("fromDate", fromDate);
            query.setParameter("toDate", toDate);
            query.setReadOnly(true);
            
            return query.getResultList();
        } catch (Exception e) {
            System.err.println("Error fetching thesis records by date range: " + e.getMessage());
            e.printStackTrace();
            return List.of();
        }
    }
}
