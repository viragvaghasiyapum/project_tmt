package app.services;

import app.entities.Student;
import app.config.HibernateUtil;
import org.hibernate.Session;
import org.hibernate.Transaction;
import org.hibernate.query.Query;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class StudentService {

    public List<Student> getAll() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Query<Student> query = session.createQuery("FROM Student", Student.class);
            query.setReadOnly(true);
            return query.getResultList();
        } catch (Exception e) {
            System.err.println("Error fetching students: " + e.getMessage());
            e.printStackTrace();
            return List.of();
        }
    }

    public Student findById(Long id) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.get(Student.class, id);
        } catch (Exception e) {
            System.err.println("Error finding student: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }

    public Student findByUniEmail(String uniEmail) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Query<Student> query = session.createQuery(
                "FROM Student WHERE uniEmail = :email", Student.class);
            query.setParameter("email", uniEmail);
            query.setReadOnly(true);
            return query.uniqueResult();
        } catch (Exception e) {
            System.err.println("Error finding student by email: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }

    public Student findByStudentId(String studentId) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Query<Student> query = session.createQuery(
                "FROM Student WHERE studentId = :studentId", Student.class);
            query.setParameter("studentId", studentId);
            query.setReadOnly(true);
            return query.uniqueResult();
        } catch (Exception e) {
            System.err.println("Error finding student by student ID: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }

    public void save(Student student) {
        Transaction transaction = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            transaction = session.beginTransaction();
            session.merge(student);
            transaction.commit();
        } catch (Exception e) {
            if (transaction != null) {
                transaction.rollback();
            }
            System.err.println("Error saving student: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public void delete(Student student) {
        Transaction transaction = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            transaction = session.beginTransaction();
            session.remove(session.contains(student) ? student : session.merge(student));
            transaction.commit();
        } catch (Exception e) {
            if (transaction != null) {
                transaction.rollback();
            }
            System.err.println("Error deleting student: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public List<Student> searchByKeyword(String keyword) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            String hql = "FROM Student WHERE " +
                        "LOWER(name) LIKE LOWER(:keyword) " +
                        "OR LOWER(surname) LIKE LOWER(:keyword) " +
                        "OR LOWER(uniEmail) LIKE LOWER(:keyword) " +
                        "OR LOWER(privateEmail) LIKE LOWER(:keyword)";
            
            Query<Student> query = session.createQuery(hql, Student.class);
            query.setParameter("keyword", "%" + keyword + "%");
            query.setReadOnly(true);
            return query.getResultList();
        } catch (Exception e) {
            System.err.println("Error searching students: " + e.getMessage());
            e.printStackTrace();
            return List.of();
        }
    }

    /**
     * Get paginated students with H2 Full-Text Search support
     * 
     * @param offset Starting offset (page * limit)
     * @param limit Number of records per page
     * @param searchKeyword Optional search keyword (uses H2 Full-Text Search if provided)
     * @param sortField Field to sort by (UI field name)
     * @param sortAscending Sort direction
     * @return List of students for the current page
     */
    public List<Student> getPage(int offset, int limit, String searchKeyword, String sortField, boolean sortAscending) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            StringBuilder hql = new StringBuilder("FROM Student s WHERE 1=1");
            Map<String, Object> parameters = new HashMap<>();
            
            // H2 Full-Text Search
            if (searchKeyword != null && !searchKeyword.trim().isEmpty() && searchKeyword.trim().length() >= 3) {
                List<Long> studentIds = FullTextSearchService.searchStudentIds(searchKeyword);
                
                if (studentIds.isEmpty()) {
                    return List.of(); // No results from FT search
                }
                
                hql.append(" AND s.id IN (:studentIds)");
                parameters.put("studentIds", studentIds);
            }
            
            // Add sorting
            String entityField = mapSortField(sortField);
            hql.append(" ORDER BY ").append(entityField).append(sortAscending ? " ASC" : " DESC");
            
            Query<Student> query = session.createQuery(hql.toString(), Student.class);
            
            // Set parameters
            for (Map.Entry<String, Object> entry : parameters.entrySet()) {
                query.setParameter(entry.getKey(), entry.getValue());
            }
            
            // Apply pagination
            query.setFirstResult(offset);
            query.setMaxResults(limit);
            query.setReadOnly(true);
            
            return query.getResultList();
            
        } catch (Exception e) {
            System.err.println("Error fetching student page: " + e.getMessage());
            e.printStackTrace();
            return List.of();
        }
    }

    /**
     * Count total students matching search criteria
     * 
     * @param searchKeyword Optional search keyword
     * @return Total count of matching students
     */
    public long count(String searchKeyword) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            
            // H2 Full-Text Search
            if (searchKeyword != null && !searchKeyword.trim().isEmpty() && searchKeyword.trim().length() >= 3) {
                List<Long> studentIds = FullTextSearchService.searchStudentIds(searchKeyword);
                
                if (studentIds.isEmpty()) {
                    return 0;
                }
                
                String hql = "SELECT COUNT(s.id) FROM Student s WHERE s.id IN (:studentIds)";
                Query<Long> query = session.createQuery(hql, Long.class);
                query.setParameter("studentIds", studentIds);
                return query.getSingleResult();
            }
            
            // Count all
            String hql = "SELECT COUNT(s.id) FROM Student s";
            Query<Long> query = session.createQuery(hql, Long.class);
            return query.getSingleResult();
            
        } catch (Exception e) {
            System.err.println("Error counting students: " + e.getMessage());
            e.printStackTrace();
            return 0;
        }
    }

    /**
     * Map UI field names to entity field paths
     */
    private String mapSortField(String uiField) {
        if (uiField == null || uiField.isEmpty()) {
            return "s.id";
        }
        
        return switch (uiField) {
            case "Student ID" -> "s.studentId";
            case "Name" -> "s.name";
            case "Surname" -> "s.surname";
            case "Uni Email" -> "s.uniEmail";
            case "Private Email" -> "s.privateEmail";
            case "Phone" -> "s.phone";
            case "Date of Birth" -> "s.dateOfBirth";
            case "Birth Place" -> "s.birthPlace";
            case "Degree" -> "s.degree";
            case "Field of Study" -> "s.fieldOfStudy";
            case "Exam Regulations" -> "s.examinationRegulations";
            default -> "s.id";
        };
    }
}
