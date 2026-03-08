package app.utils;

import app.services.ThesisService;
import app.config.LogManager;
import app.config.HibernateUtil;
import org.hibernate.Session;

import java.time.LocalDate;

/**
 * Centralized validation logic for thesis and student data.
 * Used by both AddEditThesisDialog and ThesisGridController for consistent validation.
 */
public class ThesisValidation {
    
    // ========== Student Field Validations ==========
    
    /**
     * Validate student ID field.
     * @return null if valid, error message otherwise
     */
    public static String validateStudentId(String studentId, boolean isRequired) {
        String sanitized = ValidationUtils.sanitize(studentId);
        if (!ValidationUtils.isNotEmpty(sanitized)) {
            return isRequired ? "Student ID is required" : null;
        }
        if (!ValidationUtils.isValidStudentId(sanitized)) {
            return "Student ID format is invalid";
        }
        return null;
    }
    
    /**
     * Validate student first name field.
     * @return null if valid, error message otherwise
     */
    public static String validateFirstName(String firstName, boolean isRequired) {
        String sanitized = ValidationUtils.sanitize(firstName);
        if (!ValidationUtils.isNotEmpty(sanitized)) {
            return isRequired ? "Student First Name is required" : null;
        }
        if (!ValidationUtils.isValidName(sanitized)) {
            return "Student First Name format is invalid";
        }
        return null;
    }
    
    /**
     * Validate student surname field.
     * @return null if valid, error message otherwise
     */
    public static String validateSurname(String surname, boolean isRequired) {
        String sanitized = ValidationUtils.sanitize(surname);
        if (!ValidationUtils.isNotEmpty(sanitized)) {
            return isRequired ? "Student Surname is required" : null;
        }
        if (!ValidationUtils.isValidName(sanitized)) {
            return "Student Surname format is invalid";
        }
        return null;
    }
    
    /**
     * Validate university email field.
     * @return null if valid, error message otherwise
     */
    public static String validateUniversityEmail(String email, boolean isRequired) {
        String sanitized = ValidationUtils.sanitizeEmail(email);
        if (!ValidationUtils.isNotEmpty(sanitized)) {
            return isRequired ? "Student University Email is required" : null;
        }
        if (!ValidationUtils.isValidEmail(sanitized)) {
            return "Student University Email must be a valid email address";
        }
        return null;
    }
    
    /**
     * Validate private email field.
     * @return null if valid, error message otherwise
     */
    public static String validatePrivateEmail(String email, boolean isRequired) {
        String sanitized = ValidationUtils.sanitizeEmail(email);
        if (!ValidationUtils.isNotEmpty(sanitized)) {
            return isRequired ? "Student Private Email is required" : null;
        }
        if (!ValidationUtils.isValidEmail(sanitized)) {
            return "Student Private Email must be a valid email address";
        }
        return null;
    }
    
    /**
     * Validate phone field.
     * @return null if valid, error message otherwise
     */
    public static String validatePhone(String phone, boolean isRequired) {
        String sanitized = ValidationUtils.sanitizePhone(phone);
        if (!ValidationUtils.isNotEmpty(sanitized)) {
            return isRequired ? "Student Phone is required" : null;
        }
        if (!ValidationUtils.isValidPhone(sanitized)) {
            return "Student Phone number format is invalid";
        }
        return null;
    }
    
    /**
     * Validate degree field.
     * @return null if valid, error message otherwise
     */
    public static String validateDegree(String degree, boolean isRequired) {
        String sanitized = ValidationUtils.sanitize(degree);
        if (!ValidationUtils.isNotEmpty(sanitized)) {
            return isRequired ? "Student Degree is required" : null;
        }
        return null;
    }
    
    /**
     * Validate field of study field.
     * @return null if valid, error message otherwise
     */
    public static String validateFieldOfStudy(String fieldOfStudy, boolean isRequired) {
        String sanitized = ValidationUtils.sanitize(fieldOfStudy);
        if (!ValidationUtils.isNotEmpty(sanitized)) {
            return isRequired ? "Student Field of Study is required" : null;
        }
        return null;
    }
    
    /**
     * Validate examination regulations field.
     * @return null if valid, error message otherwise
     */
    public static String validateExaminationRegulations(String examRegulations, boolean isRequired) {
        String sanitized = ValidationUtils.sanitize(examRegulations);
        if (!ValidationUtils.isNotEmpty(sanitized)) {
            return isRequired ? "Student Examination Regulations is required" : null;
        }
        return null;
    }
    
    /**
     * Validate date of birth field.
     * @return null if valid, error message otherwise
     */
    public static String validateDateOfBirth(LocalDate dob, boolean isRequired) {
        if (dob == null) {
            return isRequired ? "Student Date of Birth is required" : null;
        }
        if (!ValidationUtils.isValidPastDate(dob)) {
            return "Student Date of Birth cannot be in the future";
        }
        return null;
    }
    
    /**
     * Validate birth place field.
     * @return null if valid, error message otherwise
     */
    public static String validateBirthPlace(String birthPlace, boolean isRequired) {
        String sanitized = ValidationUtils.sanitize(birthPlace);
        if (!ValidationUtils.isNotEmpty(sanitized)) {
            return isRequired ? "Student Birth Place is required" : null;
        }
        if (!ValidationUtils.isValidName(sanitized)) {
            return "Student Birth Place format is invalid";
        }
        return null;
    }
    
    // ========== Thesis Field Validations ==========
    
    /**
     * Validate thesis title field.
     * @return null if valid, error message otherwise
     */
    public static String validateTitle(String title, boolean isRequired) {
        String sanitized = ValidationUtils.sanitize(title);
        if (!ValidationUtils.isNotEmpty(sanitized)) {
            return isRequired ? "Thesis Title is required" : null;
        }
        if (!ValidationUtils.isValidThesisTitle(sanitized)) {
            return "Thesis Title must be between 10 and 500 characters";
        }
        return null;
    }
    
    /**
     * Validate examiner field.
     * @return null if valid, error message otherwise
     */
    public static String validateExaminer(String examiner, boolean isRequired) {
        String sanitized = ValidationUtils.sanitize(examiner);
        if (!ValidationUtils.isNotEmpty(sanitized)) {
            return isRequired ? "Examiner is required" : null;
        }
        return null;
    }
    
    /**
     * Validate reviewer field.
     * @return null if valid, error message otherwise
     */
    public static String validateReviewer(String reviewer, boolean isRequired) {
        String sanitized = ValidationUtils.sanitize(reviewer);
        if (!ValidationUtils.isNotEmpty(sanitized)) {
            return isRequired ? "Reviewer is required" : null;
        }
        return null;
    }
    
    /**
     * Validate start date field.
     * @return null if valid, error message otherwise
     */
    public static String validateStartDate(LocalDate startDate, boolean isRequired) {
        if (startDate == null) {
            return isRequired ? "Start Date is required" : null;
        }
        // Start date can be in the past, present, or future (planned thesis)
        return null;
    }
    
    /**
     * Validate end date field.
     * @return null if valid, error message otherwise
     */
    public static String validateEndDate(LocalDate endDate, boolean isRequired) {
        if (endDate == null) {
            return isRequired ? "End Date is required" : null;
        }
        // End date can be in the past, present, or future (planned thesis)
        return null;
    }
    
    /**
     * Validate submitted date field.
     * @return null if valid, error message otherwise
     */
    public static String validateSubmittedDate(LocalDate submittedDate, boolean isRequired) {
        if (submittedDate == null) {
            return isRequired ? "Submitted Date is required" : null;
        }
        if (!ValidationUtils.isValidPastDate(submittedDate)) {
            return "Submitted date cannot be in the future";
        }
        return null;
    }
    
    /**
     * Validate preferred language field.
     * @return null if valid, error message otherwise
     */
    public static String validatePreferredLanguage(String language, boolean isRequired) {
        String sanitized = ValidationUtils.sanitize(language);
        if (!ValidationUtils.isNotEmpty(sanitized)) {
            return isRequired ? "Preferred Language is required" : null;
        }
        return null;
    }
    
    // ========== Date Range Validations ==========
    
    /**
     * Validate start date and end date range.
     * @return null if valid, error message otherwise
     */
    public static String validateStartEndDateRange(LocalDate startDate, LocalDate endDate) {
        if (startDate == null || endDate == null) {
            return null; // Individual field validation handles nulls
        }
        if (!ValidationUtils.isValidDateRange(startDate, endDate)) {
            return "End Date must be after or equal to Start Date";
        }
        return null;
    }
    
    /**
     * Validate start date and submitted date range.
     * @return null if valid, error message otherwise
     */
    public static String validateStartSubmittedDateRange(LocalDate startDate, LocalDate submittedDate) {
        if (startDate == null || submittedDate == null) {
            return null; // Individual field validation handles nulls
        }
        if (!ValidationUtils.isValidDateRange(startDate, submittedDate)) {
            return "Submitted Date cannot be before Start Date";
        }
        return null;
    }
    
    /**
     * Validate start date when end date is already set (for inline editing).
     * @return null if valid, error message otherwise
     */
    public static String validateStartDateWithExistingEndDate(LocalDate newStartDate, LocalDate existingEndDate) {
        if (newStartDate == null || existingEndDate == null) {
            return null;
        }
        if (!ValidationUtils.isValidDateRange(newStartDate, existingEndDate)) {
            return "Start date must be before end date";
        }
        return null;
    }
    
    /**
     * Validate end date when start date is already set (for inline editing).
     * @return null if valid, error message otherwise
     */
    public static String validateEndDateWithExistingStartDate(LocalDate existingStartDate, LocalDate newEndDate) {
        if (existingStartDate == null || newEndDate == null) {
            return null;
        }
        if (!ValidationUtils.isValidDateRange(existingStartDate, newEndDate)) {
            return "End date must be after start date";
        }
        return null;
    }
    
    /**
     * Validate submitted date when start date is already set (for inline editing).
     * @return null if valid, error message otherwise
     */
    public static String validateSubmittedDateWithExistingStartDate(LocalDate existingStartDate, LocalDate newSubmittedDate) {
        if (existingStartDate == null || newSubmittedDate == null) {
            return null;
        }
        if (newSubmittedDate.isBefore(existingStartDate)) {
            return "Submitted date cannot be before start date";
        }
        return null;
    }
    
    // ========== Comprehensive Date Chronology Validations ==========
    
    /**
     * Validate first review deadline chronology.
     * Rules: start_date < first_review_deadline AND first_review_deadline > submitted_date
     */
    public static String validateFirstReviewDeadlineChronology(LocalDate startDate, LocalDate submittedDate, LocalDate firstReviewDeadline) {
        if (firstReviewDeadline == null) {
            return null; // Optional field
        }
        
        if (startDate != null && firstReviewDeadline.isBefore(startDate)) {
            return "First Review Deadline cannot be before Start Date";
        }
        
        if (submittedDate != null && firstReviewDeadline.isBefore(submittedDate)) {
            return "First Review Deadline cannot be before Submitted Date";
        }
        
        return null;
    }
    
    /**
     * Validate first review received date chronology.
     * Rules: start_date < first_review_received AND first_review_received > submitted_date
     */
    public static String validateFirstReviewReceivedChronology(LocalDate startDate, LocalDate submittedDate, LocalDate firstReviewReceived) {
        if (firstReviewReceived == null) {
            return null; // Optional field
        }
        
        if (startDate != null && firstReviewReceived.isBefore(startDate)) {
            return "First Review Received Date cannot be before Start Date";
        }
        
        if (submittedDate != null && firstReviewReceived.isBefore(submittedDate)) {
            return "First Review Received Date cannot be before Submitted Date";
        }
        
        return null;
    }
    
    /**
     * Validate defense date chronology.
     * Rules: start_date < defense_date, defense_date > submitted_date, defense_date > first_review_received
     */
    public static String validateDefenseDateChronology(LocalDate startDate, LocalDate submittedDate, 
                                                       LocalDate firstReviewReceived, LocalDate defenseDate) {
        if (defenseDate == null) {
            return null; // Optional field
        }
        
        if (startDate != null && defenseDate.isBefore(startDate)) {
            return "Defense Date cannot be before Start Date";
        }
        
        if (submittedDate != null && defenseDate.isBefore(submittedDate)) {
            return "Defense Date cannot be before Submitted Date";
        }
        
        if (firstReviewReceived != null && defenseDate.isBefore(firstReviewReceived)) {
            return "Defense Date cannot be before First Review Received Date";
        }
        
        return null;
    }
    
    /**
     * Validate degree completion date chronology.
     * Rules: start_date < degree_completion_date, degree_completion_date > submitted_date, degree_completion_date > defense_date
     */
    public static String validateDegreeCompletionDateChronology(LocalDate startDate, LocalDate submittedDate, 
                                                                LocalDate defenseDate, LocalDate degreeCompletionDate) {
        if (degreeCompletionDate == null) {
            return null; // Optional field
        }
        
        if (startDate != null && degreeCompletionDate.isBefore(startDate)) {
            return "Degree Completion Date cannot be before Start Date";
        }
        
        if (submittedDate != null && degreeCompletionDate.isBefore(submittedDate)) {
            return "Degree Completion Date cannot be before Submitted Date";
        }
        
        if (defenseDate != null && degreeCompletionDate.isBefore(defenseDate)) {
            return "Degree Completion Date cannot be before Defense Date";
        }
        
        return null;
    }
    
    /**
     * Validate certificate issue date chronology.
     * Rules: start_date < certificate_issue_date, certificate_issue_date > submitted_date, certificate_issue_date > degree_completion_date
     */
    public static String validateCertificateIssueDateChronology(LocalDate startDate, LocalDate submittedDate, 
                                                                LocalDate degreeCompletionDate, LocalDate certificateIssueDate) {
        if (certificateIssueDate == null) {
            return null; // Optional field
        }
        
        if (startDate != null && certificateIssueDate.isBefore(startDate)) {
            return "Certificate Issue Date cannot be before Start Date";
        }
        
        if (submittedDate != null && certificateIssueDate.isBefore(submittedDate)) {
            return "Certificate Issue Date cannot be before Submitted Date";
        }
        
        if (degreeCompletionDate != null && certificateIssueDate.isBefore(degreeCompletionDate)) {
            return "Certificate Issue Date cannot be before Degree Completion Date";
        }
        
        return null;
    }
    
    /**
     * Comprehensive validation for all thesis date chronology rules.
     * Call this method to validate all date relationships at once.
     * 
     * @return List of error messages, empty if all validations pass
     */
    public static java.util.List<String> validateAllDateChronology(
            LocalDate startDate, 
            LocalDate endDate,
            LocalDate submittedDate,
            LocalDate firstReviewDeadline,
            LocalDate firstReviewReceived,
            LocalDate defenseDate,
            LocalDate degreeCompletionDate,
            LocalDate certificateIssueDate) {
        
        java.util.List<String> errors = new java.util.ArrayList<>();
        
        // Basic date range validations
        String startEndError = validateStartEndDateRange(startDate, endDate);
        if (startEndError != null) errors.add(startEndError);
        
        String startSubmittedError = validateStartSubmittedDateRange(startDate, submittedDate);
        if (startSubmittedError != null) errors.add(startSubmittedError);
        
        // Chronology validations
        String reviewDeadlineError = validateFirstReviewDeadlineChronology(startDate, submittedDate, firstReviewDeadline);
        if (reviewDeadlineError != null) errors.add(reviewDeadlineError);
        
        String reviewReceivedError = validateFirstReviewReceivedChronology(startDate, submittedDate, firstReviewReceived);
        if (reviewReceivedError != null) errors.add(reviewReceivedError);
        
        String defenseError = validateDefenseDateChronology(startDate, submittedDate, firstReviewReceived, defenseDate);
        if (defenseError != null) errors.add(defenseError);
        
        String degreeCompletionError = validateDegreeCompletionDateChronology(startDate, submittedDate, defenseDate, degreeCompletionDate);
        if (degreeCompletionError != null) errors.add(degreeCompletionError);
        
        String certificateError = validateCertificateIssueDateChronology(startDate, submittedDate, degreeCompletionDate, certificateIssueDate);
        if (certificateError != null) errors.add(certificateError);
        
        return errors;
    }
    
    // ========== Duplicate Check ==========
    
    /**
     * Check if a thesis with the same combination of student_id, degree, field_of_study, and submitted_date already exists.
     * This is used to prevent duplicate thesis records.
     * 
     * @param studentId The student ID
     * @param degree The degree program
     * @param fieldOfStudy The field of study
     * @param submittedDate The submission date (can be null)
     * @param excludeThesisId The thesis ID to exclude from the check (for edit mode), can be null for new records
     * @return true if a duplicate exists, false otherwise
     */
    public static boolean existsDuplicate(String studentId, String degree, String fieldOfStudy, LocalDate submittedDate, Long excludeThesisId) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            StringBuilder hql = new StringBuilder("SELECT 1 FROM Thesis t WHERE t.studentId = :studentId AND t.degree = :degree AND t.fieldOfStudy = :fieldOfStudy");
            
            if (submittedDate != null) {
                hql.append(" AND t.submittedDate = :submittedDate");
            } else {
                hql.append(" AND t.submittedDate IS NULL");
            }
            
            if (excludeThesisId != null) {
                hql.append(" AND t.id != :excludeId");
            }
            
            var query = session.createQuery(hql.toString(), Integer.class)
                .setParameter("studentId", studentId)
                .setParameter("degree", degree)
                .setParameter("fieldOfStudy", fieldOfStudy)
                .setMaxResults(1);  // Stop at first match - much faster
            
            if (submittedDate != null) {
                query.setParameter("submittedDate", submittedDate);
            }
            
            if (excludeThesisId != null) {
                query.setParameter("excludeId", excludeThesisId);
            }
            
            return query.uniqueResultOptional().isPresent();
        } catch (Exception e) {
            LogManager.logSystemError("Error checking for duplicate thesis: ", e);
            LogManager.logSystemError("Unexpected error", e);
            return false;
        }
    }
    
    /**
     * Check for duplicate thesis based on studentId, degree, fieldOfStudy, and submittedDate.
     * Used for both add and edit modes.
     * @param studentId Student ID
     * @param degree Degree program
     * @param fieldOfStudy Field of study
     * @param submittedDate Submitted date (can be null)
     * @param excludeThesisId Thesis ID to exclude from check (for edit mode), null for new thesis
     * @param thesisService Service to check for duplicates (kept for backward compatibility, not used)
     * @return null if no duplicate, error message otherwise
     */
    public static String checkDuplicateThesis(String studentId, String degree, String fieldOfStudy, 
                                               LocalDate submittedDate, Long excludeThesisId, 
                                               ThesisService thesisService) {
        if (!ValidationUtils.isNotEmpty(studentId) || !ValidationUtils.isNotEmpty(degree) 
            || !ValidationUtils.isNotEmpty(fieldOfStudy)) {
            return null; // Individual field validation handles empty values
        }
        
        boolean exists = existsDuplicate(studentId, degree, fieldOfStudy, submittedDate, excludeThesisId);
        if (exists) {
            return "A thesis with this Student ID, Degree, Field of Study, and Submitted Date combination already exists";
        }
        return null;
    }
}
