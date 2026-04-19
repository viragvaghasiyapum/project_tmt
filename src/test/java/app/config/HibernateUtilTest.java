package app.config;

import org.hibernate.Session;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HibernateUtilTest {

    @BeforeAll
    static void configureInMemoryDb() {
        System.setProperty("hibernate.connection.url", "jdbc:h2:mem:tmt_hibernate_test;DB_CLOSE_DELAY=-1");
        System.setProperty("hibernate.hbm2ddl.auto", "create-drop");
    }

    @Test
    void sessionFactory_and_session_opening_work() {
        assertNotNull(HibernateUtil.getSessionFactory());

        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            assertNotNull(session);
            assertTrue(session.isOpen());
        }
    }
}
