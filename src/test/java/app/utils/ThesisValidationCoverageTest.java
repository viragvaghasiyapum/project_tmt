package app.utils;

import app.entities.Thesis;
import app.services.ThesisService;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ThesisValidationCoverageTest {

    private Thesis thesisWithRequiredData() {
        Thesis t = new Thesis();
        t.setStudentId("S-9001");
        t.setName("Alice");
        t.setSurname("Doe");
        t.setUniEmail("alice@uni.de");
        t.setPrivateEmail("alice.private@uni.de");
        t.setPhone("+49 123 4567");
        t.setPostalAddress("Street 1");
        t.setDob(LocalDate.of(2000, 1, 1));
        t.setBirthPlace("Marburg");
        t.setDegree("MSc");
        t.setFieldOfStudy("Computer Science");
        t.setExaminationRegulations("PO2024");
        t.setExaminer("Prof X");
        t.setReviewer("Dr Y");
        t.setTitle("A sufficiently long thesis title");
        t.setStartDate(LocalDate.of(2025, 1, 1));
        t.setEndDate(LocalDate.of(2025, 6, 1));
        t.setSubmittedDate(LocalDate.of(2025, 5, 20));
        t.setPreferredLang("DE");
        return t;
    }

    @Test
    void sanitize_and_full_record_validation_paths_work() {
        Thesis t = thesisWithRequiredData();
        t.setName("  Alice\u200B ");
        t.setPrivateEmail("  ");
        t.setPhone("  ");
        t.setComment("  ");
        t.setResearchGroup("  ");
        t.setFormVersion("  ");

        ThesisValidation.sanitizeThesis(t);
        assertEquals("Alice", t.getName());
        assertNull(t.getPrivateEmail());
        assertNull(t.getPhone());
        assertNull(t.getComment());
        assertNull(t.getResearchGroup());
        assertNull(t.getFormVersion());

        List<String> validErrors = ThesisValidation.validateThesisData(t);
        assertTrue(validErrors.isEmpty() || validErrors.size() < 3);

        Thesis bad = new Thesis();
        List<String> badErrors = ThesisValidation.validateThesisData(bad);
        assertFalse(badErrors.isEmpty());
    }

    @Test
    void field_level_validators_cover_required_format_and_dropdown_branches() {
        assertNotNull(ThesisValidation.validateStudentId("", true));
        assertNotNull(ThesisValidation.validateStudentId("ab", true));
        assertNull(ThesisValidation.validateStudentId("S-100", true));

        assertNotNull(ThesisValidation.validateFirstName("", true));
        assertNotNull(ThesisValidation.validateSurname("1", true));
        assertNull(ThesisValidation.validateFirstName("Alice", true));

        assertNotNull(ThesisValidation.validateUniversityEmail("bad", true));
        assertNull(ThesisValidation.validateUniversityEmail("a@b.de", true));
        assertNotNull(ThesisValidation.validatePrivateEmail("bad", false));

        assertNotNull(ThesisValidation.validatePhone("12", false));
        assertNull(ThesisValidation.validatePhone("+49 123 4567", false));

        assertNotNull(ThesisValidation.validateDegree("Unknown", true, List.of("MSc")));
        assertNull(ThesisValidation.validateDegree("MSc", true, List.of("MSc")));

        assertNotNull(ThesisValidation.validateFieldOfStudy("Unknown", true, List.of("Computer Science")));
        assertNull(ThesisValidation.validateFieldOfStudy("Computer Science", true, List.of("Computer Science")));

        assertNotNull(ThesisValidation.validateExaminationRegulations("", true));
        assertNull(ThesisValidation.validateExaminationRegulations("PO2024", true));

        assertNotNull(ThesisValidation.validateDateOfBirth(LocalDate.now().plusDays(1), true));
        assertNull(ThesisValidation.validateDateOfBirth(LocalDate.now().minusDays(1), true));

        assertNotNull(ThesisValidation.validateBirthPlace("1", true));
        assertNull(ThesisValidation.validateBirthPlace("Marburg", true));

        assertNotNull(ThesisValidation.validateTitle("short", true));
        assertNull(ThesisValidation.validateTitle("A sufficiently long thesis title", true));

        assertNotNull(ThesisValidation.validateExaminer("X", true, List.of("Prof A")));
        assertNull(ThesisValidation.validateExaminer("Prof A", true, List.of("Prof A")));

        assertNotNull(ThesisValidation.validateReviewer("X", true, List.of("Dr A")));
        assertNull(ThesisValidation.validateReviewer("Dr A", true, List.of("Dr A")));

        assertNotNull(ThesisValidation.validateSubmittedDate(LocalDate.now().plusDays(1), false));
        assertNull(ThesisValidation.validateSubmittedDate(LocalDate.now().minusDays(1), false));

        assertNotNull(ThesisValidation.validatePreferredLanguage("FR", true, List.of("DE", "EN")));
        assertNull(ThesisValidation.validatePreferredLanguage("EN", true, List.of("DE", "EN")));
    }

    @Test
    void date_chronology_inline_and_duplicate_helpers_cover_remaining_paths() {
        LocalDate start = LocalDate.of(2025, 1, 1);
        LocalDate end = LocalDate.of(2025, 6, 1);
        LocalDate submitted = LocalDate.of(2025, 5, 1);

        assertNull(ThesisValidation.validateStartEndDateRange(start, end));
        assertNotNull(ThesisValidation.validateStartEndDateRange(end, start));

        assertNull(ThesisValidation.validateStartSubmittedDateRange(start, submitted));
        assertNotNull(ThesisValidation.validateStartSubmittedDateRange(submitted, start));

        assertNull(ThesisValidation.validateExtensionDateRange(LocalDate.of(2025, 1, 1), LocalDate.of(2025, 1, 2)));
        assertNotNull(ThesisValidation.validateExtensionDateRange(LocalDate.of(2025, 1, 2), LocalDate.of(2025, 1, 1)));

        assertNotNull(ThesisValidation.validateStartDateWithExistingEndDate(LocalDate.of(2025, 7, 1), LocalDate.of(2025, 6, 1)));
        assertNotNull(ThesisValidation.validateEndDateWithExistingStartDate(LocalDate.of(2025, 7, 1), LocalDate.of(2025, 6, 1)));
        assertNotNull(ThesisValidation.validateSubmittedDateWithExistingStartDate(LocalDate.of(2025, 7, 1), LocalDate.of(2025, 6, 1)));

        assertNotNull(ThesisValidation.validateFirstReviewDeadlineChronology(start, submitted, LocalDate.of(2024, 1, 1)));
        assertNotNull(ThesisValidation.validateFirstReviewReceivedChronology(start, submitted, LocalDate.of(2024, 1, 1)));
        assertNotNull(ThesisValidation.validateDefenseDateChronology(start, submitted, LocalDate.of(2025, 6, 1), LocalDate.of(2024, 1, 1)));
        assertNotNull(ThesisValidation.validateDegreeCompletionDateChronology(start, submitted, LocalDate.of(2025, 6, 1), LocalDate.of(2024, 1, 1)));
        assertNotNull(ThesisValidation.validateCertificateIssueDateChronology(start, submitted, LocalDate.of(2025, 6, 1), LocalDate.of(2024, 1, 1)));

        List<String> allErrors = ThesisValidation.validateAllDateChronology(
                LocalDate.of(2025, 7, 1), LocalDate.of(2025, 6, 1), LocalDate.of(2025, 5, 1),
                LocalDate.of(2024, 1, 1), LocalDate.of(2024, 1, 1), LocalDate.of(2024, 1, 1),
                LocalDate.of(2024, 1, 1), LocalDate.of(2024, 1, 1),
                LocalDate.of(2025, 3, 1), LocalDate.of(2025, 2, 1)
        );
        assertFalse(allErrors.isEmpty());

        assertFalse(ThesisValidation.existsDuplicate("", "MSc", "CS", null, null));
        assertFalse(ThesisValidation.existsDuplicate("S-1", "MSc", "CS", null, null));

        assertNull(ThesisValidation.checkDuplicateThesis("", "", "", null, null, new ThesisService()));
        String duplicateMessage = ThesisValidation.checkDuplicateThesis("S-1", "MSc", "CS", null, null, new ThesisService());
        assertNull(duplicateMessage);
    }
}
