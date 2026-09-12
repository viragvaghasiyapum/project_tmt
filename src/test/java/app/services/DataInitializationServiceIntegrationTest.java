package app.services;

import app.config.HibernateUtil;
import app.entities.AppUser;
import app.support.DatabaseIntegrationTest;
import org.hibernate.Session;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class DataInitializationServiceIntegrationTest extends DatabaseIntegrationTest {

    @Test
    void initializeDefaultData_ensuresAdminUserExists() {
        new DataInitializationService().initializeDefaultData();

        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            AppUser admin = session.createQuery(
                "FROM AppUser WHERE username = :username", AppUser.class)
                .setParameter("username", "admin")
                .uniqueResult();

            assertThat(admin).isNotNull();
            assertThat(admin.getRole()).isEqualTo("ADMIN");
        }
    }

    @Test
    void initializeDefaultDataIfFreshInstall_runsWhenNoThesesPresent() {
        DataInitializationService service = new DataInitializationService();

        assertThat(service.isDatabaseEmpty()).isTrue();
        assertThat(service.initializeDefaultDataIfFreshInstall()).isTrue();
    }

    @Test
    void initializeDefaultSettings_persistsGeneralConfig() {
        DataInitializationService service = new DataInitializationService();
        service.initializeDefaultSettings();

        ConfigService configService = new ConfigService();
        assertThat(configService.getValue("general", "language", "")).isNotBlank();
    }

    @Test
    void ensureCurrentDropdownDefaults_addsRegulationsAndPreservesCustomValues() {
        ConfigService configService = new ConfigService();
        String customRegulation = "QR Test Regulation";
        configService.addDropdownValue("examination_regulations", customRegulation);

        new DataInitializationService().ensureCurrentDropdownDefaults();

        assertThat(configService.getDropdownValues("examination_regulations"))
            .contains("Summer 2018", "Winter 2023/24", "Other", customRegulation);
    }
}
