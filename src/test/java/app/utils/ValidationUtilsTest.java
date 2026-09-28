package app.utils;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class ValidationUtilsTest {

    @Test
    void sanitizeTrimsAndRemovesControlCharacters() {
        assertThat(ValidationUtils.sanitize("  hello\u0007  ")).isEqualTo("hello");
    }

    @Test
    void sanitizeEmailLowercasesAndStripsSpaces() {
        assertThat(ValidationUtils.sanitizeEmail("  Max@Uni-Marburg.DE  "))
            .isEqualTo("max@uni-marburg.de");
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "student@uni-marburg.de",
        "max.mustermann@stud.uni-marburg.de"
    })
    void acceptsValidEmails(String email) {
        assertThat(ValidationUtils.isValidEmail(email)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"not-an-email", "@missing-local.com", "missing-at.com"})
    void rejectsInvalidEmails(String email) {
        assertThat(ValidationUtils.isValidEmail(email)).isFalse();
    }

    @Test
    void acceptsUnicodeNames() {
        assertThat(ValidationUtils.isValidName("Müller")).isTrue();
        assertThat(ValidationUtils.isValidName("François")).isTrue();
        assertThat(ValidationUtils.isValidName("Çağla")).isTrue();
        assertThat(ValidationUtils.isValidName("İpek Şahin")).isTrue();
        assertThat(ValidationUtils.isValidName("N\u0067\u0075\u0079\u0065\u0302\u0303n")).isTrue();
        assertThat(ValidationUtils.isValidName("O’Connor")).isTrue();
        assertThat(ValidationUtils.isValidName("A. R. Rahman")).isTrue();
        assertThat(ValidationUtils.isValidName("Ana·María")).isTrue();
        assertThat(ValidationUtils.isValidName("李")).isTrue();
        assertThat(ValidationUtils.isValidName("नाम")).isTrue();
        assertThat(ValidationUtils.isValidName("क्‍ष")).isTrue();
        assertThat(ValidationUtils.isValidName("😀")).isFalse();
        assertThat(ValidationUtils.sanitize("क्‍ष")).isEqualTo("क्‍ष");
    }

    @Test
    void validatesStudentIdPattern() {
        assertThat(ValidationUtils.isValidStudentId("abc123")).isTrue();
        assertThat(ValidationUtils.isValidStudentId("ab")).isFalse();
    }

    @Test
    void optionalPhoneIsValidWhenEmpty() {
        assertThat(ValidationUtils.isValidPhone(null)).isTrue();
        assertThat(ValidationUtils.isValidPhone("")).isTrue();
    }

    @Test
    void validatesThesisTitleLength() {
        assertThat(ValidationUtils.isValidThesisTitle("short")).isFalse();
        assertThat(ValidationUtils.isValidThesisTitle("A sufficiently long thesis title for validation"))
            .isTrue();
    }

    @Test
    void validatesDateRange() {
        LocalDate start = LocalDate.of(2024, 1, 1);
        LocalDate end = LocalDate.of(2024, 6, 1);
        assertThat(ValidationUtils.isValidDateRange(start, end)).isTrue();
        assertThat(ValidationUtils.isValidDateRange(end, start)).isFalse();
    }

    @Test
    void sanitizesPhoneAndOptionalFields() {
        assertThat(ValidationUtils.sanitizePhone("+49 (6421) 12345")).contains("6421");
        assertThat(ValidationUtils.isNotEmpty("  x  ")).isTrue();
        assertThat(ValidationUtils.isWithinMaxLength("hello", 10)).isTrue();
        assertThat(ValidationUtils.isValidPostalAddress("35037 Marburg")).isTrue();
        assertThat(ValidationUtils.isValidPastDate(LocalDate.now().minusDays(1))).isTrue();
        assertThat(ValidationUtils.isValidFutureOrTodayDate(LocalDate.now())).isTrue();
    }
}
