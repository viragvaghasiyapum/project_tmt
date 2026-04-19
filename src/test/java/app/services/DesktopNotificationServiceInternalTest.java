package app.services;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.*;

class DesktopNotificationServiceInternalTest {

    @Test
    void private_mapping_and_escape_methods_return_expected_values() throws Exception {
        DesktopNotificationService service = newService();
        Class<?> levelClass = Class.forName("app.services.DesktopNotificationService$NotificationLevel");
        Object[] levels = levelClass.getEnumConstants();

        Method createBrandedTitle = DesktopNotificationService.class.getDeclaredMethod("createBrandedTitle", String.class);
        createBrandedTitle.setAccessible(true);
        assertEquals("TMT - Hello", createBrandedTitle.invoke(service, "Hello"));
        assertEquals("TMT", createBrandedTitle.invoke(service, "TMT"));

        Method sanitize = DesktopNotificationService.class.getDeclaredMethod("sanitize", String.class, String.class);
        sanitize.setAccessible(true);
        assertEquals("fallback", sanitize.invoke(service, null, "fallback"));
        assertEquals("fallback", sanitize.invoke(service, "   ", "fallback"));
        assertEquals("x", sanitize.invoke(service, " x ", "fallback"));

        Method toLinuxUrgency = DesktopNotificationService.class.getDeclaredMethod("toLinuxUrgency", levelClass);
        toLinuxUrgency.setAccessible(true);
        Method toLinuxSoundName = DesktopNotificationService.class.getDeclaredMethod("toLinuxSoundName", levelClass);
        toLinuxSoundName.setAccessible(true);
        Method toMacSoundName = DesktopNotificationService.class.getDeclaredMethod("toMacSoundName", levelClass);
        toMacSoundName.setAccessible(true);
        Method toWindowsToastSound = DesktopNotificationService.class.getDeclaredMethod("toWindowsToastSound", levelClass);
        toWindowsToastSound.setAccessible(true);
        Method toWindowsIcon = DesktopNotificationService.class.getDeclaredMethod("toWindowsIcon", levelClass);
        toWindowsIcon.setAccessible(true);
        Method toWindowsSoundName = DesktopNotificationService.class.getDeclaredMethod("toWindowsSoundName", levelClass);
        toWindowsSoundName.setAccessible(true);

        for (Object level : levels) {
            assertNotNull(toLinuxUrgency.invoke(service, level));
            assertNotNull(toLinuxSoundName.invoke(service, level));
            assertNotNull(toMacSoundName.invoke(service, level));
            assertNotNull(toWindowsToastSound.invoke(service, level));
            assertNotNull(toWindowsIcon.invoke(service, level));
            assertNotNull(toWindowsSoundName.invoke(service, level));
        }

        Method escapeXml = DesktopNotificationService.class.getDeclaredMethod("escapeForXml", String.class);
        escapeXml.setAccessible(true);
        assertEquals("a&amp;b&lt;c&gt;&quot;d&apos;", escapeXml.invoke(service, "a&b<c>\"d'"));

        Method escapePs = DesktopNotificationService.class.getDeclaredMethod("escapeForPowerShell", String.class);
        escapePs.setAccessible(true);
        assertEquals("it''s ok", escapePs.invoke(service, "it's ok"));

        Method escapeApple = DesktopNotificationService.class.getDeclaredMethod("escapeForAppleScript", String.class);
        escapeApple.setAccessible(true);
        assertEquals("\\\\path\\\"q\\\"", escapeApple.invoke(service, "\\path\"q\""));

        Method buildXml = DesktopNotificationService.class.getDeclaredMethod("buildWindowsToastXml", String.class, String.class, String.class, String.class);
        buildXml.setAccessible(true);
        String xml = (String) buildXml.invoke(service, "Title", "Msg", "sound", "file:///icon.ico");
        assertTrue(xml.contains("ToastGeneric"));
        assertTrue(xml.contains("file:///icon.ico"));

        Method toTrayType = DesktopNotificationService.class.getDeclaredMethod("toTrayMessageType", levelClass);
        toTrayType.setAccessible(true);
        for (Object level : levels) {
            assertNotNull(toTrayType.invoke(service, level));
        }
    }

    @Test
    void os_routing_and_command_helpers_cover_false_and_success_paths() throws Exception {
        DesktopNotificationService service = newService();
        Class<?> levelClass = Class.forName("app.services.DesktopNotificationService$NotificationLevel");
        Object info = Enum.valueOf((Class<Enum>) levelClass.asSubclass(Enum.class), "INFO");

        Method tryNative = DesktopNotificationService.class.getDeclaredMethod("tryNativeOsNotification", String.class, String.class, levelClass);
        tryNative.setAccessible(true);

        String oldOs = System.getProperty("os.name");
        try {
            System.setProperty("os.name", "Linux");
            assertDoesNotThrow(() -> tryNative.invoke(service, "t", "m", info));

            System.setProperty("os.name", "Mac OS X");
            assertDoesNotThrow(() -> tryNative.invoke(service, "t", "m", info));

            System.setProperty("os.name", "Windows 11");
            assertDoesNotThrow(() -> tryNative.invoke(service, "t", "m", info));

            System.setProperty("os.name", "OtherOS");
            assertEquals(false, tryNative.invoke(service, "t", "m", info));
        } finally {
            if (oldOs != null) {
                System.setProperty("os.name", oldOs);
            }
        }

        Method runCommand = DesktopNotificationService.class.getDeclaredMethod("runCommand", java.util.List.class);
        runCommand.setAccessible(true);
        boolean runOk = (Boolean) runCommand.invoke(service, java.util.List.of("java", "-version"));
        assertTrue(runOk);

        Method runCommandAndWait = DesktopNotificationService.class.getDeclaredMethod("runCommandAndWait", java.util.List.class, int.class);
        runCommandAndWait.setAccessible(true);
        boolean waitOk = (Boolean) runCommandAndWait.invoke(service, java.util.List.of("java", "-version"), 5000);
        assertTrue(waitOk);

        boolean waitFail = (Boolean) runCommandAndWait.invoke(service, java.util.List.of("definitely_missing_command_xyz"), 50);
        assertFalse(waitFail);
    }

    @Test
    void icon_helpers_and_support_toggles_are_safe_to_call() throws Exception {
        DesktopNotificationService service = newService();

        Method extract = DesktopNotificationService.class.getDeclaredMethod("extractResourceIconToTempFile", String.class, String.class);
        extract.setAccessible(true);
        Object missing = extract.invoke(service, "/icons/missing-file.png", ".png");
        assertNull(missing);

        Method linuxIcon = DesktopNotificationService.class.getDeclaredMethod("getLinuxIconPath");
        linuxIcon.setAccessible(true);
        assertDoesNotThrow(() -> linuxIcon.invoke(service));

        Method windowsIcon = DesktopNotificationService.class.getDeclaredMethod("getWindowsIconPath");
        windowsIcon.setAccessible(true);
        assertDoesNotThrow(() -> windowsIcon.invoke(service));

        Method desktopEnabled = DesktopNotificationService.class.getDeclaredMethod("isDesktopNotificationsEnabled");
        desktopEnabled.setAccessible(true);
        assertEquals(true, desktopEnabled.invoke(service));

        Method backupEnabled = DesktopNotificationService.class.getDeclaredMethod("isBackupNotificationsEnabled");
        backupEnabled.setAccessible(true);
        assertNotNull(backupEnabled.invoke(service));

        Method importEnabled = DesktopNotificationService.class.getDeclaredMethod("isImportExportNotificationsEnabled");
        importEnabled.setAccessible(true);
        assertNotNull(importEnabled.invoke(service));

        assertDoesNotThrow(() -> service.notifyBackup("success", "ok"));
        assertDoesNotThrow(() -> service.notifyBackup("failed", "no"));
        assertDoesNotThrow(() -> service.notifyImportExport("Import", "warning", "w"));
        assertDoesNotThrow(() -> service.notify("Title", "info", "body"));
    }

    private DesktopNotificationService newService() throws Exception {
        Constructor<DesktopNotificationService> ctor = DesktopNotificationService.class.getDeclaredConstructor();
        ctor.setAccessible(true);
        return ctor.newInstance();
    }
}
