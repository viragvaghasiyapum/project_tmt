package app.ui;

import app.support.JavaFxTestSupport;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SvgIconTest {

    @BeforeAll
    static void initFx() {
        JavaFxTestSupport.initToolkit();
    }

    @Test
    void rendersFilledSvgAtRequestedSize() {
        JavaFxTestSupport.runOnFxThread(() -> {
            SvgIcon icon = new SvgIcon("dashboard", 24);
            icon.resize(24, 24);
            icon.layout();

            assertThat(icon.getIcon()).isEqualTo("dashboard");
            assertThat(icon.prefWidth(-1)).isEqualTo(24);
            assertThat(icon.prefHeight(-1)).isEqualTo(24);
            assertThat(icon.renderedShapeCount()).isEqualTo(1);
            assertThat(icon.renderedBounds().getWidth()).isPositive();
            assertThat(icon.getStyleClass()).contains("svg-icon");
        });
    }

    @Test
    void rendersMultiShapeStrokeSvg() {
        JavaFxTestSupport.runOnFxThread(() -> {
            SvgIcon icon = new SvgIcon("arrow-top-right-thin-circle-outline", 32);

            assertThat(icon.renderedShapeCount()).isEqualTo(3);
        });
    }

    @Test
    void canSwitchIconWithoutReplacingTheNode() {
        JavaFxTestSupport.runOnFxThread(() -> {
            SvgIcon icon = new SvgIcon("menu", 20);

            icon.setIcon("close-clear");

            assertThat(icon.getIcon()).isEqualTo("close-clear");
            assertThat(icon.renderedShapeCount()).isEqualTo(1);
        });
    }

    @Test
    void rejectsUnsafeMissingAndInvalidInputs() {
        JavaFxTestSupport.runOnFxThread(() -> {
            assertThatThrownBy(() -> new SvgIcon("../secret", 16))
                .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> new SvgIcon("does-not-exist", 16))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("not found");
            assertThatThrownBy(() -> new SvgIcon("menu", 0))
                .isInstanceOf(IllegalArgumentException.class);
        });
    }
}
