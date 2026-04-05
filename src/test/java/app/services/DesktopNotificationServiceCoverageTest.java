package app.services;

import app.ui.JavaFxTestSupport;
import org.junit.jupiter.api.Test;

import java.awt.TrayIcon;
import java.lang.reflect.Method;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DesktopNotificationServiceCoverageTest extends JavaFxTestSupport {

    @Test
    void singleton_and_helper_methods_cover_core_branches() throws Exception {
        DesktopNotificationService a = DesktopNotificationService.getInstance();
        DesktopNotificationService b = DesktopNotificationService.getInstance();
        assertSame(a, b);

        Method createBrandedTitle = DesktopNotificationService.class.getDeclaredMethod("createBrandedTitle", String.class);
        createBrandedTitle.setAccessible(true);
        assertEquals("TMT - Backup", createBrandedTitle.invoke(a, "Backup"));
        assertEquals("TMT", createBrandedTitle.invoke(a, "TMT"));

        Method sanitize = DesktopNotificationService.class.getDeclaredMethod("sanitize", String.class, String.class);
        sanitize.setAccessible(true);
        assertEquals("fallback", sanitize.invoke(a, null, "fallback"));
        assertEquals("fallback", sanitize.invoke(a, "  ", "fallback"));
        assertEquals("ok", sanitize.invoke(a, " ok ", "fallback"));

        Method toLinuxUrgency = DesktopNotificationService.class.getDeclaredMethod("toLinuxUrgency", Class.forName("app.services.DesktopNotificationService$NotificationLevel"));
        toLinuxUrgency.setAccessible(true);
        Object levelError = Enum.valueOf((Class<Enum>) Class.forName("app.services.DesktopNotificationService$NotificationLevel"), "ERROR");
        Object levelWarning = Enum.valueOf((Class<Enum>) Class.forName("app.services.DesktopNotificationService$NotificationLevel"), "WARNING");
        Object levelSuccess = Enum.valueOf((Class<Enum>) Class.forName("app.services.DesktopNotificationService$NotificationLevel"), "SUCCESS");
        assertEquals("critical", toLinuxUrgency.invoke(a, levelError));
        assertEquals("normal", toLinuxUrgency.invoke(a, levelWarning));
        assertEquals("normal", toLinuxUrgency.invoke(a, levelSuccess));

        Method toLinuxSoundName = DesktopNotificationService.class.getDeclaredMethod("toLinuxSoundName", Class.forName("app.services.DesktopNotificationService$NotificationLevel"));
        toLinuxSoundName.setAccessible(true);
        assertEquals("dialog-error", toLinuxSoundName.invoke(a, levelError));
        assertEquals("dialog-warning", toLinuxSoundName.invoke(a, levelWarning));
        assertEquals("complete", toLinuxSoundName.invoke(a, levelSuccess));

        Method toMacSoundName = DesktopNotificationService.class.getDeclaredMethod("toMacSoundName", Class.forName("app.services.DesktopNotificationService$NotificationLevel"));
        toMacSoundName.setAccessible(true);
        assertEquals("Basso", toMacSoundName.invoke(a, levelError));
        assertEquals("Funk", toMacSoundName.invoke(a, levelWarning));
        assertEquals("Glass", toMacSoundName.invoke(a, levelSuccess));

        Method toWindowsIcon = DesktopNotificationService.class.getDeclaredMethod("toWindowsIcon", Class.forName("app.services.DesktopNotificationService$NotificationLevel"));
        toWindowsIcon.setAccessible(true);
        assertEquals("Error", toWindowsIcon.invoke(a, levelError));
        assertEquals("Warning", toWindowsIcon.invoke(a, levelWarning));
        assertEquals("Information", toWindowsIcon.invoke(a, levelSuccess));

        Method toWindowsSoundName = DesktopNotificationService.class.getDeclaredMethod("toWindowsSoundName", Class.forName("app.services.DesktopNotificationService$NotificationLevel"));
        toWindowsSoundName.setAccessible(true);
        assertEquals("Hand", toWindowsSoundName.invoke(a, levelError));
        assertEquals("Exclamation", toWindowsSoundName.invoke(a, levelWarning));
        assertEquals("Asterisk", toWindowsSoundName.invoke(a, levelSuccess));

        Method escapeApple = DesktopNotificationService.class.getDeclaredMethod("escapeForAppleScript", String.class);
        escapeApple.setAccessible(true);
        assertEquals("a\\\\b\\\"c", escapeApple.invoke(a, "a\\b\"c"));

        Method escapePwsh = DesktopNotificationService.class.getDeclaredMethod("escapeForPowerShell", String.class);
        escapePwsh.setAccessible(true);
        assertEquals("a''b", escapePwsh.invoke(a, "a'b"));

        Method trayType = DesktopNotificationService.class.getDeclaredMethod("toTrayMessageType", Class.forName("app.services.DesktopNotificationService$NotificationLevel"));
        trayType.setAccessible(true);
        assertEquals(TrayIcon.MessageType.ERROR, trayType.invoke(a, levelError));
        assertEquals(TrayIcon.MessageType.WARNING, trayType.invoke(a, levelWarning));
        assertEquals(TrayIcon.MessageType.INFO, trayType.invoke(a, levelSuccess));

        Method runCommand = DesktopNotificationService.class.getDeclaredMethod("runCommand", List.class);
        runCommand.setAccessible(true);
        assertEquals(false, runCommand.invoke(a, List.of("this-command-should-not-exist-tmt")));

        Method extractIcon = DesktopNotificationService.class.getDeclaredMethod("extractResourceIconToTempFile", String.class, String.class);
        extractIcon.setAccessible(true);
        assertNull(extractIcon.invoke(a, "/icons/does-not-exist.png", ".png"));
    }

    @Test
    void public_notify_methods_execute_without_throwing() {
        ConfigService config = new ConfigService();
        config.setValue("general", "notify_backup", "true");
        config.setValue("general", "notify_export_import", "true");

        DesktopNotificationService service = DesktopNotificationService.getInstance();
        assertDoesNotThrow(() -> service.notifyBackup("success", "backup done"));
        assertDoesNotThrow(() -> service.notifyBackup("warning", "backup warning"));
        assertDoesNotThrow(() -> service.notifyImportExport("Import", "failed", "details"));
        assertDoesNotThrow(() -> service.notify("Generic", "info", "hello"));
    }
}
