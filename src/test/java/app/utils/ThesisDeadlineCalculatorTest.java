package app.utils;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class ThesisDeadlineCalculatorTest {

    private static final LocalDate START_DATE = LocalDate.of(2026, 9, 11);

    @Test
    void calculatesDegreeSpecificDeadlinesCaseInsensitively() {
        assertThat(ThesisDeadlineCalculator.calculate(START_DATE, "Bachelor"))
            .isEqualTo(LocalDate.of(2027, 1, 11));
        assertThat(ThesisDeadlineCalculator.calculate(START_DATE, " master "))
            .isEqualTo(LocalDate.of(2027, 3, 11));
    }

    @Test
    void returnsNullWhenDegreeHasNoAutomaticDuration() {
        assertThat(ThesisDeadlineCalculator.calculate(START_DATE, "Doctorate")).isNull();
        assertThat(ThesisDeadlineCalculator.calculate(START_DATE, null)).isNull();
        assertThat(ThesisDeadlineCalculator.calculate(null, "Master")).isNull();
    }
}
