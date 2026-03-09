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
            // Use user-writable directory so the installed app can create and write the DB
            String appHome = System.getProperty("app.home", ".").replace("\\", "/");
            config.setProperty("hibernate.connection.url",
                "jdbc:h2:file:" + appHome + "/data/tmt"
                + ";DB_CLOSE_DELAY=-1;CACHE_SIZE=524288;PAGE_SIZE=8192;COMPRESS=TRUE;MV_STORE=TRUE");
            
            // Explicitly add annotated entity classes
            config.addAnnotatedClass(AppUser.class);
            config.addAnnotatedClass(Thesis.class);
            config.addAnnotatedClass(Config.class);
            
            sessionFactory = config.buildSessionFactory();
        } catch (Throwable ex) {
            System.err.println("[ERROR] Failed to initialize H2 Database: " + ex.getMessage());
            LogManager.logSystemError("Hibernate configuration error", ex);
            throw new ExceptionInInitializerError(ex);
        }
    }

    public static SessionFactory getSessionFactory() {
        return sessionFactory;
    }

    public static void shutdown() {
        if (sessionFactory != null && !sessionFactory.isClosed()) {
            sessionFactory.close();
        }
    }
}