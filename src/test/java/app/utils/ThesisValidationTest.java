package app.utils;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ThesisValidationTest {

    @Test
    void validateStudentIdRejectsTooShortValues() {
        assertThat(ThesisValidation.validateStudentId("ab", true)).isNotNull();
        assertThat(ThesisValidation.validateStudentId("STU12345", true)).isNull();
    }

    @Test
    void validateDegreeAgainstAllowedList() {
        List<String> degrees = List.of("Bachelor", "Master", "PhD");

        assertThat(ThesisValidation.validateDegree("Master", true, degrees)).isNull();
        assertThat(ThesisValidation.validateDegree("Diploma", true, degrees)).isNotNull();
    }

    @Test
    void validateAllDateChronologyDetectsEndBeforeStart() {
        LocalDate start = LocalDate.of(2024, 6, 1);
        LocalDate end = LocalDate.of(2024, 1, 1);

        List<String> errors = ThesisValidation.validateAllDateChronology(
            start, end, null, null, null, null, null, null, null, null
        );

        assertThat(errors).isNotEmpty();
    }

    @Test
    void validateExtensionDateRangeRequiresExtension2AfterExtension1() {
        LocalDate extension1 = LocalDate.of(2024, 8, 1);
        LocalDate extension2 = LocalDate.of(2024, 7, 1);

        assertThat(ThesisValidation.validateExtensionDateRange(extension1, extension2)).isNotNull();
        assertThat(ThesisValidation.validateExtensionDateRange(extension1, extension1.plusDays(7))).isNull();
    }

    @Test
    void fieldValidators_rejectInvalidSamples() {
        assertThat(ThesisValidation.validateStudentId("x", true)).isNotNull();
        assertThat(ThesisValidation.validateUniversityEmail("not-an-email", true)).isNotNull();
        assertThat(ThesisValidation.validatePrivateEmail("also-bad", false)).isNotNull();
        assertThat(ThesisValidation.validatePhone("12", false)).isNotNull();
        assertThat(ThesisValidation.validateTitle("short", true)).isNotNull();
        assertThat(ThesisValidation.validateDateOfBirth(LocalDate.now().plusDays(1), true)).isNotNull();
        assertThat(ThesisValidation.validateSubmittedDate(LocalDate.now().plusDays(2), false)).isNotNull();
    }

    @Test
    void dropdownValidators_enforceAllowedValues() {
        List<String> examiners = List.of("Prof. Dr. John Smith");
        assertThat(ThesisValidation.validateExaminer("Unknown", true, examiners)).isNotNull();
        assertThat(ThesisValidation.validateReviewer("Unknown", true, examiners)).isNotNull();
        assertThat(ThesisValidation.validateFieldOfStudy("Unknown", true, List.of("Computer Science"))).isNotNull();
        assertThat(ThesisValidation.validatePreferredLanguage("XX", true, List.of("DE"))).isNotNull();
    }

    @Test
    void fieldValidators_acceptValidSamples() {
        List<String> degrees = List.of("Master");
        assertThat(ThesisValidation.validateStudentId("STU12345", true)).isNull();
        assertThat(ThesisValidation.validateFirstName("Anna", true)).isNull();
        assertThat(ThesisValidation.validateSurname("Schmidt", true)).isNull();
        assertThat(ThesisValidation.validateUniversityEmail("a@uni-marburg.de", true)).isNull();
        assertThat(ThesisValidation.validatePrivateEmail(null, false)).isNull();
        assertThat(ThesisValidation.validatePhone(null, false)).isNull();
        assertThat(ThesisValidation.validateDegree("Master", true, degrees)).isNull();
        assertThat(ThesisValidation.validateTitle(
            "An analysis of thesis management systems in universities", true)).isNull();
        assertThat(ThesisValidation.validateStartDate(LocalDate.now(), true)).isNull();
        assertThat(ThesisValidation.validateSubmittedDate(LocalDate.now().minusDays(1), false)).isNull();
    }
}
