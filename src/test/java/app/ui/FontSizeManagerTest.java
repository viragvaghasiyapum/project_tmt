package app.ui;

import app.support.JavaFxTestSupport;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class FontSizeManagerTest {

    @BeforeAll
    static void initFx() {
        JavaFxTestSupport.initToolkit();
    }

    @Test
    void getInstance_onFxThread_returnsSingleton() {
        JavaFxTestSupport.runOnFxThread(() -> {
            FontSizeManager first = FontSizeManager.getInstance();
            FontSizeManager second = FontSizeManager.getInstance();

            assertThat(first).isNotNull();
            assertThat(second).isSameAs(first);
        });
    }
}
