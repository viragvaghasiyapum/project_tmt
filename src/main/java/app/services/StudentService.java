package app.services;

import app.entities.Student;
import app.config.HibernateUtil;
import org.hibernate.Session;
import org.hibernate.Transaction;
import org.hibernate.query.Query;

import java.util.List;

public class StudentService {

    public List<Student> getAll() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Query<Student> query = session.createQuery("FROM Student", Student.class);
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
            return query.uniqueResult();
        } catch (Exception e) {
            System.err.println("Error finding student by email: " + e.getMessage());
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
            return query.getResultList();
        } catch (Exception e) {
            System.err.println("Error searching students: " + e.getMessage());
            e.printStackTrace();
            return List.of();
        }
    }
}
