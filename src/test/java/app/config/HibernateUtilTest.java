package app.config;

import org.hibernate.Session;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HibernateUtilTest {

    @Test
    void sessionFactory_and_session_opening_work() {
        assertNotNull(HibernateUtil.getSessionFactory());

        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            assertNotNull(session);
            assertTrue(session.isOpen());
        }
    }
}
