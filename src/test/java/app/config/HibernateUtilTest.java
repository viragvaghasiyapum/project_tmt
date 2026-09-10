package app.config;

import org.hibernate.SessionFactory;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class HibernateUtilTest {

    @Test
    void getSessionFactory_isNotNullInTestMode() {
        SessionFactory factory = HibernateUtil.getSessionFactory();

        assertThat(factory).isNotNull();
        assertThat(factory.isClosed()).isFalse();
    }
}
