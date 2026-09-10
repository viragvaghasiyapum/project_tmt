package app.support;

import org.junit.platform.launcher.LauncherSession;
import org.junit.platform.launcher.LauncherSessionListener;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Ensures the test suite always runs in isolated "test mode" — an in-memory H2
 * database and a throwaway app-home for logs — no matter how the tests are
 * launched (Maven Surefire, the VS Code / IntelliJ test runners, Gradle, etc.).
 *
 * <p>Without this, tests launched directly from an IDE (which do not pick up the
 * Surefire {@code <systemPropertyVariables>}) run against the persistent
 * production H2 file database and write logs into the project root, causing
 * order-dependent failures in the config and logging tests.
 *
 * <p>Registered via
 * {@code META-INF/services/org.junit.platform.launcher.LauncherSessionListener}
 * so it runs once, before any test class is loaded — and therefore before
 * {@code HibernateUtil} / {@code LogManager} read these system properties in
 * their static initializers.
 *
 * <p>Maven Surefire also sets these via {@code <systemPropertyVariables>}; this
 * listener only fills them in when a runner has not, so it never overrides an
 * explicitly provided value.
 */
public class TestBootstrap implements LauncherSessionListener {

    @Override
    public void launcherSessionOpened(LauncherSession session) {
        if (System.getProperty("tmt.test.mode") == null) {
            System.setProperty("tmt.test.mode", "true");
        }
        if (System.getProperty("app.home") == null) {
            System.setProperty("app.home", createThrowawayHome());
        }
    }

    private String createThrowawayHome() {
        try {
            Path home = Files.createTempDirectory("tmt-test-home");
            home.toFile().deleteOnExit();
            return home.toString();
        } catch (IOException e) {
            return System.getProperty("java.io.tmpdir");
        }
    }
}
