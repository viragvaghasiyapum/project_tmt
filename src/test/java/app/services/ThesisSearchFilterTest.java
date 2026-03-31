package app.services;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;

class ThesisSearchFilterTest {

    @Test
    void hasActiveFilters_falseByDefault() {
        ThesisSearchFilter filter = new ThesisSearchFilter();

        assertFalse(filter.hasActiveFilters());
    }

    @Test
    void hasActiveFilters_trueWhenAnyFilterPresent() {
        ThesisSearchFilter filter = new ThesisSearchFilter();
        filter.setExaminer("Dr. Smith");

        assertTrue(filter.hasActiveFilters());
    }

    @Test
    void sortingDefaults_areStable() {
        ThesisSearchFilter filter = new ThesisSearchFilter();

        assertEquals("startDate", filter.getSortBy());
        assertTrue(filter.isDescending());
    }

    @Test
    void hasActiveFilters_true_for_each_supported_filter_field() {
        List<Consumer<ThesisSearchFilter>> activators = List.of(
                f -> f.setExaminer("Prof"),
                f -> f.setReviewer("Dr"),
                f -> f.setDegree("MSc"),
                f -> f.setFieldOfStudy("CS"),
                f -> f.setStartDateFrom(LocalDate.now().minusDays(2)),
                f -> f.setStartDateTo(LocalDate.now().plusDays(2)),
                f -> f.setRequirementMet(true),
                f -> f.setAlumniParticipation(false),
                f -> f.setRegistrationEmailSent(true),
                f -> f.setSubmissionEmailSent(true),
                f -> f.setDeadlineEmailSent(false)
        );

        for (Consumer<ThesisSearchFilter> activator : activators) {
            ThesisSearchFilter filter = new ThesisSearchFilter();
            activator.accept(filter);
            assertTrue(filter.hasActiveFilters());
        }
    }
}
