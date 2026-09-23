package app.utils;

import app.entities.Thesis;
import app.services.ConfigService;

import java.time.LocalDate;
import java.util.List;

/**
 * Centralized validation logic for thesis and student data.
 * Used by both AddEditThesisDialog and ThesisGridController for consistent validation.
 */
public class ThesisValidation {

    private static final ConfigService configService = new ConfigService();
    private static final I18nManager i18n = I18nManager.getInstance();

    private static final String FIELD_STUDENT_ID = "validation.field.student.id";
    private static final String FIELD_STUDENT_FIRST_NAME = "validation.field.student.first_name";
    private static final String FIELD_STUDENT_SURNAME = "validation.field.student.surname";
    private static final String FIELD_STUDENT_UNI_EMAIL = "validation.field.student.uni_email";
    private static final String FIELD_STUDENT_PRIVATE_EMAIL = "validation.field.student.private_email";
    private static final String FIELD_STUDENT_PHONE = "validation.field.student.phone";
    private static final String FIELD_STUDENT_EXAM_REG = "validation.field.student.exam_regulations";
    private static final String FIELD_STUDENT_DOB = "validation.field.student.dob";
    private static final String FIELD_STUDENT_BIRTH_PLACE = "validation.field.student.birth_place";
    private static final String FIELD_STUDENT_DEGREE = "validation.field.student.degree";
    private static final String FIELD_STUDENT_FIELD_OF_STUDY = "validation.field.student.field_of_study";
    private static final String FIELD_THESIS_TITLE = "validation.field.thesis.title";
    private static final String FIELD_THESIS_EXAMINER = "validation.field.thesis.examiner";
    private static final String FIELD_THESIS_REVIEWER = "validation.field.thesis.reviewer";
    private static final String FIELD_THESIS_START_DATE = "validation.field.thesis.start_date";
    private static final String FIELD_THESIS_END_DATE = "validation.field.thesis.end_date";
    private static final String FIELD_THESIS_SUBMITTED_DATE = "validation.field.thesis.submitted_date";
    private static final String FIELD_THESIS_PREFERRED_LANGUAGE = "validation.field.thesis.preferred_language";
    private static final String FIELD_THESIS_FIRST_REVIEW_DEADLINE = "validation.field.thesis.first_review_deadline";
    private static final String FIELD_THESIS_FIRST_REVIEW_RECEIVED = "validation.field.thesis.first_review_received_date";
    private static final String FIELD_THESIS_DEFENSE_DATE = "validation.field.thesis.defense_date";
    private static final String FIELD_THESIS_DEGREE_COMPLETION_DATE = "validation.field.thesis.degree_completion_date";
    private static final String FIELD_THESIS_CERTIFICATE_ISSUED = "validation.field.thesis.certificate_issued";
    private static final String FIELD_THESIS_CERTIFICATE_ISSUE_DATE = "validation.field.thesis.certificate_issue_date";
    private static final String FIELD_THESIS_EXTENSION_1 = "validation.field.thesis.extension_1";
    private static final String FIELD_THESIS_EXTENSION_2 = "validation.field.thesis.extension_2";

    private static String tr(String key, Object... params) {
        return i18n.getString(key, params);
    }

    private static String field(String fieldKey) {
        return i18n.getString(fieldKey);
    }

    private static String required(String fieldKey) {
        return tr("validation.error.required", field(fieldKey));
    }

    private static String formatInvalid(String fieldKey) {
        return tr("validation.error.format.invalid", field(fieldKey));
    }

    private static String emailInvalid(String fieldKey) {
        return tr("validation.error.email.invalid", field(fieldKey));
    }

    private static String futureNotAllowed(String fieldKey) {
        return tr("validation.error.future", field(fieldKey));
    }

    private static String before(String fieldKey, String referenceFieldKey) {
        return tr("validation.error.before", field(fieldKey), field(referenceFieldKey));
    }

    private static String after(String fieldKey, String referenceFieldKey) {
        return tr("validation.error.after", field(fieldKey), field(referenceFieldKey));
    }

    private static String afterOrEqual(String fieldKey, String referenceFieldKey) {
        return tr("validation.error.after_or_equal", field(fieldKey), field(referenceFieldKey));
    }

    private static String lengthBetween(String fieldKey, int min, int max) {
        return tr("validation.error.length.between", field(fieldKey), min, max);
    }

    private static String dropdownInvalid(String fieldKey, String value) {
        return tr("validation.error.dropdown.invalid", field(fieldKey), value);
    }

    /**
     * Centralized sanitization for thesis data.
     * Used by Add/Edit dialog, CSV import, and scanner dialog to ensure consistent stored values.
     */
    public static void sanitizeThesis(Thesis thesis) {
        if (thesis == null) {
            return;
        }

        thesis.setStudentId(ValidationUtils.sanitize(thesis.getStudentId()));
        thesis.setName(ValidationUtils.sanitize(thesis.getName()));
        thesis.setSurname(ValidationUtils.sanitize(thesis.getSurname()));
        thesis.setUniEmail(ValidationUtils.sanitizeEmail(thesis.getUniEmail()));

        String privateEmail = ValidationUtils.sanitizeEmail(thesis.getPrivateEmail());
        thesis.setPrivateEmail(privateEmail.isEmpty() ? null : privateEmail);

        String phone = ValidationUtils.sanitizePhone(thesis.getPhone());
        thesis.setPhone(phone.isEmpty() ? null : phone);

        String postalAddress = ValidationUtils.sanitize(thesis.getPostalAddress());
        thesis.setPostalAddress(postalAddress.isEmpty() ? null : postalAddress);

        thesis.setBirthPlace(ValidationUtils.sanitize(thesis.getBirthPlace()));
        thesis.setDegree(ValidationUtils.sanitize(thesis.getDegree()));
        thesis.setFieldOfStudy(ValidationUtils.sanitize(thesis.getFieldOfStudy()));
        thesis.setExaminationRegulations(ValidationUtils.sanitize(thesis.getExaminationRegulations()));

        thesis.setTitle(ValidationUtils.sanitize(thesis.getTitle()));
        thesis.setExaminer(ValidationUtils.sanitize(thesis.getExaminer()));
        thesis.setReviewer(ValidationUtils.sanitize(thesis.getReviewer()));

        String preferredLang = ValidationUtils.sanitize(thesis.getPreferredLang());
        thesis.setPreferredLang(preferredLang.isEmpty() ? "DE" : preferredLang);

        String comment = ValidationUtils.sanitize(thesis.getComment());
        thesis.setComment(comment.isEmpty() ? null : comment);

        String researchGroup = ValidationUtils.sanitize(thesis.getResearchGroup());
        thesis.setResearchGroup(researchGroup.isEmpty() ? null : researchGroup);

        String formVersion = ValidationUtils.sanitize(thesis.getFormVersion());
        thesis.setFormVersion(formVersion.isEmpty() ? null : formVersion);
    }

    /**
     * Centralized full-record thesis validation.
     * Used by add/edit form, CSV import, and scanner dialog.
     * Duplicate checking is intentionally excluded and handled by callers.
     *
     * @return list of validation error messages, empty when valid
     */
    public static java.util.List<String> validateThesisData(Thesis thesis) {
        return validateThesisData(thesis, true);
    }

    /**
     * Validate thesis data, optionally deferring configured-dropdown membership
     * checks. QR imports use the deferred mode so the user can approve unknown
     * values before the record and settings are saved atomically.
     */
    public static java.util.List<String> validateThesisData(Thesis thesis, boolean enforceConfiguredDropdowns) {
        java.util.List<String> errors = new java.util.ArrayList<>();
        if (thesis == null) {
            errors.add(tr("validation.error.thesis.missing"));
            return errors;
        }

        List<String> degreeValues = enforceConfiguredDropdowns ? configService.getDropdownValues("degree") : List.of();
        List<String> fieldOfStudyValues = enforceConfiguredDropdowns ? configService.getDropdownValues("field_of_study") : List.of();
        List<String> examinerValues = enforceConfiguredDropdowns ? configService.getDropdownValues("examiner") : List.of();
        List<String> reviewerValues = enforceConfiguredDropdowns ? configService.getDropdownValues("reviewer") : List.of();
        List<String> languageValues = enforceConfiguredDropdowns ? configService.getDropdownValues("language") : List.of();

        String error;

        error = validateStudentId(thesis.getStudentId(), true);
        if (error != null) errors.add(error);

        error = validateFirstName(thesis.getName(), true);
        if (error != null) errors.add(error);

        error = validateSurname(thesis.getSurname(), true);
        if (error != null) errors.add(error);

        error = validateUniversityEmail(thesis.getUniEmail(), true);
        if (error != null) errors.add(error);

        error = validatePrivateEmail(thesis.getPrivateEmail(), false);
        if (error != null) errors.add(error);

        error = validatePhone(thesis.getPhone(), false);
        if (error != null) errors.add(error);

        error = validateDegree(thesis.getDegree(), true, degreeValues);
        if (error != null) errors.add(error);

        error = validateFieldOfStudy(thesis.getFieldOfStudy(), true, fieldOfStudyValues);
        if (error != null) errors.add(error);

        error = validateExaminationRegulations(thesis.getExaminationRegulations(), true);
        if (error != null) errors.add(error);

        error = validateDateOfBirth(thesis.getDob(), true);
        if (error != null) errors.add(error);

        error = validateBirthPlace(thesis.getBirthPlace(), true);
        if (error != null) errors.add(error);

        error = validateTitle(thesis.getTitle(), true);
        if (error != null) errors.add(error);

        error = validateExaminer(thesis.getExaminer(), true, examinerValues);
        if (error != null) errors.add(error);

        error = validateReviewer(thesis.getReviewer(), true, reviewerValues);
        if (error != null) errors.add(error);

        error = validateStartDate(thesis.getStartDate(), true);
        if (error != null) errors.add(error);

        error = validateEndDate(thesis.getEndDate(), false);
        if (error != null) errors.add(error);

        error = validateSubmittedDate(thesis.getSubmittedDate(), false);
        if (error != null) errors.add(error);

        error = validatePreferredLanguage(thesis.getPreferredLang(), true, languageValues);
        if (error != null) errors.add(error);

        errors.addAll(validateAllDateChronology(
            thesis.getStartDate(),
            thesis.getEndDate(),
            thesis.getSubmittedDate(),
            thesis.getFirstReviewDeadline(),
            thesis.getFirstReviewReceivedDate(),
            thesis.getDefenseDate(),
            thesis.getDegreeCompletionDate(),
            thesis.getCertificateIssueDate(),
            thesis.getExtension1(),
            thesis.getExtension2()
        ));

        errors.addAll(validateCompletionState(
            thesis.getSubmittedDate(),
            thesis.getDegreeCompletionDate(),
            Boolean.TRUE.equals(thesis.getCertificateIssued()),
            thesis.getCertificateIssueDate()
        ));

        return new java.util.ArrayList<>(new java.util.LinkedHashSet<>(errors));
    }
    
    // ========== Student Field Validations ==========
    
    /**
     * Validate student ID field.
     * @return null if valid, error message otherwise
     */
    public static String validateStudentId(String studentId, boolean isRequired) {
        String sanitized = ValidationUtils.sanitize(studentId);
        if (!ValidationUtils.isNotEmpty(sanitized)) {
            return isRequired ? required(FIELD_STUDENT_ID) : null;
        }
        if (!ValidationUtils.isValidStudentId(sanitized)) {
            return formatInvalid(FIELD_STUDENT_ID);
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
            return isRequired ? required(FIELD_STUDENT_FIRST_NAME) : null;
        }
        if (!ValidationUtils.isValidName(sanitized)) {
            return formatInvalid(FIELD_STUDENT_FIRST_NAME);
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
            return isRequired ? required(FIELD_STUDENT_SURNAME) : null;
        }
        if (!ValidationUtils.isValidName(sanitized)) {
            return formatInvalid(FIELD_STUDENT_SURNAME);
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
            return isRequired ? required(FIELD_STUDENT_UNI_EMAIL) : null;
        }
        if (!ValidationUtils.isValidEmail(sanitized)) {
            return emailInvalid(FIELD_STUDENT_UNI_EMAIL);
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
            return isRequired ? required(FIELD_STUDENT_PRIVATE_EMAIL) : null;
        }
        if (!ValidationUtils.isValidEmail(sanitized)) {
            return emailInvalid(FIELD_STUDENT_PRIVATE_EMAIL);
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
            return isRequired ? required(FIELD_STUDENT_PHONE) : null;
        }
        if (!ValidationUtils.isValidPhone(sanitized)) {
            return formatInvalid(FIELD_STUDENT_PHONE);
        }
        return null;
    }
    
    /**
     * Validate degree field.
     * @return null if valid, error message otherwise
     */
    public static String validateDegree(String degree, boolean isRequired) {
        return validateDegree(degree, isRequired, configService.getDropdownValues("degree"));
    }

    public static String validateDegree(String degree, boolean isRequired, List<String> allowedValues) {
        return validateDropdownValue(degree, isRequired, FIELD_STUDENT_DEGREE, allowedValues);
    }
    
    /**
     * Validate field of study field.
     * @return null if valid, error message otherwise
     */
    public static String validateFieldOfStudy(String fieldOfStudy, boolean isRequired) {
        return validateFieldOfStudy(fieldOfStudy, isRequired, configService.getDropdownValues("field_of_study"));
    }

    public static String validateFieldOfStudy(String fieldOfStudy, boolean isRequired, List<String> allowedValues) {
        return validateDropdownValue(fieldOfStudy, isRequired, FIELD_STUDENT_FIELD_OF_STUDY, allowedValues);
    }
    
    /**
     * Validate examination regulations field.
     * @return null if valid, error message otherwise
     */
    public static String validateExaminationRegulations(String examRegulations, boolean isRequired) {
        String sanitized = ValidationUtils.sanitize(examRegulations);
        if (!ValidationUtils.isNotEmpty(sanitized)) {
            return isRequired ? required(FIELD_STUDENT_EXAM_REG) : null;
        }
        return null;
    }
    
    /**
     * Validate date of birth field.
     * @return null if valid, error message otherwise
     */
    public static String validateDateOfBirth(LocalDate dob, boolean isRequired) {
        if (dob == null) {
            return isRequired ? required(FIELD_STUDENT_DOB) : null;
        }
        if (!ValidationUtils.isValidPastDate(dob)) {
            return futureNotAllowed(FIELD_STUDENT_DOB);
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
            return isRequired ? required(FIELD_STUDENT_BIRTH_PLACE) : null;
        }
        if (!ValidationUtils.isValidName(sanitized)) {
            return formatInvalid(FIELD_STUDENT_BIRTH_PLACE);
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
            return isRequired ? required(FIELD_THESIS_TITLE) : null;
        }
        if (!ValidationUtils.isValidThesisTitle(sanitized)) {
            return lengthBetween(FIELD_THESIS_TITLE, 10, 500);
        }
        return null;
    }
    
    /**
     * Validate examiner field.
     * @return null if valid, error message otherwise
     */
    public static String validateExaminer(String examiner, boolean isRequired) {
        return validateExaminer(examiner, isRequired, configService.getDropdownValues("examiner"));
    }

    public static String validateExaminer(String examiner, boolean isRequired, List<String> allowedValues) {
        return validateDropdownValue(examiner, isRequired, FIELD_THESIS_EXAMINER, allowedValues);
    }
    
    /**
     * Validate reviewer field.
     * @return null if valid, error message otherwise
     */
    public static String validateReviewer(String reviewer, boolean isRequired) {
        return validateReviewer(reviewer, isRequired, configService.getDropdownValues("reviewer"));
    }

    public static String validateReviewer(String reviewer, boolean isRequired, List<String> allowedValues) {
        return validateDropdownValue(reviewer, isRequired, FIELD_THESIS_REVIEWER, allowedValues);
    }
    
    /**
     * Validate start date field.
     * @return null if valid, error message otherwise
     */
    public static String validateStartDate(LocalDate startDate, boolean isRequired) {
        if (startDate == null) {
            return isRequired ? required(FIELD_THESIS_START_DATE) : null;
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
            return isRequired ? required(FIELD_THESIS_END_DATE) : null;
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
            return isRequired ? required(FIELD_THESIS_SUBMITTED_DATE) : null;
        }
        if (!ValidationUtils.isValidPastDate(submittedDate)) {
            return futureNotAllowed(FIELD_THESIS_SUBMITTED_DATE);
        }
        return null;
    }
    
    /**
     * Validate preferred language field.
     * @return null if valid, error message otherwise
     */
    public static String validatePreferredLanguage(String language, boolean isRequired) {
        return validatePreferredLanguage(language, isRequired, configService.getDropdownValues("language"));
    }

    public static String validatePreferredLanguage(String language, boolean isRequired, List<String> allowedValues) {
        return validateDropdownValue(language, isRequired, FIELD_THESIS_PREFERRED_LANGUAGE, allowedValues);
    }

    private static String validateDropdownValue(String value,
                                                boolean isRequired,
                                                String fieldKey,
                                                List<String> allowedValues) {
        String sanitized = ValidationUtils.sanitize(value).trim();
        if (!ValidationUtils.isNotEmpty(sanitized)) {
            return isRequired ? required(fieldKey) : null;
        }

        if (allowedValues == null || allowedValues.isEmpty()) {
            return null;
        }

        boolean existsInDropdown = allowedValues.stream()
            .filter(v -> v != null)
            .map(v -> ValidationUtils.sanitize(v).trim())
            .filter(v -> !v.isEmpty())
            .anyMatch(v -> v.equalsIgnoreCase(sanitized));

        if (!existsInDropdown) {
            return dropdownInvalid(fieldKey, sanitized);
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
            return afterOrEqual(FIELD_THESIS_END_DATE, FIELD_THESIS_START_DATE);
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
            return before(FIELD_THESIS_SUBMITTED_DATE, FIELD_THESIS_START_DATE);
        }
        return null;
    }

    /**
     * Validate extension date range.
     * Rules: extension_2 >= extension_1 when both are present.
     */
    public static String validateExtensionDateRange(LocalDate extension1, LocalDate extension2) {
        return validateExtensionDateRange(null, extension1, extension2);
    }

    /**
     * Validate extension dates against the original deadline and each other.
     * An extension may preserve or lengthen a deadline, but never shorten it.
     */
    public static String validateExtensionDateRange(LocalDate endDate, LocalDate extension1, LocalDate extension2) {
        if (extension1 != null && endDate != null && extension1.isBefore(endDate)) {
            return afterOrEqual(FIELD_THESIS_EXTENSION_1, FIELD_THESIS_END_DATE);
        }

        if (extension2 != null && extension1 != null && extension2.isBefore(extension1)) {
            return before(FIELD_THESIS_EXTENSION_2, FIELD_THESIS_EXTENSION_1);
        }

        if (extension2 != null && endDate != null && extension2.isBefore(endDate)) {
            return afterOrEqual(FIELD_THESIS_EXTENSION_2, FIELD_THESIS_END_DATE);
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
            return before(FIELD_THESIS_START_DATE, FIELD_THESIS_END_DATE);
        }
        return null;
    }

    /**
     * Validate a changed start date against every already-recorded milestone.
     * This prevents an inline edit from silently moving the start after later work.
     */
    public static String validateStartDateWithExistingMilestones(
            LocalDate newStartDate,
            LocalDate existingEndDate,
            LocalDate submittedDate,
            LocalDate firstReviewDeadline,
            LocalDate firstReviewReceived,
            LocalDate defenseDate,
            LocalDate degreeCompletionDate,
            LocalDate certificateIssueDate) {
        String error = validateStartDateWithExistingEndDate(newStartDate, existingEndDate);
        if (error != null || newStartDate == null) {
            return error;
        }

        if (submittedDate != null && submittedDate.isBefore(newStartDate)) {
            return before(FIELD_THESIS_SUBMITTED_DATE, FIELD_THESIS_START_DATE);
        }
        if (firstReviewDeadline != null && firstReviewDeadline.isBefore(newStartDate)) {
            return before(FIELD_THESIS_FIRST_REVIEW_DEADLINE, FIELD_THESIS_START_DATE);
        }
        if (firstReviewReceived != null && firstReviewReceived.isBefore(newStartDate)) {
            return before(FIELD_THESIS_FIRST_REVIEW_RECEIVED, FIELD_THESIS_START_DATE);
        }
        if (defenseDate != null && defenseDate.isBefore(newStartDate)) {
            return before(FIELD_THESIS_DEFENSE_DATE, FIELD_THESIS_START_DATE);
        }
        if (degreeCompletionDate != null && degreeCompletionDate.isBefore(newStartDate)) {
            return before(FIELD_THESIS_DEGREE_COMPLETION_DATE, FIELD_THESIS_START_DATE);
        }
        if (certificateIssueDate != null && certificateIssueDate.isBefore(newStartDate)) {
            return before(FIELD_THESIS_CERTIFICATE_ISSUE_DATE, FIELD_THESIS_START_DATE);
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
            return after(FIELD_THESIS_END_DATE, FIELD_THESIS_START_DATE);
        }
        return null;
    }

    /** Validate a changed original deadline against its start date and extensions. */
    public static String validateEndDateWithExistingDates(LocalDate existingStartDate, LocalDate newEndDate,
                                                           LocalDate extension1, LocalDate extension2) {
        String error = validateEndDateWithExistingStartDate(existingStartDate, newEndDate);
        if (error != null) {
            return error;
        }
        return validateExtensionDateRange(newEndDate, extension1, extension2);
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
            return before(FIELD_THESIS_SUBMITTED_DATE, FIELD_THESIS_START_DATE);
        }
        return null;
    }

    /**
     * Validate a changed submission date against existing downstream milestones.
     * Submission may be cleared only while no completion/certificate data depends on it.
     */
    public static String validateSubmittedDateWithExistingMilestones(
            LocalDate existingStartDate,
            LocalDate newSubmittedDate,
            LocalDate firstReviewDeadline,
            LocalDate firstReviewReceived,
            LocalDate defenseDate,
            LocalDate degreeCompletionDate,
            boolean certificateIssued,
            LocalDate certificateIssueDate) {
        if (newSubmittedDate == null) {
            if (degreeCompletionDate != null) {
                return tr("validation.error.completion.requires_submission");
            }
            if (certificateIssued || certificateIssueDate != null) {
                return tr("validation.error.certificate.requires_submission");
            }
            return null;
        }

        String error = validateSubmittedDateWithExistingStartDate(existingStartDate, newSubmittedDate);
        if (error != null) {
            return error;
        }
        if (firstReviewDeadline != null && firstReviewDeadline.isBefore(newSubmittedDate)) {
            return before(FIELD_THESIS_FIRST_REVIEW_DEADLINE, FIELD_THESIS_SUBMITTED_DATE);
        }
        if (firstReviewReceived != null && firstReviewReceived.isBefore(newSubmittedDate)) {
            return before(FIELD_THESIS_FIRST_REVIEW_RECEIVED, FIELD_THESIS_SUBMITTED_DATE);
        }
        if (defenseDate != null && defenseDate.isBefore(newSubmittedDate)) {
            return before(FIELD_THESIS_DEFENSE_DATE, FIELD_THESIS_SUBMITTED_DATE);
        }
        if (degreeCompletionDate != null && degreeCompletionDate.isBefore(newSubmittedDate)) {
            return before(FIELD_THESIS_DEGREE_COMPLETION_DATE, FIELD_THESIS_SUBMITTED_DATE);
        }
        if (certificateIssueDate != null && certificateIssueDate.isBefore(newSubmittedDate)) {
            return before(FIELD_THESIS_CERTIFICATE_ISSUE_DATE, FIELD_THESIS_SUBMITTED_DATE);
        }
        return null;
    }

    /** Prevent clearing degree completion while certificate data depends on it. */
    public static String validateDegreeCompletionWithExistingCertificate(
            LocalDate newDegreeCompletionDate, boolean certificateIssued, LocalDate certificateIssueDate) {
        if (newDegreeCompletionDate == null && (certificateIssued || certificateIssueDate != null)) {
            return tr("validation.error.certificate.requires_completion");
        }
        return null;
    }

    /** Keep the certificate checkbox and its issue date synchronized during inline edits. */
    public static String validateCertificateIssueDateWithIssuedStatus(
            LocalDate newCertificateIssueDate, boolean certificateIssued) {
        if (certificateIssued && newCertificateIssueDate == null) {
            return required(FIELD_THESIS_CERTIFICATE_ISSUE_DATE);
        }
        if (!certificateIssued && newCertificateIssueDate != null) {
            return tr("validation.error.certificate.date_requires_issued", field(FIELD_THESIS_CERTIFICATE_ISSUED));
        }
        return null;
    }

    /**
     * Validate extension 1 when extension 2 is already set (for inline editing).
     */
    public static String validateExtension1WithExistingExtension2(LocalDate newExtension1, LocalDate existingExtension2) {
        return validateExtensionDateRange(newExtension1, existingExtension2);
    }

    public static String validateExtension1WithExistingDates(LocalDate endDate, LocalDate newExtension1,
                                                              LocalDate existingExtension2) {
        return validateExtensionDateRange(endDate, newExtension1, existingExtension2);
    }

    /**
     * Validate extension 2 when extension 1 is already set (for inline editing).
     */
    public static String validateExtension2WithExistingExtension1(LocalDate existingExtension1, LocalDate newExtension2) {
        return validateExtensionDateRange(existingExtension1, newExtension2);
    }

    public static String validateExtension2WithExistingDates(LocalDate endDate, LocalDate existingExtension1,
                                                              LocalDate newExtension2) {
        return validateExtensionDateRange(endDate, existingExtension1, newExtension2);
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
            return before(FIELD_THESIS_FIRST_REVIEW_DEADLINE, FIELD_THESIS_START_DATE);
        }
        
        if (submittedDate != null && firstReviewDeadline.isBefore(submittedDate)) {
            return before(FIELD_THESIS_FIRST_REVIEW_DEADLINE, FIELD_THESIS_SUBMITTED_DATE);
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
            return before(FIELD_THESIS_FIRST_REVIEW_RECEIVED, FIELD_THESIS_START_DATE);
        }
        
        if (submittedDate != null && firstReviewReceived.isBefore(submittedDate)) {
            return before(FIELD_THESIS_FIRST_REVIEW_RECEIVED, FIELD_THESIS_SUBMITTED_DATE);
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
            return before(FIELD_THESIS_DEFENSE_DATE, FIELD_THESIS_START_DATE);
        }
        
        if (submittedDate != null && defenseDate.isBefore(submittedDate)) {
            return before(FIELD_THESIS_DEFENSE_DATE, FIELD_THESIS_SUBMITTED_DATE);
        }
        
        if (firstReviewReceived != null && defenseDate.isBefore(firstReviewReceived)) {
            return before(FIELD_THESIS_DEFENSE_DATE, FIELD_THESIS_FIRST_REVIEW_RECEIVED);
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
        
        if (submittedDate == null) {
            return required(FIELD_THESIS_SUBMITTED_DATE);
        }

        if (startDate != null && degreeCompletionDate.isBefore(startDate)) {
            return before(FIELD_THESIS_DEGREE_COMPLETION_DATE, FIELD_THESIS_START_DATE);
        }
        
        if (submittedDate != null && degreeCompletionDate.isBefore(submittedDate)) {
            return before(FIELD_THESIS_DEGREE_COMPLETION_DATE, FIELD_THESIS_SUBMITTED_DATE);
        }
        
        if (defenseDate != null && degreeCompletionDate.isBefore(defenseDate)) {
            return before(FIELD_THESIS_DEGREE_COMPLETION_DATE, FIELD_THESIS_DEFENSE_DATE);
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
        
        if (submittedDate == null) {
            return required(FIELD_THESIS_SUBMITTED_DATE);
        }

        if (degreeCompletionDate == null) {
            return required(FIELD_THESIS_DEGREE_COMPLETION_DATE);
        }

        if (startDate != null && certificateIssueDate.isBefore(startDate)) {
            return before(FIELD_THESIS_CERTIFICATE_ISSUE_DATE, FIELD_THESIS_START_DATE);
        }
        
        if (submittedDate != null && certificateIssueDate.isBefore(submittedDate)) {
            return before(FIELD_THESIS_CERTIFICATE_ISSUE_DATE, FIELD_THESIS_SUBMITTED_DATE);
        }
        
        if (degreeCompletionDate != null && certificateIssueDate.isBefore(degreeCompletionDate)) {
            return before(FIELD_THESIS_CERTIFICATE_ISSUE_DATE, FIELD_THESIS_DEGREE_COMPLETION_DATE);
        }
        
        return null;
    }
    
    /**
     * Comprehensive validation for all thesis date chronology rules including extension dates.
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
            LocalDate certificateIssueDate,
            LocalDate extension1,
            LocalDate extension2) {
        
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

        String extensionError = validateExtensionDateRange(endDate, extension1, extension2);
        if (extensionError != null) errors.add(extensionError);
        
        return errors;
    }

    /**
     * Validate milestone dependencies that cannot be expressed as date ordering alone.
     */
    public static java.util.List<String> validateCompletionState(
            LocalDate submittedDate,
            LocalDate degreeCompletionDate,
            boolean certificateIssued,
            LocalDate certificateIssueDate) {
        java.util.List<String> errors = new java.util.ArrayList<>();

        if (certificateIssued) {
            if (certificateIssueDate == null) {
                if (submittedDate == null) {
                    errors.add(tr("validation.error.certificate.requires_submission"));
                }
                if (degreeCompletionDate == null) {
                    errors.add(tr("validation.error.certificate.requires_completion"));
                }
                errors.add(required(FIELD_THESIS_CERTIFICATE_ISSUE_DATE));
            }
        } else if (certificateIssueDate != null) {
            errors.add(tr("validation.error.certificate.date_requires_issued", field(FIELD_THESIS_CERTIFICATE_ISSUED)));
        }

        return errors;
    }
    
}
