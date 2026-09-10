package app;

import app.support.JavaFxTestSupport;
import javafx.scene.Group;
import javafx.scene.Scene;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;

class MainTest {

    @BeforeAll
    static void initFx() {
        JavaFxTestSupport.initToolkit();
    }

    @Test
    void getCoreInitializationFuture_isNotNullAndCompleted() {
        CompletableFuture<Void> future = Main.getCoreInitializationFuture();

        assertThat(future).isNotNull();
        assertThat(future.isDone()).isTrue();
        assertThat(future.isCompletedExceptionally()).isFalse();
    }

    @Test
    void applyPlatformSceneTweaks_addsOsStyleClassOnFxThread() {
        JavaFxTestSupport.runOnFxThread(() -> {
            Group root = new Group();
            Scene scene = new Scene(root, 400, 300);

            Main.applyPlatformSceneTweaks(scene);

            String osName = System.getProperty("os.name", "").toLowerCase();
            if (osName.contains("win")) {
                assertThat(root.getStyleClass()).contains("windows-os");
            } else if (osName.contains("mac")) {
                assertThat(root.getStyleClass()).contains("mac-os");
            }
        });
    }

    @Test
    void applyPlatformSceneTweaks_ignoresNullScene() {
        Main.applyPlatformSceneTweaks(null);
    }
}
