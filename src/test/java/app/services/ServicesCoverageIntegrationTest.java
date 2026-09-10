package app.services;

import app.entities.AppUser;
import app.entities.Config;
import app.entities.Thesis;
import app.support.DatabaseIntegrationTest;
import app.support.TestCsvSamples;
import app.support.TestThesisFactory;
import app.utils.ThesisValidation;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ServicesCoverageIntegrationTest extends DatabaseIntegrationTest {

    private final ConfigService configService = new ConfigService();
    private final ThesisService thesisService = new ThesisService();
    private final UserService userService = new UserService();
    private final CsvImportExportService csvService = new CsvImportExportService();

    @Test
    void configService_crudAndDropdownManagement() {
        Config row = new Config("test_category", "test_key", "v1");
        configService.save(row);
        assertThat(configService.findByKey("test_category", "test_key").getValue()).isEqualTo("v1");

        configService.setValue("test_category", "test_key", "v2");
        assertThat(configService.getValue("test_category", "test_key", "")).isEqualTo("v2");

        configService.addDropdownValue("degree", "Diplom");
        configService.updateDropdownValue("degree", "Diplom", "Diploma");
        assertThat(configService.getDropdownValues("degree")).contains("Diploma");
        configService.deleteDropdownValue("degree", "Diploma");

        configService.saveSetting("ui_font_size", "LARGE");
        configService.saveSettingWithCategory("general", "notify_backup", "false");
        assertThat(configService.getSetting("ui_font_size", "")).isEqualTo("LARGE");

        configService.reloadSettingsCache();
        ConfigService.clearSettingsCache();
        ConfigService.clearDropdownCache();
        configService.warmupCache();

        // save() persists via merge(), which does not populate row's generated id,
        // so re-read the row to obtain its id before exercising findById()/delete().
        Long savedId = configService.findByKey("test_category", "test_key").getId();
        Config loaded = configService.findById(savedId);
        configService.delete(loaded);
        assertThat(configService.findByKey("test_category", "test_key")).isNull();
    }

    @Test
    void userService_passwordResetAndValidationPaths() throws Exception {
        assertThat(userService.register("reset.mail", "start", "TEMP")).isTrue();
        AppUser user = userService.getUserByUsername("reset.mail");
        userService.updateEmail(user.getId(), "reset.mail@uni-marburg.de");

        String newPassword = userService.resetPasswordAndSendEmail("reset.mail@uni-marburg.de");
        assertThat(newPassword).isNotBlank();
        assertThat(userService.authenticate("reset.mail", newPassword)).isNotNull();

        assertThatThrownBy(() -> userService.resetPasswordAndSendEmail("missing@uni-marburg.de"))
            .isInstanceOf(Exception.class);

        assertThat(userService.changePassword(user, "wrong", "nope")).isFalse();
        assertThat(userService.updateUsername(user.getId(), "admin")).isFalse();
        assertThat(userService.setRecoveryKey(user.getId(), "")).isFalse();
        assertThat(userService.resetPasswordWithRecoveryKey("reset.mail", "bad-key", "x")).isFalse();
    }

    @Test
    void csvImportExport_coversResultHelpersAndDateExport(@TempDir Path dir) throws Exception {
        Thesis thesis = TestThesisFactory.validThesis("COV99");
        ThesisValidation.sanitizeThesis(thesis);
        thesisService.saveSanitizedWithResult(thesis);

        File exportFile = dir.resolve("export.csv").toFile();
        Instant from = Instant.now().minus(1, ChronoUnit.DAYS);
        Instant to = Instant.now().plus(1, ChronoUnit.DAYS);
        csvService.exportCombinedToCSV(exportFile, from, to, pct -> assertThat(pct).isBetween(0.0, 100.0));

        CsvImportExportService.ImportResult result = new CsvImportExportService.ImportResult();
        result.addImported("ok");
        result.addUpdated("upd");
        result.addSkipped("skip");
        result.addError("err");
        result.addReported("dup");
        result.setReportFilePath("/tmp/report.txt");

        assertThat(result.getImported()).hasSize(1);
        assertThat(result.getUpdated()).hasSize(1);
        assertThat(result.getSkipped()).hasSize(1);
        assertThat(result.getErrors()).hasSize(1);
        assertThat(result.getReported()).hasSize(1);
        assertThat(result.getTotalImported()).isEqualTo(1);
        assertThat(result.getTotalUpdated()).isEqualTo(1);
        assertThat(result.getTotalSkipped()).isEqualTo(1);
        assertThat(result.getTotalErrors()).isEqualTo(1);
        assertThat(result.getTotalReported()).isEqualTo(1);
        assertThat(result.hasErrors()).isTrue();
        assertThat(result.isSuccess()).isFalse();
        assertThat(result.getReportFilePath()).isEqualTo("/tmp/report.txt");

        File badFile = dir.resolve("bad.csv").toFile();
        Files.writeString(badFile.toPath(), TestCsvSamples.headerLine() + "\nshort\n", StandardCharsets.UTF_8);
        CsvImportExportService.ImportResult bad = csvService.importCombinedFromCSV(badFile, false);
        assertThat(bad.getTotalErrors()).isGreaterThan(0);
    }

    @Test
    void backupScheduler_schedulerLifecycle(@TempDir Path dir) {
        configService.setValue("backup", "auto_backup", "true");
        configService.setValue("backup", "backup_location", dir.toString());
        configService.setValue("backup", "backup_frequency", "WEEKLY");
        configService.setValue("backup", "backup_time", "03:30");

        BackupSchedulerService service = BackupSchedulerService.getInstance();
        service.startScheduler();
        service.restartScheduler();
        service.stopScheduler();
        service.shutdown();
    }

    @Test
    void thesisService_duplicateSaveAndFindById() {
        Thesis thesis = TestThesisFactory.validThesis("DUPX");
        ThesisValidation.sanitizeThesis(thesis);
        thesisService.saveSanitizedWithResult(thesis);

        Thesis found = thesisService.findByCompositeKey(
            thesis.getStudentId(), thesis.getDegree(), thesis.getFieldOfStudy(), thesis.getSubmittedDate());
        assertThat(thesisService.findById(found.getId())).isNotNull();

        // Saving a second thesis with the same composite key must be rejected by the
        // uq_thesis_duplicate_key_norm unique constraint, so the save reports failure.
        Thesis duplicate = TestThesisFactory.validThesis("DUPX");
        ThesisValidation.sanitizeThesis(duplicate);
        assertThat(thesisService.saveSanitizedWithResult(duplicate)).isFalse();
    }
}
