package app.support;

import app.config.HibernateUtil;
import app.services.DataInitializationService;
import org.hibernate.Session;
import org.hibernate.Transaction;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.TestInstance;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public abstract class DatabaseIntegrationTest {

    @BeforeAll
    void seedReferenceData() {
        new DataInitializationService().initializeDefaultData();
    }

    @BeforeEach
    void clearThesisRecords() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Transaction transaction = session.beginTransaction();
            session.createMutationQuery("DELETE FROM Thesis").executeUpdate();
            transaction.commit();
        }
    }
}
