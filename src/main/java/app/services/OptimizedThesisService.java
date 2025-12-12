package app.services;

import app.entities.Thesis;
import app.entities.Student;
import app.config.HibernateUtil;
import org.hibernate.Session;
import org.hibernate.Transaction;
import org.hibernate.query.Query;
import jakarta.persistence.criteria.*;

import java.util.List;
import java.util.ArrayList;
import java.time.LocalDate;

/**
 * Optimized Thesis Service with server-side pagination and efficient search
 * Designed to handle millions of records without loading all into memory
 */
public class OptimizedThesisService {
    
    /**
     * Get paginated thesis records with optional search and filters
     * 
     * @param page Page number (0-indexed)
     * @param pageSize Number of records per page
     * @param searchKeyword Optional search keyword (can be null)
     * @param filters Optional filter criteria
     * @return SearchResult containing paginated results and metadata
     */
    public SearchResult<Thesis> searchPaginated(
            int page, 
            int pageSize, 
            String searchKeyword,
            ThesisSearchFilter filters) {
        
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            CriteriaBuilder cb = session.getCriteriaBuilder();
            
            // Build query for results
            CriteriaQuery<Thesis> cq = cb.createQuery(Thesis.class);
            Root<Thesis> root = cq.from(Thesis.class);
            root.fetch("student", JoinType.LEFT); // Eager fetch to avoid N+1
            
            // Build predicates
            List<Predicate> predicates = buildPredicates(cb, root, searchKeyword, filters);
            if (!predicates.isEmpty()) {
                cq.where(cb.and(predicates.toArray(new Predicate[0])));
            }
            
            // Add ordering
            if (filters != null && filters.getSortBy() != null) {
                Path<?> sortPath = getSortPath(root, filters.getSortBy());
                cq.orderBy(filters.isDescending() ? 
                    cb.desc(sortPath) : cb.asc(sortPath));
            } else {
                cq.orderBy(cb.desc(root.get("createdAt")));
            }
            
            // Execute paginated query
            Query<Thesis> query = session.createQuery(cq);
            query.setFirstResult(page * pageSize);
            query.setMaxResults(pageSize);
            query.setReadOnly(true);
            List<Thesis> results = query.getResultList();
            
            // Get total count (optimized separate query)
            long totalCount = getSearchCount(session, cb, searchKeyword, filters);
            
            return new SearchResult<>(results, totalCount, page, pageSize);
            
        } catch (Exception e) {
            System.err.println("Error in paginated search: " + e.getMessage());
            e.printStackTrace();
            return new SearchResult<>(List.of(), 0, page, pageSize);
        }
    }
    
    /**
     * Optimized count query - doesn't fetch associations
     */
    private long getSearchCount(
            Session session, 
            CriteriaBuilder cb, 
            String searchKeyword,
            ThesisSearchFilter filters) {
        
        CriteriaQuery<Long> countQuery = cb.createQuery(Long.class);
        Root<Thesis> countRoot = countQuery.from(Thesis.class);
        countQuery.select(cb.count(countRoot));
        
        List<Predicate> predicates = buildPredicates(cb, countRoot, searchKeyword, filters);
        if (!predicates.isEmpty()) {
            countQuery.where(cb.and(predicates.toArray(new Predicate[0])));
        }
        
        return session.createQuery(countQuery).getSingleResult();
    }
    
    /**
     * Build search and filter predicates
     */
    private List<Predicate> buildPredicates(
            CriteriaBuilder cb, 
            Root<Thesis> root,
            String searchKeyword,
            ThesisSearchFilter filters) {
        
        List<Predicate> predicates = new ArrayList<>();
        
        // Search keyword across multiple fields
        // Minimum 3 characters required for search
        // Excludes: dates, language, booleans, degree, field of study
        if (searchKeyword != null && !searchKeyword.trim().isEmpty() && searchKeyword.trim().length() >= 3) {
            String keyword = searchKeyword.toLowerCase();
            String pattern = "%" + keyword + "%";
            
            Predicate searchPredicate = cb.or(
                // Thesis text fields
                cb.like(cb.lower(root.get("title")), pattern),
                cb.like(cb.lower(root.get("examiner")), pattern),
                cb.like(cb.lower(root.get("reviewer")), pattern),
                cb.like(cb.lower(root.get("comment")), pattern),
                // Student text fields
                cb.like(cb.lower(root.get("student").get("name")), pattern),
                cb.like(cb.lower(root.get("student").get("surname")), pattern),
                cb.like(cb.lower(root.get("student").get("studentId")), pattern)
            );
            predicates.add(searchPredicate);
        }
        
        // Apply additional filters
        if (filters != null) {
            if (filters.getExaminer() != null) {
                predicates.add(cb.equal(root.get("examiner"), filters.getExaminer()));
            }
            
            if (filters.getReviewer() != null) {
                predicates.add(cb.equal(root.get("reviewer"), filters.getReviewer()));
            }
            
            if (filters.getDegree() != null) {
                predicates.add(cb.equal(
                    root.get("student").get("degree"), filters.getDegree()));
            }
            
            if (filters.getFieldOfStudy() != null) {
                predicates.add(cb.equal(
                    root.get("student").get("fieldOfStudy"), filters.getFieldOfStudy()));
            }
            
            if (filters.getStartDateFrom() != null) {
                predicates.add(cb.greaterThanOrEqualTo(
                    root.get("startDate"), filters.getStartDateFrom()));
            }
            
            if (filters.getStartDateTo() != null) {
                predicates.add(cb.lessThanOrEqualTo(
                    root.get("startDate"), filters.getStartDateTo()));
            }
            
            if (filters.getRequirementMet() != null) {
                predicates.add(cb.equal(
                    root.get("requirementMet"), filters.getRequirementMet()));
            }
            
            if (filters.getAlumniParticipation() != null) {
                predicates.add(cb.equal(
                    root.get("alumniParticipation"), filters.getAlumniParticipation()));
            }
            
            if (filters.getRegistrationEmailSent() != null) {
                predicates.add(cb.equal(
                    root.get("registrationEmailSent"), filters.getRegistrationEmailSent()));
            }
            
            if (filters.getSubmissionEmailSent() != null) {
                predicates.add(cb.equal(
                    root.get("submissionEmailSent"), filters.getSubmissionEmailSent()));
            }
            
            if (filters.getDeadlineEmailSent() != null) {
                predicates.add(cb.equal(
                    root.get("deadlineEmailSent"), filters.getDeadlineEmailSent()));
            }
        }
        
        return predicates;
    }
    
    /**
     * Get sort path based on field name
     */
    private Path<?> getSortPath(Root<Thesis> root, String sortBy) {
        return switch (sortBy) {
            case "studentName" -> root.get("student").get("surname");
            case "studentId" -> root.get("student").get("studentId");
            case "degree" -> root.get("student").get("degree");
            case "fieldOfStudy" -> root.get("student").get("fieldOfStudy");
            default -> root.get(sortBy);
        };
    }
    
    // Keep existing methods for backward compatibility
    public Thesis findById(Long id) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.get(Thesis.class, id);
        } catch (Exception e) {
            System.err.println("Error finding thesis: " + e.getMessage());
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
    
    /**
     * Get unique values for filter dropdowns (optimized with DISTINCT)
     */
    public List<String> getUniqueExaminers() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery(
                "SELECT DISTINCT t.examiner FROM Thesis t ORDER BY t.examiner", 
                String.class)
                .setReadOnly(true)
                .getResultList();
        }
    }
    
    public List<String> getUniqueReviewers() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery(
                "SELECT DISTINCT t.reviewer FROM Thesis t ORDER BY t.reviewer", 
                String.class)
                .setReadOnly(true)
                .getResultList();
        }
    }
}
