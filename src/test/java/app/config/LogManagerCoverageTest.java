package app.config;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class LogManagerCoverageTest {

    @Test
    void loggers_paths_and_clear_methods_work() throws Exception {
        assertNotNull(LogManager.getSystemLogger());
        assertNotNull(LogManager.getEmailLogger());

        LogManager.logSystemInfo("system info");
        LogManager.logSystemWarning("system warning");
        LogManager.logSystemError("system error");
        LogManager.logSystemError("system exception", new RuntimeException("boom"));

        LogManager.logEmailInfo("email info");
        LogManager.logEmailWarning("email warning");
        LogManager.logEmailError("email error");
        LogManager.logEmailError("email exception", new RuntimeException("boom"));

        Path systemPath = Path.of(LogManager.getSystemLogPath());
        Path emailPath = Path.of(LogManager.getEmailLogPath());

        assertTrue(Files.exists(systemPath));
        assertTrue(Files.exists(emailPath));

        LogManager.clearSystemLog();
        LogManager.clearEmailLog();

        assertTrue(Files.exists(systemPath));
        assertTrue(Files.exists(emailPath));
    }

    @Test
    void demo_main_executes_without_exception() {
        assertDoesNotThrow(() -> LogManagerTest.main(new String[0]));
    }
}
