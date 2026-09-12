package app.services;

import app.config.HibernateUtil;
import app.config.LogManager;
import app.entities.Config;
import app.entities.Thesis;
import app.utils.I18nManager;
import app.utils.ThesisDeadlineCalculator;
import app.utils.ThesisValidation;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import org.hibernate.Session;
import org.hibernate.Transaction;
import org.hibernate.exception.ConstraintViolationException;

import java.lang.reflect.Type;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

/** Coordinates configured QR values and persists an approved import atomically. */
public class QrImportService {

    public static final String EXAMINER = "examiner";
    public static final String REVIEWER = "reviewer";
    public static final String EXAMINATION_REGULATIONS = "examination_regulations";
    public static final String DEGREE = "degree";
    public static final String FIELD_OF_STUDY = "field_of_study";
    public static final String LANGUAGE = "language";

    private static final Gson GSON = new Gson();
    private static final Type STRING_LIST_TYPE = new TypeToken<List<String>>() { }.getType();
    private static final List<DateTimeFormatter> QR_DATE_FORMATS = List.of(
        DateTimeFormatter.ISO_LOCAL_DATE,
        DateTimeFormatter.ofPattern("dd.MM.yyyy"),
        DateTimeFormatter.ofPattern("dd/MM/yyyy")
    );

    private final ConfigService configService;
    private final ThesisService thesisService;

    public QrImportService() {
        this(new ConfigService(), new ThesisService());
    }

    QrImportService(ConfigService configService) {
        this(configService, new ThesisService());
    }

    QrImportService(ConfigService configService, ThesisService thesisService) {
        this.configService = configService;
        this.thesisService = thesisService;
    }

    /** Builds a thesis using the same field mapping for preview and direct import. */
    public static Thesis createThesisFromFields(Map<String, String> fields) {
        Map<String, String> values = fields == null ? Map.of() : fields;
        Thesis thesis = new Thesis();
        thesis.setStudentId(value(values, "student_id"));
        thesis.setName(value(values, "name"));
        thesis.setSurname(value(values, "surname"));
        thesis.setUniEmail(value(values, "uni_email"));
        thesis.setPrivateEmail(value(values, "private_email"));
        thesis.setPhone(value(values, "phone"));
        thesis.setPostalAddress(value(values, "postal_address"));
        thesis.setDob(parseDate(value(values, "dob")));
        thesis.setBirthPlace(value(values, "birth_place"));
        thesis.setDegree(value(values, "degree"));
        thesis.setFieldOfStudy(value(values, "field_of_study"));
        thesis.setExaminationRegulations(value(values, "examination_regulations"));
        thesis.setExaminer(value(values, "examiner"));
        thesis.setReviewer(value(values, "reviewer"));
        thesis.setTitle(value(values, "title"));
        thesis.setStartDate(parseDate(value(values, "start_date")));
        LocalDate explicitEndDate = parseDate(value(values, "end_date"));
        thesis.setEndDate(explicitEndDate != null
            ? explicitEndDate
            : ThesisDeadlineCalculator.calculate(thesis.getStartDate(), thesis.getDegree()));
        thesis.setSubmittedDate(parseDate(value(values, "submitted_date")));
        thesis.setPreferredLang(value(values, "preferred_lang", "DE"));
        thesis.setAlumniParticipation(parseBoolean(value(values, "alumni_participation"), "alumni_participation", null));
        thesis.setRequirementMet(parseBoolean(value(values, "requirement_met"), "requirement_met", null));
        thesis.setComment(value(values, "comment"));
        thesis.setResearchGroup(value(values, "research_group"));
        thesis.setExtension1(parseDate(value(values, "extension_1")));
        thesis.setExtension2(parseDate(value(values, "extension_2")));
        thesis.setFirstReviewDeadline(parseDate(value(values, "first_review_deadline")));
        thesis.setFirstReviewReceivedDate(parseDate(value(values, "first_review_received_date")));
        thesis.setDefenseDate(parseDate(value(values, "defense_date")));
        thesis.setDegreeCompletionDate(parseDate(value(values, "degree_completion_date")));
        thesis.setCertificateIssued(parseBoolean(value(values, "certificate_issued"), "certificate_issued", null));
        thesis.setCertificateIssueDate(parseDate(value(values, "certificate_issue_date")));
        thesis.setFormVersion(value(values, "form_version"));
        thesis.setIsExternalThesis(parseBoolean(value(values, "is_external_thesis"), "is_external_thesis", null));
        thesis.setRegistrationEmailSent(parseBoolean(value(values, "registration_email_sent"), "registration_email_sent", false));
        thesis.setSubmissionEmailSent(parseBoolean(value(values, "submission_email_sent"), "submission_email_sent", false));
        thesis.setDeadlineEmailSent(parseBoolean(value(values, "deadline_email_sent"), "deadline_email_sent", false));
        return thesis;
    }

    /** Returns an existing record with the same database uniqueness key, if any. */
    public Thesis findDuplicate(Thesis thesis) {
        if (thesis == null
            || isBlank(thesis.getStudentId())
            || isBlank(thesis.getDegree())
            || isBlank(thesis.getFieldOfStudy())) {
            return null;
        }
        return thesisService.findByCompositeKey(
            thesis.getStudentId(),
            thesis.getDegree(),
            thesis.getFieldOfStudy(),
            thesis.getSubmittedDate()
        );
    }

    private static String value(Map<String, String> fields, String key) {
        String value = fields.get(key);
        return isBlank(value) ? null : value.trim();
    }

    private static String value(Map<String, String> fields, String key, String defaultValue) {
        String value = value(fields, key);
        return value == null ? defaultValue : value;
    }

    private static LocalDate parseDate(String value) {
        if (isBlank(value)) {
            return null;
        }
        for (DateTimeFormatter format : QR_DATE_FORMATS) {
            try {
                return LocalDate.parse(value.trim(), format);
            } catch (DateTimeParseException ignored) {
                // Try the next supported form.
            }
        }
        return null;
    }

    private static Boolean parseBoolean(String value, String fieldKey, Boolean defaultValue) {
        if (isBlank(value)) {
            return defaultValue;
        }
        if ("1".equals(value.trim())) {
            return true;
        }
        if ("0".equals(value.trim())) {
            return false;
        }
        throw new IllegalArgumentException("Invalid QR boolean value for " + fieldKey);
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    /**
     * Replaces case/alias variants with their configured spelling and returns
     * the remaining unknown values in stable display order.
     */
    public LinkedHashMap<String, String> reconcileConfiguredValues(Thesis thesis) {
        LinkedHashMap<String, String> unknownValues = new LinkedHashMap<>();
        reconcile(DEGREE, thesis.getDegree(), thesis::setDegree, unknownValues);
        reconcile(FIELD_OF_STUDY, thesis.getFieldOfStudy(), thesis::setFieldOfStudy, unknownValues);
        reconcile(EXAMINATION_REGULATIONS, thesis.getExaminationRegulations(), thesis::setExaminationRegulations, unknownValues);
        reconcile(EXAMINER, thesis.getExaminer(), thesis::setExaminer, unknownValues);
        reconcile(REVIEWER, thesis.getReviewer(), thesis::setReviewer, unknownValues);

        String language = I18nManager.normalizeLanguageCode(thesis.getPreferredLang());
        reconcile(LANGUAGE, language, thesis::setPreferredLang, unknownValues);
        return unknownValues;
    }

    private void reconcile(String category,
                           String rawValue,
                           Consumer<String> setter,
                           Map<String, String> unknownValues) {
        if (rawValue == null || rawValue.trim().isEmpty()) {
            return;
        }

        String value = normalizeImportedValue(category, rawValue);
        for (String configured : configService.getDropdownValues(category)) {
            if (valuesMatch(category, configured, value)) {
                setter.accept(configured);
                return;
            }
        }

        setter.accept(value);
        unknownValues.put(category, value);
    }

    private String normalizeImportedValue(String category, String value) {
        String trimmed = value.trim();
        if (LANGUAGE.equals(category)) {
            return I18nManager.normalizeLanguageCode(trimmed);
        }
        if (EXAMINATION_REGULATIONS.equals(category) && "20232".equals(trimmed)) {
            return "Winter 2023/24";
        }
        return trimmed;
    }

    private boolean valuesMatch(String category, String configured, String imported) {
        if (configured == null || imported == null) {
            return false;
        }
        String left = configured.trim().toLowerCase(Locale.ROOT);
        String right = imported.trim().toLowerCase(Locale.ROOT);
        if (EXAMINATION_REGULATIONS.equals(category)) {
            left = stripRegulationPrefix(left);
            right = stripRegulationPrefix(right);
        }
        return left.equals(right);
    }

    private String stripRegulationPrefix(String value) {
        return value.replaceFirst("^(ab|since)\\s+", "");
    }

    /**
     * Adds approved dropdown values and saves the thesis in one database
     * transaction. Any failure rolls back both changes.
     */
    public void importAtomically(Thesis thesis, Map<String, String> approvedUnknownValues) {
        ThesisValidation.sanitizeThesis(thesis);
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Transaction transaction = session.beginTransaction();
            try {
                for (Map.Entry<String, String> entry : approvedUnknownValues.entrySet()) {
                    addDropdownValue(session, entry.getKey(), entry.getValue());
                }
                session.merge(thesis);
                session.flush();
                transaction.commit();
            } catch (Exception exception) {
                rollbackQuietly(transaction);
                throw toImportException(exception);
            }
        } catch (QrImportException exception) {
            throw exception;
        } catch (Exception exception) {
            LogManager.logSystemError("Atomic QR import failed", exception);
            throw new QrImportException(ImportFailure.DATABASE, exception);
        }

        ConfigService.clearDropdownCache();
        ThesisService.clearDistinctValuesCache();
    }

    private QrImportException toImportException(Exception exception) {
        ImportFailure failure = isDuplicateViolation(exception)
            ? ImportFailure.DUPLICATE
            : ImportFailure.DATABASE;
        LogManager.logSystemError("Atomic QR import failed: " + failure, exception);
        return new QrImportException(failure, exception);
    }

    private boolean isDuplicateViolation(Throwable throwable) {
        Throwable current = throwable;
        while (current != null) {
            String message = current.getMessage();
            if (message != null && message.contains("UQ_THESIS_DUPLICATE_KEY")) {
                return true;
            }
            if (current instanceof ConstraintViolationException
                || current instanceof java.sql.SQLIntegrityConstraintViolationException) {
                String constraintMessage = current.getMessage();
                if (constraintMessage != null
                    && constraintMessage.toLowerCase(Locale.ROOT).contains("thesis")) {
                    return true;
                }
            }
            current = current.getCause();
        }
        return false;
    }

    private void addDropdownValue(Session session, String category, String value) {
        Config config = session.createQuery(
                "FROM Config WHERE category = 'form_dropdown_values' AND key = :key", Config.class)
            .setParameter("key", category)
            .uniqueResult();

        List<String> values = new ArrayList<>();
        if (config != null) {
            try {
                List<String> stored = GSON.fromJson(config.getValue(), STRING_LIST_TYPE);
                values.addAll(ConfigService.normalizeDropdownValues(stored));
            } catch (Exception exception) {
                LogManager.logSystemWarning("Could not parse dropdown values for " + category);
            }
        }

        String normalized = value == null ? "" : value.trim();
        if (!normalized.isEmpty() && values.stream().noneMatch(item -> item.equalsIgnoreCase(normalized))) {
            values.add(normalized);
        }

        String json = GSON.toJson(ConfigService.normalizeDropdownValues(values));
        if (config == null) {
            session.persist(new Config("form_dropdown_values", category, json));
        } else {
            config.setValue(json);
        }
    }

    private void rollbackQuietly(Transaction transaction) {
        if (transaction == null || !transaction.getStatus().canRollback()) {
            return;
        }
        try {
            transaction.rollback();
        } catch (Exception rollbackError) {
            LogManager.logSystemError("QR import rollback failed", rollbackError);
        }
    }

    public enum ImportFailure {
        DUPLICATE,
        DATABASE
    }

    public static class QrImportException extends RuntimeException {
        private final ImportFailure failure;

        QrImportException(ImportFailure failure, Throwable cause) {
            super("QR import failed: " + failure, cause);
            this.failure = failure;
        }

        public ImportFailure getFailure() {
            return failure;
        }
    }
}
