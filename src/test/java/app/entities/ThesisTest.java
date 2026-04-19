package app.entities;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class ThesisTest {

    @Test
    void constructors_getters_setters_and_helpers_work() {
        Thesis empty = new Thesis();
        assertNotNull(empty.selectedProperty());
        assertFalse(empty.isSelected());

        Thesis thesis = new Thesis("S1", "Alice", "Meyer", "a@uni.de", "Prof A", "Dr B", "AI Thesis", LocalDate.of(2025, 1, 1));
        thesis.setId(10L);
        thesis.setPrivateEmail("a.private@mail.de");
        thesis.setPostalAddress("Street 1");
        thesis.setPhone("123");
        thesis.setDob(LocalDate.of(2000, 1, 2));
        thesis.setBirthPlace("Marburg");
        thesis.setDegree("MSc");
        thesis.setFieldOfStudy("CS");
        thesis.setExaminationRegulations("PO24");
        thesis.setEndDate(LocalDate.of(2025, 4, 1));
        thesis.setSubmittedDate(LocalDate.of(2025, 4, 5));
        thesis.setPreferredLang("EN");
        thesis.setAlumniParticipation(true);
        thesis.setRequirementMet(true);
        thesis.setComment("note");
        thesis.setRegistrationEmailSent(true);
        thesis.setSubmissionEmailSent(true);
        thesis.setDeadlineEmailSent(true);
        thesis.setResearchGroup("SE");
        thesis.setExtension1(LocalDate.of(2025, 5, 1));
        thesis.setExtension2(LocalDate.of(2025, 6, 1));
        thesis.setFirstReviewDeadline(LocalDate.of(2025, 3, 1));
        thesis.setFirstReviewReceivedDate(LocalDate.of(2025, 3, 10));
        thesis.setDefenseDate(LocalDate.of(2025, 7, 1));
        thesis.setDegreeCompletionDate(LocalDate.of(2025, 8, 1));
        thesis.setCertificateIssued(true);
        thesis.setCertificateIssueDate(LocalDate.of(2025, 9, 1));
        thesis.setFormVersion("v2");
        thesis.setIsExternalThesis(true);
        thesis.setCreatedAt(Instant.now());
        thesis.setUpdatedAt(Instant.now());
        thesis.setSelected(true);

        assertEquals(10L, thesis.getId());
        assertEquals("S1", thesis.getStudentId());
        assertEquals("Alice", thesis.getName());
        assertEquals("Meyer", thesis.getSurname());
        assertEquals("Alice Meyer", thesis.getFullName());
        assertEquals("a@uni.de", thesis.getUniEmail());
        assertEquals("a.private@mail.de", thesis.getPrivateEmail());
        assertEquals("Street 1", thesis.getPostalAddress());
        assertEquals("123", thesis.getPhone());
        assertEquals(LocalDate.of(2000, 1, 2), thesis.getDob());
        assertEquals("Marburg", thesis.getBirthPlace());
        assertEquals("MSc", thesis.getDegree());
        assertEquals("CS", thesis.getFieldOfStudy());
        assertEquals("PO24", thesis.getExaminationRegulations());
        assertEquals("Prof A", thesis.getExaminer());
        assertEquals("Dr B", thesis.getReviewer());
        assertEquals("AI Thesis", thesis.getTitle());
        assertEquals(LocalDate.of(2025, 1, 1), thesis.getStartDate());
        assertEquals(LocalDate.of(2025, 4, 1), thesis.getEndDate());
        assertEquals(LocalDate.of(2025, 4, 5), thesis.getSubmittedDate());
        assertEquals("EN", thesis.getPreferredLang());
        assertTrue(thesis.getAlumniParticipation());
        assertTrue(thesis.getRequirementMet());
        assertEquals("note", thesis.getComment());
        assertTrue(thesis.getRegistrationEmailSent());
        assertTrue(thesis.getSubmissionEmailSent());
        assertTrue(thesis.getDeadlineEmailSent());
        assertEquals("SE", thesis.getResearchGroup());
        assertEquals(LocalDate.of(2025, 5, 1), thesis.getExtension1());
        assertEquals(LocalDate.of(2025, 6, 1), thesis.getExtension2());
        assertEquals(LocalDate.of(2025, 3, 1), thesis.getFirstReviewDeadline());
        assertEquals(LocalDate.of(2025, 3, 10), thesis.getFirstReviewReceivedDate());
        assertEquals(LocalDate.of(2025, 7, 1), thesis.getDefenseDate());
        assertEquals(LocalDate.of(2025, 8, 1), thesis.getDegreeCompletionDate());
        assertTrue(thesis.getCertificateIssued());
        assertEquals(LocalDate.of(2025, 9, 1), thesis.getCertificateIssueDate());
        assertEquals("v2", thesis.getFormVersion());
        assertTrue(thesis.getIsExternalThesis());
        assertNotNull(thesis.getCreatedAt());
        assertNotNull(thesis.getUpdatedAt());
        assertTrue(thesis.isSelected());

        String asString = thesis.toString();
        assertTrue(asString.contains("S1"));
        assertTrue(asString.contains("AI Thesis"));
    }
}
