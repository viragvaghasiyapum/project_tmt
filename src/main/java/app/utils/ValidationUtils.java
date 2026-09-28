package app.utils;

import java.time.LocalDate;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Utility class for input validation and sanitization
 */
public class ValidationUtils {
    
    // Email validation pattern (RFC 5322 simplified)
    private static final Pattern EMAIL_PATTERN = Pattern.compile(
        "^[a-zA-Z0-9_+&*-]+(?:\\.[a-zA-Z0-9_+&*-]+)*@(?:[a-zA-Z0-9-]+\\.)+[a-zA-Z]{2,7}$"
    );
    
    // Phone number pattern (international format, flexible)
    private static final Pattern PHONE_PATTERN = Pattern.compile(
        "^[+]?[(]?[0-9]{1,4}[)]?[-\\s./0-9]*$"
    );
    
    // Student ID pattern (alphanumeric with optional dashes/underscores)
    // Supports international alphanumeric characters
    private static final Pattern STUDENT_ID_PATTERN = Pattern.compile(
        "^[\\p{L}\\p{N}_-]{3,50}$", Pattern.UNICODE_CHARACTER_CLASS
    );
    
    // Include combining marks, common Unicode apostrophes/hyphens, and script joiners.
    private static final Pattern NAME_PATTERN = Pattern.compile(
        "^[\\p{L}\\p{M}\\p{Zs}\\p{Pd}.'\\u2019\\u02BC\\u00B7\\u30FB\\u200C\\u200D]{1,100}$",
        Pattern.UNICODE_CHARACTER_CLASS
    );
    
    /**
     * Sanitize input by trimming whitespace and removing potentially harmful characters.
     * Preserves European language characters (German: ä,ö,ü,ß; French: é,è,à,ç; Spanish: ñ,á; etc.)
     */
    public static String sanitize(String input) {
        if (input == null) {
            return "";
        }
        
        // Trim whitespace
        String sanitized = input.trim();
        
        // Remove control characters except newlines and tabs (for text areas)
        // This preserves all Unicode letters and European special characters
        sanitized = sanitized.replaceAll("[\\p{Cntrl}&&[^\n\t\r]]", "");
        
        // Remove zero-width space and BOM; keep ZWNJ/ZWJ used by several scripts.
        sanitized = sanitized.replaceAll("[\u200B\uFEFF]", "");
        
        return sanitized;
    }
    
    /**
     * Sanitize and normalize email address
     */
    public static String sanitizeEmail(String email) {
        if (email == null) {
            return "";
        }
        // Trim, lowercase, and remove whitespace
        return email.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", "");
    }
    
    /**
     * Sanitize phone number (keep only digits, plus, parentheses, spaces, and hyphens)
     */
    public static String sanitizePhone(String phone) {
        if (phone == null) {
            return "";
        }
        // Keep only valid phone characters
        return phone.trim().replaceAll("[^0-9+()\\s-]", "");
    }
    
    /**
     * Validate email address format
     */
    public static boolean isValidEmail(String email) {
        if (email == null || email.trim().isEmpty()) {
            return false;
        }
        String sanitized = sanitizeEmail(email);
        return EMAIL_PATTERN.matcher(sanitized).matches();
    }
    
    /**
     * Validate phone number format
     */
    public static boolean isValidPhone(String phone) {
        if (phone == null || phone.trim().isEmpty()) {
            return true; // Phone is optional
        }
        String sanitized = sanitizePhone(phone);
        if (sanitized.isEmpty()) {
            return false;
        }
        return PHONE_PATTERN.matcher(sanitized).matches() && sanitized.length() >= 7;
    }
    
    /**
     * Validate student ID format
     */
    public static boolean isValidStudentId(String studentId) {
        if (studentId == null || studentId.trim().isEmpty()) {
            return false;
        }
        return STUDENT_ID_PATTERN.matcher(studentId.trim()).matches();
    }
    
    /**
     * Validate name format (first name, surname, birth place, etc.)
     */
    public static boolean isValidName(String name) {
        if (name == null || name.trim().isEmpty()) {
            return false;
        }
        String trimmed = name.trim();
        return NAME_PATTERN.matcher(trimmed).matches()
            && trimmed.codePoints().anyMatch(Character::isLetter);
    }
    
    /**
     * Validate date is not in the future (for DOB)
     */
    public static boolean isValidPastDate(LocalDate date) {
        if (date == null) {
            return false;
        }
        return !date.isAfter(LocalDate.now());
    }
    
    /**
     * Validate date is not in the past (for thesis dates)
     */
    public static boolean isValidFutureOrTodayDate(LocalDate date) {
        if (date == null) {
            return false;
        }
        return !date.isBefore(LocalDate.now());
    }
    
    /**
     * Validate date range (start date must be before or equal to end date)
     */
    public static boolean isValidDateRange(LocalDate startDate, LocalDate endDate) {
        if (startDate == null || endDate == null) {
            return true; // Let required field validation handle nulls
        }
        return !startDate.isAfter(endDate);
    }
    
    /**
     * Validate thesis title (non-empty, reasonable length)
     */
    public static boolean isValidThesisTitle(String title) {
        if (title == null || title.trim().isEmpty()) {
            return false;
        }
        String trimmed = title.trim();
        return trimmed.length() >= 10 && trimmed.length() <= 500;
    }
    
    /**
     * Validate text field is not empty after sanitization
     */
    public static boolean isNotEmpty(String text) {
        return text != null && !sanitize(text).isEmpty();
    }
    
    /**
     * Validate maximum length
     */
    public static boolean isWithinMaxLength(String text, int maxLength) {
        if (text == null) {
            return true;
        }
        return text.trim().length() <= maxLength;
    }
    
    /**
     * Check if string contains only alphanumeric characters and allowed special chars
     */
    public static boolean isAlphanumericWithSpecialChars(String text, String allowedChars) {
        if (text == null || text.isEmpty()) {
            return true;
        }
        String pattern = "^[a-zA-Z0-9" + Pattern.quote(allowedChars) + "]*$";
        return text.matches(pattern);
    }
    
    /**
     * Validate postal address format (basic check)
     */
    public static boolean isValidPostalAddress(String address) {
        if (address == null || address.trim().isEmpty()) {
            return true; // Address is optional
        }
        String trimmed = address.trim();
        return trimmed.length() >= 5 && trimmed.length() <= 200;
    }
}
