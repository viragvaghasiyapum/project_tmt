package app.config;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.Formatter;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class LogManagerTest {

    private static Path tempAppHome;

    @BeforeAll
    static void setupLoggingHome() throws Exception {
        tempAppHome = Files.createTempDirectory("tmt-log-test-");
        System.setProperty("app.home", tempAppHome.toString());

        Method initialize = LogManager.class.getDeclaredMethod("initializeLoggers");
        initialize.setAccessible(true);
        initialize.invoke(null);
    }

    @Test
    void paths_and_loggers_are_initialized_for_current_app_home() {
        Logger systemLogger = LogManager.getSystemLogger();
        Logger emailLogger = LogManager.getEmailLogger();

        assertNotNull(systemLogger);
        assertNotNull(emailLogger);

        String expectedBase = tempAppHome.resolve("logs").toString();
        assertTrue(LogManager.getSystemLogPath().startsWith(expectedBase));
        assertTrue(LogManager.getEmailLogPath().startsWith(expectedBase));
    }

    @Test
    void all_public_log_methods_write_entries_without_throwing() throws IOException {
        assertDoesNotThrow(() -> LogManager.logSystemInfo("system-info"));
        assertDoesNotThrow(() -> LogManager.logSystemWarning("system-warning"));
        assertDoesNotThrow(() -> LogManager.logSystemError("system-error"));
        assertDoesNotThrow(() -> LogManager.logSystemError("system-ex", new IllegalStateException("bad state")));

        assertDoesNotThrow(() -> LogManager.logEmailInfo("email-info"));
        assertDoesNotThrow(() -> LogManager.logEmailWarning("email-warning"));
        assertDoesNotThrow(() -> LogManager.logEmailError("email-error"));
        assertDoesNotThrow(() -> LogManager.logEmailError("email-ex", new RuntimeException("mail-fail")));

        flushHandlers(LogManager.getSystemLogger());
        flushHandlers(LogManager.getEmailLogger());

        String systemLog = Files.readString(Path.of(LogManager.getSystemLogPath()));
        String emailLog = Files.readString(Path.of(LogManager.getEmailLogPath()));

        assertTrue(systemLog.contains("system-info"));
        assertTrue(systemLog.contains("system-warning"));
        assertTrue(systemLog.contains("system-error"));
        assertTrue(systemLog.contains("system-ex - IllegalStateException: bad state"));
        assertTrue(systemLog.contains("at app.config.LogManagerTest"));

        assertTrue(emailLog.contains("email-info"));
        assertTrue(emailLog.contains("email-warning"));
        assertTrue(emailLog.contains("email-error"));
        assertTrue(emailLog.contains("email-ex - RuntimeException: mail-fail"));
        assertTrue(emailLog.contains("at app.config.LogManagerTest"));
    }

    @Test
    void clear_methods_truncate_log_files() throws IOException {
        LogManager.logSystemInfo("before-clear-system");
        LogManager.logEmailInfo("before-clear-email");
        flushHandlers(LogManager.getSystemLogger());
        flushHandlers(LogManager.getEmailLogger());

        long emailSizeBefore = Files.size(Path.of(LogManager.getEmailLogPath()));
        assertTrue(Files.size(Path.of(LogManager.getSystemLogPath())) > 0);
        assertTrue(emailSizeBefore > 0);

        LogManager.clearSystemLog();
        LogManager.clearEmailLog();

        flushHandlers(LogManager.getSystemLogger());
        flushHandlers(LogManager.getEmailLogger());

        String systemLogAfterClear = Files.readString(Path.of(LogManager.getSystemLogPath()));
        assertFalse(systemLogAfterClear.contains("before-clear-system"));
        assertTrue(systemLogAfterClear.contains("Cleared log file"));
        assertEquals(0, Files.size(Path.of(LogManager.getEmailLogPath())));
    }

    @Test
    void custom_formatter_formats_with_timestamp_level_and_message() throws Exception {
        Class<?> formatterClass = Class.forName("app.config.LogManager$CustomFormatter");
        Constructor<?> constructor = formatterClass.getDeclaredConstructor();
        constructor.setAccessible(true);

        Formatter formatter = (Formatter) constructor.newInstance();
        LogRecord record = new LogRecord(Level.WARNING, "format-check");

        String formatted = formatter.format(record);
        assertTrue(formatted.startsWith("["));
        assertTrue(formatted.contains("[WARNING]"));
        assertTrue(formatted.contains("format-check"));
    }

    @Test
    void private_clear_log_file_handles_missing_target_without_throwing() throws Exception {
        Method clearLogFile = LogManager.class.getDeclaredMethod("clearLogFile", String.class);
        clearLogFile.setAccessible(true);

        String missingPath = tempAppHome.resolve("logs").resolve("missing.log").toString();
        assertDoesNotThrow(() -> clearLogFile.invoke(null, missingPath));
    }

    private void flushHandlers(Logger logger) {
        for (Handler handler : logger.getHandlers()) {
            handler.flush();
        }
    }
}
