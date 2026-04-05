package app.services;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;

class FilterCriteriaTest {

    @Test
    void hasFilters_falseWhenAllFieldsNull() {
        FilterCriteria criteria = new FilterCriteria();

        assertFalse(criteria.hasFilters());
    }

    @Test
    void hasFilters_trueWhenOneFilterSet() {
        FilterCriteria criteria = new FilterCriteria();
        criteria.setStudentName("Alice");

        assertTrue(criteria.hasFilters());
    }

    @Test
    void hasFilters_true_for_each_supported_filter_field() {
        LocalDate date = LocalDate.now();
        List<Consumer<FilterCriteria>> activators = List.of(
                c -> c.setStudentIdFrom("A100"),
                c -> c.setStudentIdTo("A200"),
                c -> c.setStudentName("Alice"),
                c -> c.setStudentEmail("alice@uni.de"),
                c -> c.setDegree("MSc"),
                c -> c.setFieldOfStudy("CS"),
                c -> c.setExamRegulations("PO2024"),
                c -> c.setTitle("Title"),
                c -> c.setExaminer("Prof"),
                c -> c.setReviewer("Dr"),
                c -> c.setStartDateFrom(date),
                c -> c.setStartDateTo(date.plusDays(1)),
                c -> c.setEndDateFrom(date.plusDays(2)),
                c -> c.setEndDateTo(date.plusDays(3)),
                c -> c.setSubmittedDateFrom(date.plusDays(4)),
                c -> c.setSubmittedDateTo(date.plusDays(5)),
                c -> c.setPreferredLang("EN"),
                c -> c.setComment("ok"),
                c -> c.setAlumniParticipation(true),
                c -> c.setRequirementMet(false),
                c -> c.setRegistrationEmailSent(true),
                c -> c.setSubmissionEmailSent(false),
                c -> c.setDeadlineEmailSent(true)
        );

        for (Consumer<FilterCriteria> activator : activators) {
            FilterCriteria criteria = new FilterCriteria();
            activator.accept(criteria);
            assertTrue(criteria.hasFilters());
        }
    }
}
