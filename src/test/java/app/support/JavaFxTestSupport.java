package app.support;

import javafx.application.Platform;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

public final class JavaFxTestSupport {

    private static volatile boolean toolkitStarted;

    private JavaFxTestSupport() {
    }

    public static void initToolkit() {
        if (toolkitStarted) {
            return;
        }
        synchronized (JavaFxTestSupport.class) {
            if (toolkitStarted) {
                return;
            }
            try {
                Platform.startup(() -> {});
            } catch (IllegalStateException ignored) {
                // Toolkit already initialized by another test class.
            }
            toolkitStarted = true;
        }
    }

    public static void runOnFxThread(Runnable action) {
        initToolkit();
        if (Platform.isFxApplicationThread()) {
            action.run();
            return;
        }

        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<Throwable> error = new AtomicReference<>();
        Platform.runLater(() -> {
            try {
                action.run();
            } catch (Throwable throwable) {
                error.set(throwable);
            } finally {
                latch.countDown();
            }
        });

        try {
            if (!latch.await(60, TimeUnit.SECONDS)) {
                throw new IllegalStateException("JavaFX action timed out");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while waiting for JavaFX thread", e);
        }

        if (error.get() != null) {
            if (error.get() instanceof RuntimeException runtimeException) {
                throw runtimeException;
            }
            throw new IllegalStateException("JavaFX action failed", error.get());
        }
    }
}
