package app.entities;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class ThesisTest {

    @Test
    void constructor_defaults_properties_andToString_work() {
        Student student = new Student("Bob", "Miller", "bob@uni.de");
        Thesis thesis = new Thesis(student, "Dr. X", "Dr. Y", "Test Thesis", LocalDate.of(2025, 5, 1));

        thesis.setId(99L);
        thesis.setEndDate(LocalDate.of(2025, 8, 1));
        thesis.setSubmittedDate(LocalDate.of(2025, 7, 25));
        thesis.setPreferredLang("EN");
        thesis.setAlumniParticipation(true);
        thesis.setRequirementMet(true);
        thesis.setComment("Looks good");
        thesis.setRegistrationEmailSent(true);
        thesis.setSubmissionEmailSent(true);
        thesis.setDeadlineEmailSent(true);
        Instant now = Instant.now();
        thesis.setCreatedAt(now);
        thesis.setUpdatedAt(now);
        thesis.setSelected(true);

        assertEquals(99L, thesis.getId());
        assertEquals(student, thesis.getStudent());
        assertEquals("Dr. X", thesis.getExaminer());
        assertEquals("Dr. Y", thesis.getReviewer());
        assertEquals("Test Thesis", thesis.getTitle());
        assertEquals(LocalDate.of(2025, 5, 1), thesis.getStartDate());
        assertEquals(LocalDate.of(2025, 8, 1), thesis.getEndDate());
        assertEquals(LocalDate.of(2025, 7, 25), thesis.getSubmittedDate());
        assertEquals("EN", thesis.getPreferredLang());
        assertTrue(thesis.getAlumniParticipation());
        assertTrue(thesis.getRequirementMet());
        assertEquals("Looks good", thesis.getComment());
        assertTrue(thesis.getRegistrationEmailSent());
        assertTrue(thesis.getSubmissionEmailSent());
        assertTrue(thesis.getDeadlineEmailSent());
        assertEquals(now, thesis.getCreatedAt());
        assertEquals(now, thesis.getUpdatedAt());
        assertTrue(thesis.isSelected());

        String asText = thesis.toString();
        assertTrue(asText.contains("Thesis{"));
        assertTrue(asText.contains("Test Thesis"));
        assertTrue(asText.contains("Dr. X"));
    }
}
