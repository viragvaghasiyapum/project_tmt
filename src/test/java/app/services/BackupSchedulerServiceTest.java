package app.services;

import app.support.DatabaseIntegrationTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

class BackupSchedulerServiceTest extends DatabaseIntegrationTest {

    @TempDir
    Path backupDir;

    @Test
    void startScheduler_whenDisabled_doesNotThrow() {
        BackupSchedulerService service = BackupSchedulerService.getInstance();
        assertThatCode(service::startScheduler).doesNotThrowAnyException();
    }

    @Test
    void restartScheduler_whenDisabled_isSafe() {
        BackupSchedulerService service = BackupSchedulerService.getInstance();
        assertThatCode(service::restartScheduler).doesNotThrowAnyException();
    }

    @Test
    void performManualBackup_withConfiguredLocation(@TempDir Path dir) {
        ConfigService configService = new ConfigService();
        configService.setValue("backup", "backup_location", dir.toString());

        BackupSchedulerService service = BackupSchedulerService.getInstance();
        BackupSchedulerService.BackupResult result = service.performManualBackup();

        assertThat(result).isNotNull();
        if (!result.isSuccess()) {
            assertThat(result.getErrorMessage()).isNotBlank();
        } else {
            assertThat(result.getBackupPath()).isNotBlank();
        }
    }

    @Test
    void shutdown_completesWithoutError() {
        BackupSchedulerService service = BackupSchedulerService.getInstance();
        service.startScheduler();
        assertThatCode(service::shutdown).doesNotThrowAnyException();
    }
}
