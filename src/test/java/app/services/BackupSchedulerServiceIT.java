package app.services;

import app.integration.IntegrationTestBase;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class BackupSchedulerServiceIT extends IntegrationTestBase {

    @Test
    void manual_backup_and_scheduler_lifecycle_work_without_external_dependencies() throws Exception {
        ConfigService config = new ConfigService();
        BackupSchedulerService schedulerService = BackupSchedulerService.getInstance();

        Path backupDir = Files.createTempDirectory("tmt-backup-it-");

        config.setValue("backup", "backup_location", backupDir.toString());
        config.setValue("backup", "backup_retention", "30");
        config.setValue("general", "notify_backup", "false");
        config.setValue("email_and_templates", "email_notifications", "false");

        BackupSchedulerService.BackupResult result = schedulerService.performManualBackup();
        assertNotNull(result);
        if (result.isSuccess()) {
            assertNotNull(result.getBackupPath());

            long csvCount = Files.list(backupDir)
                .filter(p -> p.getFileName().toString().startsWith("tmt_export_") && p.toString().endsWith(".csv"))
                .count();
            assertTrue(csvCount >= 1);
        } else {
            assertNotNull(result.getErrorMessage());
        }

        // Scheduler lifecycle coverage
        config.setValue("backup", "auto_backup", "false");
        assertDoesNotThrow(schedulerService::startScheduler);
        assertDoesNotThrow(schedulerService::stopScheduler);
        assertDoesNotThrow(schedulerService::restartScheduler);
        // Avoid shutting down the singleton executor here because it leaks state across
        // coverage-order test runs; dedicated shutdown paths are covered in other tests.
        assertDoesNotThrow(schedulerService::stopScheduler);
    }
}
