package app.config;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.assertj.core.api.Assertions.assertThat;

class LogManagerTest {

    @BeforeEach
    void clearLogBeforeTest() {
        LogManager.clearSystemLog();
    }

    @Test
    void getSystemLogPath_pointsUnderAppHome() {
        String path = LogManager.getSystemLogPath();

        assertThat(path).endsWith("system_errors.log");
        assertThat(path).contains("logs");
    }

    @Test
    void logSystemInfoWarningAndError_writeToLogFile() throws Exception {
        LogManager.logSystemInfo("test-info-message");
        LogManager.logSystemWarning("test-warning-message");
        LogManager.logSystemError("test-error-message");

        Path logPath = Paths.get(LogManager.getSystemLogPath());
        assertThat(Files.exists(logPath)).isTrue();

        String content = Files.readString(logPath);
        assertThat(content).contains("test-info-message");
        assertThat(content).contains("test-warning-message");
        assertThat(content).contains("test-error-message");
    }

    @Test
    void clearSystemLog_truncatesFile() throws Exception {
        LogManager.logSystemInfo("before-clear");
        LogManager.clearSystemLog();

        Path logPath = Paths.get(LogManager.getSystemLogPath());
        String content = Files.readString(logPath);
        assertThat(content).doesNotContain("before-clear");
    }

    @Test
    void emailLogger_writesAndClears() throws Exception {
        LogManager.logEmailInfo("email-info");
        LogManager.logEmailWarning("email-warning");
        LogManager.logEmailError("email-error");
        LogManager.logEmailError("email-error-with-cause", new RuntimeException("cause"));

        Path emailLog = Paths.get(LogManager.getEmailLogPath());
        assertThat(Files.readString(emailLog)).contains("email-info");

        LogManager.clearEmailLog();
        assertThat(Files.readString(emailLog)).doesNotContain("email-info");
    }

    @Test
    void exposesUnderlyingLoggers() {
        assertThat(LogManager.getSystemLogger()).isNotNull();
        assertThat(LogManager.getEmailLogger()).isNotNull();
    }
}
