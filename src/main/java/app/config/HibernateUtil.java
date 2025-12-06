package app.config;

import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;
import app.entities.*;

public class HibernateUtil {

    private static final SessionFactory sessionFactory;

    static {
        try {
            Configuration config = new Configuration();
            config.configure();
            
            // Explicitly add annotated entity classes
            config.addAnnotatedClass(AppUser.class);
            config.addAnnotatedClass(Student.class);
            config.addAnnotatedClass(Thesis.class);
            config.addAnnotatedClass(Config.class);
            
            sessionFactory = config.buildSessionFactory();
        } catch (Throwable ex) {
            System.err.println("❌ Failed to initialize H2 Database: " + ex.getMessage());
            ex.printStackTrace();
            throw new ExceptionInInitializerError(ex);
        }
    }

    public static SessionFactory getSessionFactory() {
        return sessionFactory;
    }
}