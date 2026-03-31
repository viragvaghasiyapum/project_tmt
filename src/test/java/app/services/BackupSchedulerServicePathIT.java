package app.services;

import app.integration.IntegrationTestBase;
import javafx.application.Platform;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.Executors;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class BackupSchedulerServicePathIT extends IntegrationTestBase {

    static class TestableBackupSchedulerService extends BackupSchedulerService {
        String customDbPath;

        @Override
        protected String getDatabasePath() {
            return customDbPath;
        }
    }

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
    void backup_database_file_covers_missing_and_success_paths() throws Exception {
        TestableBackupSchedulerService service = new TestableBackupSchedulerService();
        Method backupDb = BackupSchedulerService.class.getDeclaredMethod("backupDatabaseFile", Path.class, String.class);
        backupDb.setAccessible(true);

        Path backupDir = Files.createTempDirectory("tmt-bk-db-");

        service.customDbPath = backupDir.resolve("missing.mv.db").toString();
        String missing = (String) backupDb.invoke(service, backupDir, "X1");
        assertTrue(missing.contains("not found"));

        Path source = backupDir.resolve("source.mv.db");
        Files.writeString(source, "db");
        service.customDbPath = source.toString();
        String ok = (String) backupDb.invoke(service, backupDir, "X2");
        assertTrue(ok.contains("tmt_db_X2.mv.db"));
        assertTrue(Files.exists(Path.of(ok)));
    }

    @Test
    void shutdown_is_idempotent_and_covers_multiple_invocations() {
        TestableBackupSchedulerService service = new TestableBackupSchedulerService();
        assertDoesNotThrow(service::shutdown);
        assertDoesNotThrow(service::shutdown);
    }

    @Test
    void scheduled_backup_success_path_and_interrupted_shutdown_are_covered() throws Exception {
        TestableBackupSchedulerService service = new TestableBackupSchedulerService();
        ConfigService config = new ConfigService();

        Path backupDir = Files.createTempDirectory("tmt-bk-scheduled-ok-");
        Path db = backupDir.resolve("custom.mv.db");
        Files.writeString(db, "db-content");
        service.customDbPath = db.toString();

        config.setValue("backup", "backup_location", backupDir.toString());
        config.setValue("backup", "backup_retention", "30");
        config.setValue("email_and_templates", "email_notifications", "false");
        config.setValue("general", "notify_backup", "false");

        Method scheduled = BackupSchedulerService.class.getDeclaredMethod("performScheduledBackup");
        scheduled.setAccessible(true);
        assertDoesNotThrow(() -> scheduled.invoke(service));

        config.setValue("backup", "backup_location", " ");
        assertDoesNotThrow(() -> scheduled.invoke(service));

        Thread.currentThread().interrupt();
        assertDoesNotThrow(service::shutdown);
        Thread.interrupted();
    }

    @Test
    void clean_old_backups_ioexception_and_shutdown_timeout_paths_are_covered() throws Exception {
        TestableBackupSchedulerService service = new TestableBackupSchedulerService();

        Method clean = BackupSchedulerService.class.getDeclaredMethod("cleanOldBackups", Path.class);
        clean.setAccessible(true);
        Path missingDir = Path.of("build", "definitely-missing-backup-dir");
        assertDoesNotThrow(() -> clean.invoke(service, missingDir));

        var busyScheduler = Executors.newSingleThreadScheduledExecutor();
        busyScheduler.submit(() -> {
            try {
                Thread.sleep(10000);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
        });

        var schedulerField = BackupSchedulerService.class.getDeclaredField("scheduler");
        schedulerField.setAccessible(true);
        schedulerField.set(service, busyScheduler);

        assertDoesNotThrow(service::shutdown);
    }
}
