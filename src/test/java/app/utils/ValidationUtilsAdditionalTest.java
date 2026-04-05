package app.utils;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ValidationUtilsAdditionalTest {

    @Test
    void phone_name_alnum_and_postal_validations_cover_remaining_paths() {
        assertEquals("+49 (123) 45-67 ", ValidationUtils.sanitizePhone(" +49 (123) 45-67 abc "));

        assertTrue(ValidationUtils.isValidPhone(null));
        assertTrue(ValidationUtils.isValidPhone("+49 123 4567"));
        assertFalse(ValidationUtils.isValidPhone("12"));

        assertTrue(ValidationUtils.isValidName("José Álvarez"));
        assertFalse(ValidationUtils.isValidName("A"));

        assertTrue(ValidationUtils.isAlphanumericWithSpecialChars("ABC-123_", "-_"));
        assertFalse(ValidationUtils.isAlphanumericWithSpecialChars("ABC$123", "-_"));

        assertTrue(ValidationUtils.isValidPostalAddress(null));
        assertTrue(ValidationUtils.isValidPostalAddress("Main Street 1"));
        assertFalse(ValidationUtils.isValidPostalAddress("abc"));
    }
}
