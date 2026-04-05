package app.services;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class FilterCriteriaCoverageTest {

    @Test
    void getters_setters_and_hasFilters_cover_all_fields() {
        FilterCriteria c = new FilterCriteria();
        LocalDate d = LocalDate.of(2024, 1, 1);

        c.setStudentIdFrom("A100");
        c.setStudentIdTo("A200");
        c.setStudentName("Alice");
        c.setStudentEmail("alice@uni.de");
        c.setDegree("MSc");
        c.setFieldOfStudy("CS");
        c.setExamRegulations("PO2024");
        c.setTitle("NLP");
        c.setExaminer("Prof X");
        c.setReviewer("Dr Y");
        c.setStartDateFrom(d);
        c.setStartDateTo(d.plusDays(1));
        c.setEndDateFrom(d.plusDays(2));
        c.setEndDateTo(d.plusDays(3));
        c.setSubmittedDateFrom(d.plusDays(4));
        c.setSubmittedDateTo(d.plusDays(5));
        c.setCreatedAtFrom(d.plusDays(6));
        c.setCreatedAtTo(d.plusDays(7));
        c.setUpdatedAtFrom(d.plusDays(8));
        c.setUpdatedAtTo(d.plusDays(9));
        c.setPreferredLang("EN");
        c.setComment("ok");
        c.setAlumniParticipation(true);
        c.setRequirementMet(false);
        c.setRegistrationEmailSent(true);
        c.setSubmissionEmailSent(false);
        c.setDeadlineEmailSent(true);

        assertEquals("A100", c.getStudentIdFrom());
        assertEquals("A200", c.getStudentIdTo());
        assertEquals("Alice", c.getStudentName());
        assertEquals("alice@uni.de", c.getStudentEmail());
        assertEquals("MSc", c.getDegree());
        assertEquals("CS", c.getFieldOfStudy());
        assertEquals("PO2024", c.getExamRegulations());
        assertEquals("NLP", c.getTitle());
        assertEquals("Prof X", c.getExaminer());
        assertEquals("Dr Y", c.getReviewer());
        assertEquals(d, c.getStartDateFrom());
        assertEquals(d.plusDays(1), c.getStartDateTo());
        assertEquals(d.plusDays(2), c.getEndDateFrom());
        assertEquals(d.plusDays(3), c.getEndDateTo());
        assertEquals(d.plusDays(4), c.getSubmittedDateFrom());
        assertEquals(d.plusDays(5), c.getSubmittedDateTo());
        assertEquals(d.plusDays(6), c.getCreatedAtFrom());
        assertEquals(d.plusDays(7), c.getCreatedAtTo());
        assertEquals(d.plusDays(8), c.getUpdatedAtFrom());
        assertEquals(d.plusDays(9), c.getUpdatedAtTo());
        assertEquals("EN", c.getPreferredLang());
        assertEquals("ok", c.getComment());
        assertTrue(c.getAlumniParticipation());
        assertFalse(c.getRequirementMet());
        assertTrue(c.getRegistrationEmailSent());
        assertFalse(c.getSubmissionEmailSent());
        assertTrue(c.getDeadlineEmailSent());

        assertTrue(c.hasFilters());
    }
}
