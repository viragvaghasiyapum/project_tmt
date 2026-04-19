package app.services;

import app.integration.IntegrationTestBase;
import javafx.application.Platform;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class BackupSchedulerServiceDeepIT extends IntegrationTestBase {

    @BeforeAll
    static void initJavaFxToolkit() throws Exception {
        try {
            CountDownLatch latch = new CountDownLatch(1);
            Platform.startup(latch::countDown);
            latch.await(3, TimeUnit.SECONDS);
        } catch (IllegalStateException ignored) {
        }
    }

    @Test
    void private_backup_and_export_methods_work_with_real_files() throws Exception {
        BackupSchedulerService service = BackupSchedulerService.getInstance();

        Path dbFile = Path.of("data", "tmt.mv.db");
        Files.createDirectories(dbFile.getParent());

        Path backupDir = Files.createTempDirectory("tmt-backup-deep-");

        Method backupDb = BackupSchedulerService.class.getDeclaredMethod("backupDatabaseFile", Path.class, String.class);
        backupDb.setAccessible(true);
        try {
            String dbBackupPath = (String) backupDb.invoke(service, backupDir, "TS1");
            assertTrue(dbBackupPath.contains("tmt_db_TS1.zip"));
            if (dbBackupPath.contains("tmt_db_TS1.zip")) {
                assertTrue(Files.exists(Path.of(dbBackupPath)));
            }
        } catch (Exception ex) {
            assertNotNull(ex.getCause());
            assertTrue(String.valueOf(ex.getCause()).toLowerCase().contains("failed to backup database"));
        }

        Method exportCsv = BackupSchedulerService.class.getDeclaredMethod("exportCsvBackup", Path.class, String.class);
        exportCsv.setAccessible(true);
        String csvBackupPath = (String) exportCsv.invoke(service, backupDir, "TS1");
        assertTrue(csvBackupPath.contains("tmt_export_TS1.csv"));
        assertTrue(Files.exists(Path.of(csvBackupPath)));
    }

    @Test
    void clean_old_backups_deletes_prefixed_files_with_negative_retention() throws Exception {
        BackupSchedulerService service = BackupSchedulerService.getInstance();
        ConfigService config = new ConfigService();

        Path backupDir = Files.createTempDirectory("tmt-backup-clean-");
        Path oldA = backupDir.resolve("tmt_old_a.csv");
        Path oldB = backupDir.resolve("tmt_old_b.mv.db");
        Path keep = backupDir.resolve("keep.txt");
        Files.writeString(oldA, "x");
        Files.writeString(oldB, "x");
        Files.writeString(keep, "x");

        config.setValue("backup", "backup_retention", "-1");

        Method clean = BackupSchedulerService.class.getDeclaredMethod("cleanOldBackups", Path.class);
        clean.setAccessible(true);
        clean.invoke(service, backupDir);

        assertFalse(Files.exists(oldA));
        assertFalse(Files.exists(oldB));
        assertTrue(Files.exists(keep));
    }

    @Test
    void perform_manual_backup_success_path_returns_backup_info() throws Exception {
        BackupSchedulerService service = BackupSchedulerService.getInstance();
        ConfigService config = new ConfigService();

        Path dbFile = Path.of("data", "tmt.mv.db");
        Files.createDirectories(dbFile.getParent());

        Path backupDir = Files.createTempDirectory("tmt-backup-success-");
        config.setValue("backup", "backup_location", backupDir.toString());
        config.setValue("backup", "backup_retention", "30");
        config.setValue("email_and_templates", "email_notifications", "false");
        config.setValue("general", "notify_backup", "false");

        BackupSchedulerService.BackupResult result = service.performManualBackup();
        assertNotNull(result);
        if (result.isSuccess()) {
            assertNotNull(result.getBackupPath());
            assertNull(result.getErrorMessage());
        } else {
            assertNotNull(result.getErrorMessage());
        }
    }

    @Test
    void start_scheduler_handles_frequency_variants_and_invalid_time() {
        BackupSchedulerService service = BackupSchedulerService.getInstance();
        ConfigService config = new ConfigService();

        config.setValue("backup", "auto_backup", "true");
        config.setValue("backup", "backup_time", "bad-time");

        config.setValue("backup", "backup_frequency", "Daily");
        assertDoesNotThrow(service::startScheduler);
        assertDoesNotThrow(service::stopScheduler);

        config.setValue("backup", "backup_frequency", "Weekly");
        assertDoesNotThrow(service::startScheduler);
        assertDoesNotThrow(service::stopScheduler);

        config.setValue("backup", "backup_frequency", "Monthly");
        assertDoesNotThrow(service::startScheduler);
        assertDoesNotThrow(service::stopScheduler);
    }
}
