package app.services;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DesktopNotificationServiceTest {

    static class FakeConfigService extends ConfigService {
        private final Map<String, String> values = new HashMap<>();

        void put(String category, String key, String value) {
            values.put(category + ":" + key, value);
        }

        @Override
        public String getValue(String category, String key, String defaultValue) {
            return values.getOrDefault(category + ":" + key, defaultValue);
        }
    }

    static class RecordingNotificationService extends DesktopNotificationService {
        String lastType = "none";

        RecordingNotificationService(ConfigService configService) {
            super(configService);
        }

        @Override
        protected void showSuccessNotification(String title, String message) {
            lastType = "success";
        }

        @Override
        protected void showErrorNotification(String title, String message) {
            lastType = "error";
        }

        @Override
        protected void showWarningNotification(String title, String message) {
            lastType = "warning";
        }

        @Override
        protected void showInfoNotification(String title, String message) {
            lastType = "info";
        }
    }

    @Test
    void notify_methods_route_to_expected_notification_types() {
        FakeConfigService config = new FakeConfigService();
        config.put("general", "notify_email_activity", "true");
        config.put("general", "notify_backup", "true");
        config.put("general", "notify_export_import", "true");

        RecordingNotificationService service = new RecordingNotificationService(config);

        service.notifyEmailActivity(2, 0, "Registration");
        assertEquals("success", service.lastType);

        service.notifyEmailActivity(1, 1, "Registration");
        assertEquals("warning", service.lastType);

        service.notifyEmailActivity(0, 0, "Registration");
        assertEquals("info", service.lastType);

        service.notifyBackup("success", "ok");
        assertEquals("success", service.lastType);

        service.notifyBackup("failed", "bad");
        assertEquals("error", service.lastType);

        service.notifyBackup("warning", "warn");
        assertEquals("warning", service.lastType);

        service.notifyBackup("other", "msg");
        assertEquals("info", service.lastType);

        service.notifyImportExport("Import", "successful", "done");
        assertEquals("success", service.lastType);

        service.notifyImportExport("Import", "failed", "err");
        assertEquals("error", service.lastType);

        service.notifyImportExport("Import", "exception", "warn");
        assertEquals("warning", service.lastType);

        service.notifyImportExport("Import", "unknown", "i");
        assertEquals("info", service.lastType);

        service.notify("Generic", "success", "ok");
        assertEquals("success", service.lastType);

        service.notify("Generic", "failed", "x");
        assertEquals("error", service.lastType);

        service.notify("Generic", "warning", "x");
        assertEquals("warning", service.lastType);

        service.notify("Generic", "info", "x");
        assertEquals("info", service.lastType);
    }
}
