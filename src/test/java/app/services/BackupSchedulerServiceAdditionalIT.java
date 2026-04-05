package app.services;

import app.integration.IntegrationTestBase;
import javafx.application.Platform;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalTime;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class BackupSchedulerServiceAdditionalIT extends IntegrationTestBase {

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
    void parse_time_period_and_initial_delay_internal_paths_work() throws Exception {
        BackupSchedulerService service = BackupSchedulerService.getInstance();

        Method parseTime = BackupSchedulerService.class.getDeclaredMethod("parseTime", String.class);
        parseTime.setAccessible(true);
        assertEquals(LocalTime.of(9, 30), parseTime.invoke(service, "09:30"));
        assertEquals(LocalTime.of(2, 0), parseTime.invoke(service, "invalid"));

        Method calculatePeriod = BackupSchedulerService.class.getDeclaredMethod("calculatePeriod", String.class);
        calculatePeriod.setAccessible(true);
        assertEquals(24L * 60 * 60, calculatePeriod.invoke(service, "Daily"));
        assertEquals(7L * 24 * 60 * 60, calculatePeriod.invoke(service, "Weekly"));
        assertEquals(30L * 24 * 60 * 60, calculatePeriod.invoke(service, "Monthly"));
        assertEquals(24L * 60 * 60, calculatePeriod.invoke(service, "Other"));

        Method calculateInitialDelay = BackupSchedulerService.class.getDeclaredMethod("calculateInitialDelay", String.class, String.class);
        calculateInitialDelay.setAccessible(true);
        long delayDaily = (Long) calculateInitialDelay.invoke(service, "Daily", "02:00");
        long delayWeekly = (Long) calculateInitialDelay.invoke(service, "Weekly", "02:00");
        long delayMonthly = (Long) calculateInitialDelay.invoke(service, "Monthly", "02:00");
        long delayOther = (Long) calculateInitialDelay.invoke(service, "Other", "02:00");

        assertTrue(delayDaily > 0);
        assertTrue(delayWeekly > 0);
        assertTrue(delayMonthly > 0);
        assertTrue(delayOther > 0);
    }

    @Test
    void perform_backup_handles_missing_location_and_invalid_retention() throws Exception {
        BackupSchedulerService service = BackupSchedulerService.getInstance();
        ConfigService config = new ConfigService();

        config.setValue("backup", "backup_location", " ");
        BackupSchedulerService.BackupResult missingLocation = service.performManualBackup();
        assertFalse(missingLocation.isSuccess());
        assertNotNull(missingLocation.getErrorMessage());

        Path backupDir = Files.createTempDirectory("tmt-backup-extra-");
        config.setValue("backup", "backup_location", backupDir.toString());
        config.setValue("backup", "backup_retention", "NaN");

        BackupSchedulerService.BackupResult invalidRetention = service.performManualBackup();
        assertFalse(invalidRetention.isSuccess());
        assertNotNull(invalidRetention.getErrorMessage());
    }
}
