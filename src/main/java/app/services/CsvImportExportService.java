package app.services;

import app.entities.Thesis;
import app.config.LogManager;
import app.utils.CsvParsing;
import app.utils.I18nManager;
import app.utils.ThesisValidation;
import org.hibernate.Session;
import org.hibernate.Transaction;
import org.hibernate.exception.ConstraintViolationException;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.charset.CodingErrorAction;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class CsvImportExportService {
    
    /**
     * Functional interface for progress callbacks
     * Accepts progress as a percentage (0-100)
     */
    @FunctionalInterface
    public interface ProgressCallback {
        void onProgress(double percentage);
    }
    
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final int IMPORT_CHUNK_SIZE = 5;
    private static final String CSV_HEADER = "student_id,name,surname,uni_email,private_email,phone,postal_address," +
            "dob,birth_place,degree,field_of_study,examination_regulations," +
            "title,examiner,reviewer,start_date,end_date,submitted_date," +
            "preferred_lang,alumni_participation,requirement_met,comment," +
            "research_group,extension_1,extension_2,first_review_deadline," +
            "first_review_received_date,defense_date,degree_completion_date," +
            "certificate_issued,certificate_issue_date,form_version,is_external_thesis," +
            "registration_email_sent,submission_email_sent,deadline_email_sent";
    
    private final ThesisService thesisService;
    private final I18nManager i18n;
    
    public CsvImportExportService() {
        this.thesisService = new ThesisService();
        this.i18n = I18nManager.getInstance();
    }
    
    // ============ EXPORT METHODS ============
    
    public void exportCombinedToCSV(File file) throws IOException {
        exportCombinedToCSV(file, null, null, null);
    }
    
    public void exportCombinedToCSV(File file, Instant fromDate, Instant toDate) throws IOException {
        exportCombinedToCSV(file, fromDate, toDate, null);
    }
    
    public void exportCombinedToCSV(File file, Instant fromDate, Instant toDate, ProgressCallback progressCallback) throws IOException {
        // First, count total records for progress tracking
        long totalRecords;
        if (fromDate != null && toDate != null) {
            totalRecords = thesisService.countThesesByDateRange(fromDate, toDate);
        } else {
            totalRecords = thesisService.countAll();
        }
        
        if (progressCallback != null) {
            progressCallback.onProgress(0);
        }
        
        // Use streaming export for memory efficiency with large datasets
        try (BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8))) {
            
            // Write BOM for Excel compatibility
            writer.write('\ufeff');
            
            // Write header
            writer.write(CSV_HEADER + "\n");
            
            // Stream records in batches - never loads all into memory
            final int BATCH_SIZE = 500;
            final long[] processedCount = {0}; // Use array to allow modification in lambda
            
            Consumer<Thesis> thesisConsumer = thesis -> {
                try {
                    writer.write(formatThesisAsCsvLine(thesis));
                    processedCount[0]++;
                    
                    // Update progress every 10 records or on the last record
                    if (progressCallback != null && (processedCount[0] % 10 == 0 || processedCount[0] == totalRecords)) {
                        double percentage = totalRecords > 0 ? (processedCount[0] * 100.0 / totalRecords) : 100;
                        progressCallback.onProgress(Math.min(percentage, 100));
                    }
                } catch (IOException e) {
                    throw new java.io.UncheckedIOException(e);
                }
            };
            
            if (fromDate != null && toDate != null) {
                thesisService.streamThesesByDateRange(fromDate, toDate, thesisConsumer, BATCH_SIZE);
            } else {
                thesisService.streamAllTheses(thesisConsumer, BATCH_SIZE);
            }
        } catch (java.io.UncheckedIOException e) {
            throw e.getCause();
        }
    }
    
    public void exportSelectedToCSV(File file, List<Thesis> thesisList) throws IOException {
        exportThesisListToCSV(file, thesisList);
    }
    
    private void exportThesisListToCSV(File file, List<Thesis> thesisList) throws IOException {
        try (BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8))) {
            
            // Write BOM for Excel compatibility
            writer.write('\ufeff');
            
            // Write header with all fields
            writer.write(CSV_HEADER + "\n");
            
            // Write data
            for (Thesis thesis : thesisList) {
                writer.write(formatThesisAsCsvLine(thesis));
            }
        }
    }
    
    /**
     * Format a single thesis record as a CSV line
     */
    private String formatThesisAsCsvLine(Thesis thesis) {
        return String.join(",", new String[] {
            CsvParsing.escape(thesis.getStudentId()),
            CsvParsing.escape(thesis.getName()),
            CsvParsing.escape(thesis.getSurname()),
            CsvParsing.escape(thesis.getUniEmail()),
            CsvParsing.escape(thesis.getPrivateEmail()),
            CsvParsing.escape(thesis.getPhone()),
            CsvParsing.escape(thesis.getPostalAddress()),
            thesis.getDob() != null ? thesis.getDob().format(DATE_FORMATTER) : "",
            CsvParsing.escape(thesis.getBirthPlace()),
            CsvParsing.escape(thesis.getDegree()),
            CsvParsing.escape(thesis.getFieldOfStudy()),
            CsvParsing.escape(thesis.getExaminationRegulations()),
            CsvParsing.escape(thesis.getTitle()),
            CsvParsing.escape(thesis.getExaminer()),
            CsvParsing.escape(thesis.getReviewer()),
            thesis.getStartDate() != null ? thesis.getStartDate().format(DATE_FORMATTER) : "",
            thesis.getEndDate() != null ? thesis.getEndDate().format(DATE_FORMATTER) : "",
            thesis.getSubmittedDate() != null ? thesis.getSubmittedDate().format(DATE_FORMATTER) : "",
            CsvParsing.escape(thesis.getPreferredLang()),
            CsvParsing.formatBoolean(thesis.getAlumniParticipation()),
            CsvParsing.formatBoolean(thesis.getRequirementMet()),
            CsvParsing.escape(thesis.getComment()),
            CsvParsing.escape(thesis.getResearchGroup()),
            thesis.getExtension1() != null ? thesis.getExtension1().format(DATE_FORMATTER) : "",
            thesis.getExtension2() != null ? thesis.getExtension2().format(DATE_FORMATTER) : "",
            thesis.getFirstReviewDeadline() != null ? thesis.getFirstReviewDeadline().format(DATE_FORMATTER) : "",
            thesis.getFirstReviewReceivedDate() != null ? thesis.getFirstReviewReceivedDate().format(DATE_FORMATTER) : "",
            thesis.getDefenseDate() != null ? thesis.getDefenseDate().format(DATE_FORMATTER) : "",
            thesis.getDegreeCompletionDate() != null ? thesis.getDegreeCompletionDate().format(DATE_FORMATTER) : "",
            CsvParsing.formatBoolean(thesis.getCertificateIssued()),
            thesis.getCertificateIssueDate() != null ? thesis.getCertificateIssueDate().format(DATE_FORMATTER) : "",
            CsvParsing.escape(thesis.getFormVersion()),
            CsvParsing.formatBoolean(thesis.getIsExternalThesis()),
            CsvParsing.formatBoolean(thesis.getRegistrationEmailSent()),
            CsvParsing.formatBoolean(thesis.getSubmissionEmailSent()),
            CsvParsing.formatBoolean(thesis.getDeadlineEmailSent())
        }) + "\n";
    }
    
    // ============ IMPORT METHODS ============
    
    public ImportResult importCombinedFromCSV(File file, boolean generateReport) throws IOException {
        return importCombinedFromCSV(file, generateReport, null);
    }

    public ImportResult importCombinedFromCSV(File file, boolean generateReport, ProgressCallback progressCallback) throws IOException {
        ImportResult result = new ImportResult();

        ensureImportNotCancelled();

        if (progressCallback != null) {
            progressCallback.onProgress(0);
        }

        // Phase 1: Parse all rows
        List<RowContext> allRows = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)))) {
            // Skip BOM if present
            reader.mark(1);
            if (reader.read() != 0xFEFF) {
                reader.reset();
            }
            // Read and skip header
            String headerLine = reader.readLine();
            if (headerLine == null) {
                throw new IOException(i18n.getString("importexport.result.error.empty.file"));
            }
            String line;
            int lineNumber = 2;
            while ((line = reader.readLine()) != null) {
                ensureImportNotCancelled();
                if (!line.trim().isEmpty()) {
                    String[] fields = CsvParsing.parseLine(line);
                    allRows.add(new RowContext(lineNumber, fields));
                }
                lineNumber++;
            }
        }

        // Report initial parsing complete (10% of total progress)
        if (progressCallback != null) {
            progressCallback.onProgress(10);
        }

        int totalRows = allRows.size();
        if (totalRows == 0) {
            return result;
        }

        int processedRows = 0;

        // Pre-validate rows and materialize sanitized thesis objects once.
        List<RowContext> validRows = new ArrayList<>();
        for (RowContext row : allRows) {
            ensureImportNotCancelled();
            try {
                Thesis parsed = parseAndValidateRow(row, result);
                if (parsed != null) {
                    row.thesis = parsed;
                    Thesis existing = thesisService.findByCompositeKey(
                        parsed.getStudentId(),
                        parsed.getDegree(),
                        parsed.getFieldOfStudy(),
                        parsed.getSubmittedDate()
                    );
                    if (existing != null) {
                        recordDuplicate(row, result, generateReport);
                        processedRows++;
                    } else {
                        validRows.add(row);
                    }
                } else {
                    processedRows++;
                }
            } catch (Exception e) {
                result.addError(i18n.getString("importexport.result.error.line", row.lineNumber, e.getMessage()));
                LogManager.logSystemError("CSV import error at line " + row.lineNumber, e);
                processedRows++;
            }
        }

        updateImportProgress(progressCallback, processedRows, totalRows);

        for (int i = 0; i < validRows.size(); i += IMPORT_CHUNK_SIZE) {
            ensureImportNotCancelled();
            int endExclusive = Math.min(i + IMPORT_CHUNK_SIZE, validRows.size());
            List<RowContext> chunk = validRows.subList(i, endExclusive);

            boolean chunkCommitted = tryPersistChunk(chunk);
            if (chunkCommitted) {
                for (RowContext row : chunk) {
                    result.addImported(i18n.getString("importexport.result.created", row.lineNumber, row.thesis.getStudentId()));
                    processedRows++;
                    updateImportProgress(progressCallback, processedRows, totalRows);
                }
            } else {
                // Fallback path: isolate and continue on row-level errors.
                for (RowContext row : chunk) {
                    ensureImportNotCancelled();
                    persistSingleRow(row, result, generateReport);
                    processedRows++;
                    updateImportProgress(progressCallback, processedRows, totalRows);
                }
            }
        }

        // Generate report file if in report mode and duplicates were found
        if (generateReport && result.getTotalReported() > 0) {
            ensureImportNotCancelled();
            String reportPath = generateDuplicateReport(file, result);
            result.setReportFilePath(reportPath);
        }

        // Report completion (100% of total progress)
        if (progressCallback != null) {
            progressCallback.onProgress(100);
        }

        return result;
    }

    private Thesis parseAndValidateRow(RowContext row, ImportResult result) {
        String[] fields = row.fields;
        if (fields.length < 22) {
            result.addError(i18n.getString("importexport.result.error.insufficient.fields", row.lineNumber, fields.length));
            return null;
        }

        Thesis thesis = new Thesis();

        thesis.setStudentId(fields[0].trim());
        thesis.setName(fields[1].trim());
        thesis.setSurname(fields[2].trim());
        thesis.setUniEmail(fields[3].trim());
        thesis.setPrivateEmail(fields[4].trim());
        thesis.setPhone(fields[5].trim());
        thesis.setPostalAddress(fields[6].trim());

        if (!fields[7].trim().isEmpty()) {
            thesis.setDob(LocalDate.parse(fields[7].trim(), DATE_FORMATTER));
        }

        thesis.setBirthPlace(fields[8].trim());
        thesis.setDegree(fields[9].trim());
        thesis.setFieldOfStudy(fields[10].trim());
        thesis.setExaminationRegulations(fields[11].trim());

        thesis.setTitle(fields[12].trim());
        thesis.setExaminer(fields[13].trim());
        thesis.setReviewer(fields[14].trim());

        if (!fields[15].trim().isEmpty()) {
            thesis.setStartDate(LocalDate.parse(fields[15].trim(), DATE_FORMATTER));
        }
        if (!fields[16].trim().isEmpty()) {
            thesis.setEndDate(LocalDate.parse(fields[16].trim(), DATE_FORMATTER));
        }
        if (!fields[17].trim().isEmpty()) {
            thesis.setSubmittedDate(LocalDate.parse(fields[17].trim(), DATE_FORMATTER));
        }

        String preferredLanguage = fields[18].trim().isEmpty() ? "DE" : fields[18].trim();
        thesis.setPreferredLang(preferredLanguage);
        thesis.setAlumniParticipation(parseCsvBoolean(fields[19], "alumni_participation"));
        thesis.setRequirementMet(parseCsvBoolean(fields[20], "requirement_met"));
        thesis.setComment(fields[21].trim());

        if (fields.length > 22 && !fields[22].trim().isEmpty()) {
            thesis.setResearchGroup(fields[22].trim());
        }
        if (fields.length > 23 && !fields[23].trim().isEmpty()) {
            thesis.setExtension1(LocalDate.parse(fields[23].trim(), DATE_FORMATTER));
        }
        if (fields.length > 24 && !fields[24].trim().isEmpty()) {
            thesis.setExtension2(LocalDate.parse(fields[24].trim(), DATE_FORMATTER));
        }
        if (fields.length > 25 && !fields[25].trim().isEmpty()) {
            thesis.setFirstReviewDeadline(LocalDate.parse(fields[25].trim(), DATE_FORMATTER));
        }
        if (fields.length > 26 && !fields[26].trim().isEmpty()) {
            thesis.setFirstReviewReceivedDate(LocalDate.parse(fields[26].trim(), DATE_FORMATTER));
        }
        if (fields.length > 27 && !fields[27].trim().isEmpty()) {
            thesis.setDefenseDate(LocalDate.parse(fields[27].trim(), DATE_FORMATTER));
        }
        if (fields.length > 28 && !fields[28].trim().isEmpty()) {
            thesis.setDegreeCompletionDate(LocalDate.parse(fields[28].trim(), DATE_FORMATTER));
        }
        if (fields.length > 29 && !fields[29].trim().isEmpty()) {
            thesis.setCertificateIssued(parseCsvBoolean(fields[29], "certificate_issued"));
        }
        if (fields.length > 30 && !fields[30].trim().isEmpty()) {
            thesis.setCertificateIssueDate(LocalDate.parse(fields[30].trim(), DATE_FORMATTER));
        }
        if (fields.length > 31 && !fields[31].trim().isEmpty()) {
            thesis.setFormVersion(fields[31].trim());
        }
        if (fields.length > 32 && !fields[32].trim().isEmpty()) {
            thesis.setIsExternalThesis(parseCsvBoolean(fields[32], "is_external_thesis"));
        }
        if (fields.length > 33) {
            thesis.setRegistrationEmailSent(parseCsvBoolean(fields[33], "registration_email_sent"));
        }
        if (fields.length > 34) {
            thesis.setSubmissionEmailSent(parseCsvBoolean(fields[34], "submission_email_sent"));
        }
        if (fields.length > 35) {
            thesis.setDeadlineEmailSent(parseCsvBoolean(fields[35], "deadline_email_sent"));
        }

        ThesisValidation.sanitizeThesis(thesis);

        String studentId = thesis.getStudentId();
        String degree = thesis.getDegree();
        String fieldOfStudy = thesis.getFieldOfStudy();
        if (studentId == null || studentId.isEmpty() || degree == null || degree.isEmpty() ||
            fieldOfStudy == null || fieldOfStudy.isEmpty()) {
            result.addError(i18n.getString("importexport.result.error.required.key.fields", row.lineNumber));
            return null;
        }

        List<String> validationErrors = ThesisValidation.validateThesisData(thesis);
        if (!validationErrors.isEmpty()) {
            result.addError(i18n.getString("importexport.result.error.line", row.lineNumber, String.join("; ", validationErrors)));
            return null;
        }

        return thesis;
    }

    private boolean tryPersistChunk(List<RowContext> chunk) {
        try (Session session = app.config.HibernateUtil.getSessionFactory().openSession()) {
            Transaction transaction = session.beginTransaction();
            try {
                for (RowContext row : chunk) {
                    session.persist(copyThesis(row.thesis));
                }
                session.flush();
                transaction.commit();
                return true;
            } catch (Exception e) {
                rollbackQuietly(transaction);
                LogManager.logSystemError("Chunk import failed, falling back to row-level processing", e);
                return false;
            }
        } catch (Exception e) {
            LogManager.logSystemError("Could not open CSV import session", e);
            return false;
        }
    }

    private void persistSingleRow(RowContext row, ImportResult result, boolean generateReport) {
        try (Session session = app.config.HibernateUtil.getSessionFactory().openSession()) {
            Transaction transaction = session.beginTransaction();
            try {
                session.persist(copyThesis(row.thesis));
                session.flush();
                transaction.commit();
                result.addImported(i18n.getString("importexport.result.created", row.lineNumber, row.thesis.getStudentId()));
                return;
            } catch (Exception e) {
                rollbackQuietly(transaction);
                recordRowPersistenceFailure(row, result, generateReport, e);
            }
        } catch (Exception e) {
            recordRowPersistenceFailure(row, result, generateReport, e);
        }
    }

    private void recordRowPersistenceFailure(
            RowContext row,
            ImportResult result,
            boolean generateReport,
            Exception exception) {
        if (isDuplicateViolation(exception)) {
            recordDuplicate(row, result, generateReport);
            return;
        }

        result.addError(i18n.getString("importexport.result.error.line", row.lineNumber, exception.getMessage()));
        LogManager.logSystemError("CSV import error at line " + row.lineNumber, exception);
    }

    private void recordDuplicate(RowContext row, ImportResult result, boolean generateReport) {
        result.addSkipped(i18n.getString("importexport.result.skipped.duplicate", row.lineNumber));
        if (!generateReport) {
            return;
        }
        String submittedDateDisplay = row.thesis.getSubmittedDate() != null
            ? row.thesis.getSubmittedDate().toString()
            : i18n.getString("common.na");
        result.addReported(i18n.getString(
            "importexport.result.reported.duplicate",
            row.lineNumber,
            row.thesis.getStudentId(),
            row.thesis.getDegree(),
            row.thesis.getFieldOfStudy(),
            submittedDateDisplay
        ));
    }

    private void rollbackQuietly(Transaction transaction) {
        if (transaction == null || !transaction.getStatus().canRollback()) {
            return;
        }
        try {
            transaction.rollback();
        } catch (Exception rollbackError) {
            LogManager.logSystemError("CSV import rollback failed", rollbackError);
        }
    }

    private void ensureImportNotCancelled() throws ImportCancelledException {
        if (Thread.currentThread().isInterrupted()) {
            throw new ImportCancelledException();
        }
    }

    private boolean isDuplicateViolation(Throwable throwable) {
        Throwable current = throwable;
        while (current != null) {
            if (current instanceof ConstraintViolationException) {
                return true;
            }
            if (current instanceof java.sql.SQLIntegrityConstraintViolationException) {
                return true;
            }
            if (current instanceof java.sql.SQLException sqlException) {
                if ("23505".equals(sqlException.getSQLState())) {
                    return true;
                }
            }
            current = current.getCause();
        }
        return false;
    }

    private void updateImportProgress(ProgressCallback progressCallback, int processedRows, int totalRows) {
        if (progressCallback == null) {
            return;
        }

        double percentage = 10 + (processedRows * 85.0 / totalRows);
        progressCallback.onProgress(Math.min(percentage, 95));
    }

    private Thesis copyThesis(Thesis source) {
        Thesis copy = new Thesis();
        copy.setStudentId(source.getStudentId());
        copy.setName(source.getName());
        copy.setSurname(source.getSurname());
        copy.setUniEmail(source.getUniEmail());
        copy.setPrivateEmail(source.getPrivateEmail());
        copy.setPhone(source.getPhone());
        copy.setPostalAddress(source.getPostalAddress());
        copy.setDob(source.getDob());
        copy.setBirthPlace(source.getBirthPlace());
        copy.setDegree(source.getDegree());
        copy.setFieldOfStudy(source.getFieldOfStudy());
        copy.setExaminationRegulations(source.getExaminationRegulations());
        copy.setTitle(source.getTitle());
        copy.setExaminer(source.getExaminer());
        copy.setReviewer(source.getReviewer());
        copy.setStartDate(source.getStartDate());
        copy.setEndDate(source.getEndDate());
        copy.setSubmittedDate(source.getSubmittedDate());
        copy.setPreferredLang(source.getPreferredLang());
        copy.setAlumniParticipation(source.getAlumniParticipation());
        copy.setRequirementMet(source.getRequirementMet());
        copy.setComment(source.getComment());
        copy.setResearchGroup(source.getResearchGroup());
        copy.setExtension1(source.getExtension1());
        copy.setExtension2(source.getExtension2());
        copy.setFirstReviewDeadline(source.getFirstReviewDeadline());
        copy.setFirstReviewReceivedDate(source.getFirstReviewReceivedDate());
        copy.setDefenseDate(source.getDefenseDate());
        copy.setDegreeCompletionDate(source.getDegreeCompletionDate());
        copy.setCertificateIssued(source.getCertificateIssued());
        copy.setCertificateIssueDate(source.getCertificateIssueDate());
        copy.setFormVersion(source.getFormVersion());
        copy.setIsExternalThesis(source.getIsExternalThesis());
        copy.setRegistrationEmailSent(source.getRegistrationEmailSent());
        copy.setSubmissionEmailSent(source.getSubmissionEmailSent());
        copy.setDeadlineEmailSent(source.getDeadlineEmailSent());
        return copy;
    }

    private static class RowContext {
        private final int lineNumber;
        private final String[] fields;
        private Thesis thesis;

        private RowContext(int lineNumber, String[] fields) {
            this.lineNumber = lineNumber;
            this.fields = fields;
        }
    }
    
    // ============ HELPER METHODS ============
    
    private boolean parseCsvBoolean(String value, String fieldName) {
        try {
            return CsvParsing.parseBoolean(value);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(i18n.getString("importexport.result.error.boolean.format", fieldName));
        }
    }

    /**
     * Generate a duplicate report file for manual review.
     * Creates a text file listing all duplicate records found with their row numbers.
     */
    private String generateDuplicateReport(File originalFile, ImportResult result) throws IOException {
        // Create report file path based on original file
        String originalPath = originalFile.getAbsolutePath();
        String reportPath = originalPath.replaceAll("\\.csv$", "_duplicate_report.txt");
        File reportFile = new File(reportPath);
        
        // Write report content
        try (BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(reportFile), StandardCharsets.UTF_8))) {
            
            writer.write("===================================================\n");
            writer.write("    DUPLICATE RECORDS REPORT - MANUAL REVIEW\n");
            writer.write("===================================================\n\n");
            writer.write("Original Import File: " + originalFile.getName() + "\n");
            writer.write("Report Generated: " + java.time.LocalDateTime.now() + "\n");
            writer.write("Total Duplicates Found: " + result.getTotalReported() + "\n");
            writer.write("Total New Records: " + result.getTotalImported() + "\n");
            writer.write("Total Errors: " + result.getTotalErrors() + "\n\n");
            writer.write("---------------------------------------------------\n");
            writer.write("DUPLICATE RECORDS:\n");
            writer.write("---------------------------------------------------\n\n");
            
            // Write each duplicate record
            for (String reportEntry : result.getReported()) {
                writer.write(reportEntry + "\n");
            }
            
            // Add instructions for manual review
            writer.write("\n---------------------------------------------------\n");
            writer.write("INSTRUCTIONS FOR MANUAL REVIEW:\n");
            writer.write("---------------------------------------------------\n");
            writer.write("1. Review each duplicate record listed above\n");
            writer.write("2. Check the original CSV file at the specified row number\n");
            writer.write("3. Determine if the record should be:\n");
            writer.write("   - Skipped (data is already correct)\n");
            writer.write("   - Corrected in the CSV and re-imported\n");
            writer.write("4. The composite key (student_id + degree + field_of_study + submitted_date)\n");
            writer.write("   identifies unique records in the system\n\n");
            
            writer.write("===================================================\n");
            writer.write("              END OF REPORT\n");
            writer.write("===================================================\n");
        }
        
        return reportPath;
    }
    
    // ============ RESULT CLASS ============
    
    public static class ImportResult {
        private final List<String> imported = new ArrayList<>();
        private final List<String> updated = new ArrayList<>();
        private final List<String> skipped = new ArrayList<>();
        private final List<String> errors = new ArrayList<>();
        private final List<String> reported = new ArrayList<>();
        private String reportFilePath;
        
        public void addImported(String message) { imported.add(message); }
        public void addUpdated(String message) { updated.add(message); }
        public void addSkipped(String message) { skipped.add(message); }
        public void addError(String message) { errors.add(message); }
        public void addReported(String message) { reported.add(message); }
        
        public List<String> getImported() { return imported; }
        public List<String> getUpdated() { return updated; }
        public List<String> getSkipped() { return skipped; }
        public List<String> getErrors() { return errors; }
        public List<String> getReported() { return reported; }
        
        public int getTotalImported() { return imported.size(); }
        public int getTotalUpdated() { return updated.size(); }
        public int getTotalSkipped() { return skipped.size(); }
        public int getTotalErrors() { return errors.size(); }
        public int getTotalReported() { return reported.size(); }
        
        public String getReportFilePath() { return reportFilePath; }
        public void setReportFilePath(String path) { this.reportFilePath = path; }
        
        public boolean hasErrors() { return !errors.isEmpty(); }
        public boolean isSuccess() { return errors.isEmpty() && (imported.size() > 0 || updated.size() > 0); }
    }

    /** Signals a user-requested import cancellation between transaction batches. */
    public static class ImportCancelledException extends IOException {
        public ImportCancelledException() {
            super("Import cancelled by user");
        }
    }
}
