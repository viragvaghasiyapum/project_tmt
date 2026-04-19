package app.integration;

import app.config.HibernateUtil;
import app.services.BackupSchedulerService;
import app.services.ConfigService;
import org.hibernate.Session;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;

import java.lang.reflect.Field;

public abstract class IntegrationTestBase {

    @BeforeAll
    static void configureInMemoryDatabase() {
        System.setProperty("hibernate.connection.url", "jdbc:h2:mem:tmt_it;DB_CLOSE_DELAY=-1");
        System.setProperty("hibernate.hbm2ddl.auto", "create-drop");

        // Trigger SessionFactory initialization after properties are set.
        HibernateUtil.getSessionFactory();
    }

    @BeforeEach
    void resetDatabaseState() {
        resetBackupSchedulerSingleton();

        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            session.beginTransaction();
            deleteIfExists(session, "thesis");
            deleteIfExists(session, "users");
            deleteIfExists(session, "config");
            session.getTransaction().commit();
        }

        ConfigService.clearDropdownCache();
        ConfigService.clearSettingsCache();
    }

    private void deleteIfExists(Session session, String tableName) {
        try {
            session.createNativeQuery("DELETE FROM " + tableName).executeUpdate();
        } catch (Exception ignored) {
            // Some tests run before all tables are created; skip missing tables.
        }
    }

    private void resetBackupSchedulerSingleton() {
        try {
            Field instanceField = BackupSchedulerService.class.getDeclaredField("instance");
            instanceField.setAccessible(true);
            Object existing = instanceField.get(null);
            if (existing instanceof BackupSchedulerService service) {
                try {
                    service.stopScheduler();
                } catch (Exception ignored) {
                    // Best-effort cleanup only.
                }
            }
            instanceField.set(null, null);
        } catch (Exception ignored) {
            // Tests should still proceed if reflection is unavailable.
        }
    }
}
