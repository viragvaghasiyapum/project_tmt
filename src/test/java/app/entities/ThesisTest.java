package app.entities;

import app.support.JavaFxTestSupport;
import app.support.ReflectionTestHelper;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class ThesisTest {

    @BeforeAll
    static void initFx() {
        JavaFxTestSupport.initToolkit();
    }

    @Test
    void parameterizedConstructor_setsCoreFields() {
        LocalDate start = LocalDate.of(2024, 3, 1);
        Thesis thesis = new Thesis(
            "STU100", "Max", "Mustermann", "max@uni-marburg.de",
            "Prof. Examiner", "Prof. Reviewer", "A thesis title", start
        );

        assertThat(thesis.getStudentId()).isEqualTo("STU100");
        assertThat(thesis.getTitle()).isEqualTo("A thesis title");
        assertThat(thesis.getStartDate()).isEqualTo(start);
    }

    @Test
    void exerciseBeanProperties_roundTripsValues() throws Exception {
        Thesis thesis = new Thesis();
        ReflectionTestHelper.exerciseBeanProperties(thesis);

        assertThat(thesis.getStudentId()).isEqualTo("sample");
        assertThat(thesis.getRequirementMet()).isTrue();
    }

    @Test
    void selectedProperty_worksOnFxThread() {
        JavaFxTestSupport.runOnFxThread(() -> {
            Thesis thesis = new Thesis();
            assertThat(thesis.isSelected()).isFalse();

            thesis.setSelected(true);
            assertThat(thesis.isSelected()).isTrue();
            assertThat(thesis.selectedProperty().get()).isTrue();
        });
    }

    @Test
    void getFullName_concatenatesNameAndSurname() {
        Thesis thesis = new Thesis();
        thesis.setName("Anna");
        thesis.setSurname("Schmidt");

        assertThat(thesis.getFullName()).isEqualTo("Anna Schmidt");
    }

    @Test
    void getEffectiveDeadline_prefersLatestExtension() {
        Thesis thesis = new Thesis();
        assertThat(thesis.getEffectiveDeadline()).isNull();

        LocalDate end = LocalDate.of(2026, 1, 31);
        thesis.setEndDate(end);
        assertThat(thesis.getEffectiveDeadline()).isEqualTo(end);

        LocalDate ext1 = LocalDate.of(2026, 3, 31);
        thesis.setExtension1(ext1);
        assertThat(thesis.getEffectiveDeadline()).isEqualTo(ext1);

        LocalDate ext2 = LocalDate.of(2026, 5, 31);
        thesis.setExtension2(ext2);
        assertThat(thesis.getEffectiveDeadline()).isEqualTo(ext2);
    }

    @Test
    void getEffectiveDeadline_neverLetsAnEarlierExtensionShortenTheDeadline() {
        Thesis thesis = new Thesis();
        LocalDate originalDeadline = LocalDate.of(2026, 6, 30);
        thesis.setEndDate(originalDeadline);
        thesis.setExtension1(LocalDate.of(2026, 6, 10));
        thesis.setExtension2(LocalDate.of(2026, 6, 20));

        assertThat(thesis.getEffectiveDeadline()).isEqualTo(originalDeadline);
    }
}
