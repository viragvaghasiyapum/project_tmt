package app.services;

import app.support.JavaFxTestSupport;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

class DesktopNotificationServiceTest {

    @BeforeAll
    static void initFx() {
        JavaFxTestSupport.initToolkit();
    }

    @Test
    void getInstance_onFxThread_returnsSingleton() {
        JavaFxTestSupport.runOnFxThread(() -> {
            DesktopNotificationService first = DesktopNotificationService.getInstance();
            DesktopNotificationService second = DesktopNotificationService.getInstance();

            assertThat(first).isNotNull();
            assertThat(second).isSameAs(first);
        });
    }

    @Test
    void notifyBackup_coversStatusBranches() {
        JavaFxTestSupport.runOnFxThread(() -> {
            DesktopNotificationService service = DesktopNotificationService.getInstance();
            assertThatCode(() -> {
                service.notifyBackup("successful", "ok");
                service.notifyBackup("failed", "failed");
                service.notifyBackup("warning", "warn");
                service.notifyBackup("unknown", "info");
            }).doesNotThrowAnyException();
        });
    }

    @Test
    void notifyImportExport_coversStatusBranches() {
        JavaFxTestSupport.runOnFxThread(() -> {
            DesktopNotificationService service = DesktopNotificationService.getInstance();
            assertThatCode(() -> {
                service.notifyImportExport("Import", "success", "done");
                service.notifyImportExport("Export", "failed", "error");
                service.notifyImportExport("Import", "warning", "warn");
                service.notifyImportExport("Export", "info", "info");
            }).doesNotThrowAnyException();
        });
    }

    @Test
    void notify_generalPurposeNotification() {
        JavaFxTestSupport.runOnFxThread(() -> {
            DesktopNotificationService service = DesktopNotificationService.getInstance();
            assertThatCode(() -> service.notify("Title", "success", "Body"))
                .doesNotThrowAnyException();
        });
    }
}
