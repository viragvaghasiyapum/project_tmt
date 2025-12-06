package app.services;

import app.entities.Thesis;
import app.entities.Student;
import app.config.HibernateUtil;
import org.hibernate.Session;
import org.hibernate.Transaction;
import org.hibernate.query.Query;

import java.util.List;

public class ThesisService {
    
    public List<Thesis> getAll() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            // Use HQL with proper join fetch to avoid lazy loading issues
            return session.createQuery(
                "FROM Thesis t LEFT JOIN FETCH t.student", Thesis.class)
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
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            String hql = "FROM Thesis t WHERE " +
                        "LOWER(t.title) LIKE LOWER(:keyword) " +
                        "OR LOWER(t.examiner) LIKE LOWER(:keyword) " +
                        "OR LOWER(t.reviewer) LIKE LOWER(:keyword) " +
                        "OR LOWER(t.comment) LIKE LOWER(:keyword) " +
                        "OR LOWER(t.student.name) LIKE LOWER(:keyword) " +
                        "OR LOWER(t.student.surname) LIKE LOWER(:keyword)";
            
            Query<Thesis> query = session.createQuery(hql, Thesis.class);
            query.setParameter("keyword", "%" + keyword + "%");
            return query.getResultList();
        } catch (Exception e) {
            System.err.println("Error searching thesis records: " + e.getMessage());
            e.printStackTrace();
            return List.of();
        }
    }

    public List<Thesis> findByExaminer(String examiner) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Query<Thesis> query = session.createQuery(
                "FROM Thesis WHERE examiner = :examiner", Thesis.class);
            query.setParameter("examiner", examiner);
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
            return query.getResultList();
        } catch (Exception e) {
            System.err.println("Error finding thesis by reviewer: " + e.getMessage());
            e.printStackTrace();
            return List.of();
        }
    }
}
