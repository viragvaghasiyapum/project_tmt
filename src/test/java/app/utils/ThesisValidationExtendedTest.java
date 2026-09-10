package app.utils;

import app.entities.Thesis;
import app.services.DataInitializationService;
import app.support.DatabaseIntegrationTest;
import app.support.TestThesisFactory;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ThesisValidationExtendedTest extends DatabaseIntegrationTest {

    @BeforeAll
    void ensureDropdowns() {
        new DataInitializationService().initializeDefaultData();
    }

    @Test
    void validateThesisData_acceptsFullyValidRecord() {
        Thesis thesis = TestThesisFactory.validThesis("VAL01");
        ThesisValidation.sanitizeThesis(thesis);

        List<String> errors = ThesisValidation.validateThesisData(thesis);
        assertThat(errors).isEmpty();
    }

    @Test
    void validateThesisData_reportsMissingRequiredFields() {
        Thesis thesis = new Thesis();
        List<String> errors = ThesisValidation.validateThesisData(thesis);
        assertThat(errors).isNotEmpty();
    }

    @Test
    void validateThesisData_rejectsUnknownDropdownValues() {
        Thesis thesis = TestThesisFactory.validThesis("VAL03");
        thesis.setDegree("NotARealDegree");
        ThesisValidation.sanitizeThesis(thesis);

        List<String> errors = ThesisValidation.validateThesisData(thesis);
        assertThat(errors).isNotEmpty();
    }

    @Test
    void sanitizeThesis_normalizesEmailsAndOptionalFields() {
        Thesis thesis = TestThesisFactory.validThesis("VAL02");
        thesis.setPrivateEmail("  ");
        thesis.setPhone("  ");
        thesis.setPreferredLang("");

        ThesisValidation.sanitizeThesis(thesis);

        assertThat(thesis.getUniEmail()).doesNotContain(" ");
        assertThat(thesis.getPrivateEmail()).isNull();
        assertThat(thesis.getPhone()).isNull();
        assertThat(thesis.getPreferredLang()).isEqualTo("DE");
    }

    @Test
    void chronologyValidators_coverOptionalMilestones() {
        LocalDate start = LocalDate.of(2024, 1, 1);
        LocalDate submitted = LocalDate.of(2024, 6, 1);
        LocalDate reviewReceived = LocalDate.of(2024, 7, 1);
        LocalDate defense = LocalDate.of(2024, 8, 1);
        LocalDate completion = LocalDate.of(2024, 9, 1);
        LocalDate certificate = LocalDate.of(2024, 10, 1);

        assertThat(ThesisValidation.validateFirstReviewDeadlineChronology(start, submitted, LocalDate.of(2024, 7, 15)))
            .isNull();
        assertThat(ThesisValidation.validateFirstReviewReceivedChronology(start, submitted, reviewReceived))
            .isNull();
        assertThat(ThesisValidation.validateDefenseDateChronology(start, submitted, reviewReceived, defense))
            .isNull();
        assertThat(ThesisValidation.validateDegreeCompletionDateChronology(start, submitted, defense, completion))
            .isNull();
        assertThat(ThesisValidation.validateCertificateIssueDateChronology(start, submitted, completion, certificate))
            .isNull();
    }

    @Test
    void inlineEditValidators_detectInvalidChanges() {
        LocalDate start = LocalDate.of(2024, 1, 1);
        LocalDate end = LocalDate.of(2024, 6, 1);

        assertThat(ThesisValidation.validateEndDateWithExistingStartDate(start, LocalDate.of(2023, 12, 1)))
            .isNotNull();
        assertThat(ThesisValidation.validateStartDateWithExistingEndDate(LocalDate.of(2024, 7, 1), end))
            .isNotNull();
    }

    @Test
    void postalAndTitleValidators() {
        assertThat(ValidationUtils.isValidPostalAddress("12345 Marburg")).isTrue();
        assertThat(ValidationUtils.isValidFutureOrTodayDate(LocalDate.now().plusDays(1))).isTrue();
        assertThat(ValidationUtils.isWithinMaxLength("short", 10)).isTrue();
        assertThat(ValidationUtils.isAlphanumericWithSpecialChars("abc-123", "-_")).isTrue();
    }
}
