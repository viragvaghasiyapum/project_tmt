package app.utils;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class ValidationUtilsTest {

    @Test
    void sanitize_removesControlAndInvisibleCharacters() {
        String input = "  Hello\u0007\u200B World\n  ";

        String result = ValidationUtils.sanitize(input);

        assertEquals("Hello World", result);
    }

    @Test
    void sanitizeEmail_trimsLowersAndRemovesSpaces() {
        String result = ValidationUtils.sanitizeEmail("  STUDENT .TEST @UNI.DE  ");

        assertEquals("student.test@uni.de", result);
    }

    @Test
    void emailValidation_handlesValidAndInvalidValues() {
        assertTrue(ValidationUtils.isValidEmail("john.doe@example.com"));
        assertFalse(ValidationUtils.isValidEmail("john.doe@"));
        assertFalse(ValidationUtils.isValidEmail(""));
        assertFalse(ValidationUtils.isValidEmail(null));
    }

    @Test
    void studentIdValidation_supportsUnicodeAndRejectsShort() {
        assertTrue(ValidationUtils.isValidStudentId("äÖß-123"));
        assertFalse(ValidationUtils.isValidStudentId("ab"));
    }

    @Test
    void dateValidation_checksPastFutureAndRanges() {
        LocalDate today = LocalDate.now();

        assertTrue(ValidationUtils.isValidPastDate(today.minusDays(1)));
        assertFalse(ValidationUtils.isValidPastDate(today.plusDays(1)));

        assertTrue(ValidationUtils.isValidFutureOrTodayDate(today));
        assertFalse(ValidationUtils.isValidFutureOrTodayDate(today.minusDays(1)));

        assertTrue(ValidationUtils.isValidDateRange(today, today.plusDays(10)));
        assertFalse(ValidationUtils.isValidDateRange(today.plusDays(10), today));
    }

    @Test
    void thesisAndTextValidation_appliesLengthRules() {
        assertTrue(ValidationUtils.isValidThesisTitle("A sufficiently long thesis title"));
        assertFalse(ValidationUtils.isValidThesisTitle("Too short"));

        assertTrue(ValidationUtils.isNotEmpty("  value  "));
        assertFalse(ValidationUtils.isNotEmpty("  \u0007\u200B  "));

        assertTrue(ValidationUtils.isWithinMaxLength("abcd", 5));
        assertFalse(ValidationUtils.isWithinMaxLength("abcdef", 5));
    }
}
