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

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

class BackupSchedulerServiceScheduledIT extends IntegrationTestBase {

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
    void scheduled_backup_method_handles_success_and_failure_paths_without_throwing() throws Exception {
        BackupSchedulerService service = BackupSchedulerService.getInstance();
        ConfigService config = new ConfigService();

        Method scheduled = BackupSchedulerService.class.getDeclaredMethod("performScheduledBackup");
        scheduled.setAccessible(true);

        config.setValue("backup", "backup_location", " ");
        assertDoesNotThrow(() -> scheduled.invoke(service));

        Path backupDir = Files.createTempDirectory("tmt-backup-scheduled-");
        config.setValue("backup", "backup_location", backupDir.toString());
        config.setValue("backup", "backup_retention", "30");
        config.setValue("email_and_templates", "email_notifications", "false");
        config.setValue("general", "notify_backup", "false");

        assertDoesNotThrow(() -> scheduled.invoke(service));
    }
}
