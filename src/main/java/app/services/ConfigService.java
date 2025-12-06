package app.services;

import app.entities.Config;
import app.config.HibernateUtil;
import org.hibernate.Session;
import org.hibernate.Transaction;
import org.hibernate.query.Query;

import java.util.List;

public class ConfigService {

    public List<Config> getAll() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Query<Config> query = session.createQuery("FROM Config", Config.class);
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
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Query<Config> query = session.createQuery(
                "FROM Config WHERE category = :category AND key = :key", Config.class);
            query.setParameter("category", category);
            query.setParameter("key", key);
            return query.uniqueResult();
        } catch (Exception e) {
            System.err.println("Error finding config by key: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }

    public List<Config> findByCategory(String category) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Query<Config> query = session.createQuery(
                "FROM Config WHERE category = :category", Config.class);
            query.setParameter("category", category);
            return query.getResultList();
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
        } catch (Exception e) {
            if (transaction != null) {
                transaction.rollback();
            }
            System.err.println("Error deleting config: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public String getValue(String category, String key, String defaultValue) {
        Config config = findByKey(category, key);
        return config != null ? config.getValue() : defaultValue;
    }

    public void setValue(String category, String key, String value, String type) {
        Config config = findByKey(category, key);
        if (config == null) {
            config = new Config(category, key, value, type);
        } else {
            config.setValue(value);
        }
        save(config);
    }
}
