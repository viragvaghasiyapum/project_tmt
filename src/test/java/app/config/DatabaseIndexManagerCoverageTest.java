package app.config;

import app.integration.IntegrationTestBase;
import org.hibernate.Session;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

class DatabaseIndexManagerCoverageTest extends IntegrationTestBase {

    @Test
    void executeIndex_handles_invalid_sql_path() throws Exception {
        Method executeIndex = DatabaseIndexManager.class.getDeclaredMethod(
                "executeIndex",
                Session.class,
                String.class,
                String.class
        );
        executeIndex.setAccessible(true);

        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            assertDoesNotThrow(() -> executeIndex.invoke(
                    null,
                    session,
                    "idx_invalid",
                    "CREATE INDEX invalid sql"
            ));
        }
    }
}
