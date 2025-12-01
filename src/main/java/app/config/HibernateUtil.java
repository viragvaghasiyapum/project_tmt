package app.config;

import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;

public class HibernateUtil {

    private static final SessionFactory sessionFactory;

    static {
        // Database connection disabled - using sample data only
        sessionFactory = null;
        /*
        try {
            Configuration config = new Configuration();
            config.configure();
            sessionFactory = config.buildSessionFactory();
        } catch (Throwable ex) {
            throw new ExceptionInInitializerError(ex);
        }
        */
    }

    public static SessionFactory getSessionFactory() {
        return sessionFactory;
    }
}