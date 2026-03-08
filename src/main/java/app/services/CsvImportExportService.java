package app.services;

import app.entities.Thesis;
import app.config.LogManager;
import app.utils.I18nManager;
import app.utils.ThesisValidation;

import java.io.*;
import java.nio.charset.StandardCharsets;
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
    private static final String CSV_DELIMITER = ",";
    private static final String CSV_QUOTE = "\"";
    private static final String CSV_HEADER = "student_id,name,surname,uni_email,private_email,phone,postal_address," +
            "dob,birth_place,degree,field_of_study,examination_regulations," +
            "title,examiner,reviewer,start_date,end_date,submitted_date," +
            "preferred_lang,alumni_participation,requirement_met,comment," +
            "research_group,extension_1,extension_2,first_review_deadline," +
            "first_review_received_date,defense_date,degree_completion_date," +
            "certificate_issued,certificate_issue_date,form_version,is_external_thesis";
    
    private final ThesisService thesisService;
    
    public CsvImportExportService() {
        this.thesisService = new ThesisService();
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
        return String.format("%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s\n",
            escapeCsv(thesis.getStudentId()),
            escapeCsv(thesis.getName()),
            escapeCsv(thesis.getSurname()),
            escapeCsv(thesis.getUniEmail()),
            escapeCsv(thesis.getPrivateEmail()),
            escapeCsv(thesis.getPhone()),
            escapeCsv(thesis.getPostalAddress()),
            thesis.getDob() != null ? thesis.getDob().format(DATE_FORMATTER) : "",
            escapeCsv(thesis.getBirthPlace()),
            escapeCsv(thesis.getDegree()),
            escapeCsv(thesis.getFieldOfStudy()),
            escapeCsv(thesis.getExaminationRegulations()),
            escapeCsv(thesis.getTitle()),
            escapeCsv(thesis.getExaminer()),
            escapeCsv(thesis.getReviewer()),
            thesis.getStartDate() != null ? thesis.getStartDate().format(DATE_FORMATTER) : "",
            thesis.getEndDate() != null ? thesis.getEndDate().format(DATE_FORMATTER) : "",
            thesis.getSubmittedDate() != null ? thesis.getSubmittedDate().format(DATE_FORMATTER) : "",
            escapeCsv(I18nManager.normalizeLanguageCode(thesis.getPreferredLang())),
            thesis.getAlumniParticipation() != null ? thesis.getAlumniParticipation().toString() : "false",
            thesis.getRequirementMet() != null ? thesis.getRequirementMet().toString() : "false",
            escapeCsv(thesis.getComment()),
            escapeCsv(thesis.getResearchGroup()),
            thesis.getExtension1() != null ? thesis.getExtension1().format(DATE_FORMATTER) : "",
            thesis.getExtension2() != null ? thesis.getExtension2().format(DATE_FORMATTER) : "",
            thesis.getFirstReviewDeadline() != null ? thesis.getFirstReviewDeadline().format(DATE_FORMATTER) : "",
            thesis.getFirstReviewReceivedDate() != null ? thesis.getFirstReviewReceivedDate().format(DATE_FORMATTER) : "",
            thesis.getDefenseDate() != null ? thesis.getDefenseDate().format(DATE_FORMATTER) : "",
            thesis.getDegreeCompletionDate() != null ? thesis.getDegreeCompletionDate().format(DATE_FORMATTER) : "",
            thesis.getCertificateIssued() != null ? thesis.getCertificateIssued().toString() : "false",
            thesis.getCertificateIssueDate() != null ? thesis.getCertificateIssueDate().format(DATE_FORMATTER) : "",
            escapeCsv(thesis.getFormVersion()),
            thesis.getIsExternalThesis() != null ? thesis.getIsExternalThesis().toString() : "false"
        );
    }
    
    // ============ IMPORT METHODS ============
    
    public ImportResult importCombinedFromCSV(File file, boolean skipDuplicates, boolean generateReport) throws IOException {
        return importCombinedFromCSV(file, skipDuplicates, generateReport, null);
    }
    
    public ImportResult importCombinedFromCSV(File file, boolean skipDuplicates, boolean generateReport, ProgressCallback progressCallback) throws IOException {
        ImportResult result = new ImportResult();
        
        // Use batch processing for better performance
        org.hibernate.Session session = null;
        org.hibernate.Transaction transaction = null;
        final int BATCH_SIZE = 50; // Flush every 50 entities
        int entityCount = 0;
        
        if (progressCallback != null) {
            progressCallback.onProgress(0);
        }
        
        // Phase 1: Parse all rows
        List<String[]> allRows = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
            // Skip BOM if present
            reader.mark(1);
            if (reader.read() != 0xFEFF) {
                reader.reset();
            }
            // Read and skip header
            String headerLine = reader.readLine();
            if (headerLine == null) {
                throw new IOException("CSV file is empty");
            }
            String line;
            while ((line = reader.readLine()) != null) {
                if (!line.trim().isEmpty()) {
                    String[] fields = parseCsvLine(line);
                    allRows.add(fields);
                }
            }
        }
        
        // Report initial parsing complete (10% of total progress)
        if (progressCallback != null) {
            progressCallback.onProgress(10);
        }
        
        final int totalRows = allRows.size();

        try {
            session = app.config.HibernateUtil.getSessionFactory().openSession();
            transaction = session.beginTransaction();
            int lineNumber = 2; // Start from 2 (after header)
            int processedRows = 0;

            for (String[] fields : allRows) {
                try {
                    if (fields.length < 22) {
                        result.addError("Line " + lineNumber + ": Insufficient fields (expected at least 22, got " + fields.length + ")");
                        lineNumber++;
                        continue;
                    }

                    // Parse student/thesis data
                    String studentId = fields[0].trim();
                    String degree = fields[9].trim();
                    String fieldOfStudy = fields[10].trim();
                    LocalDate submittedDate = null;
                    if (!fields[17].trim().isEmpty()) {
                        submittedDate = LocalDate.parse(fields[17].trim(), DATE_FORMATTER);
                    }

                    if (studentId.isEmpty() || degree.isEmpty() || fieldOfStudy.isEmpty()) {
                        result.addError("Line " + lineNumber + ": Student ID, degree, and field of study are required");
                        lineNumber++;
                        continue;
                    }

                    // Use existsDuplicate for composite key check
                    boolean duplicateExists = ThesisValidation.existsDuplicate(studentId, degree, fieldOfStudy, submittedDate, null);

                    // Create thesis object and populate all fields
                    Thesis thesis = new Thesis();
                    
                    // Student information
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
                    
                    // Thesis information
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
                    thesis.setPreferredLang(I18nManager.normalizeLanguageCode(preferredLanguage));
                    thesis.setAlumniParticipation(Boolean.parseBoolean(fields[19].trim()));
                    thesis.setRequirementMet(Boolean.parseBoolean(fields[20].trim()));
                    thesis.setComment(fields[21].trim());
                    
                    // Additional fields (indices 22-32)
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
                        thesis.setCertificateIssued(Boolean.parseBoolean(fields[29].trim()));
                    }
                    if (fields.length > 30 && !fields[30].trim().isEmpty()) {
                        thesis.setCertificateIssueDate(LocalDate.parse(fields[30].trim(), DATE_FORMATTER));
                    }
                    if (fields.length > 31 && !fields[31].trim().isEmpty()) {
                        thesis.setFormVersion(fields[31].trim());
                    }
                    if (fields.length > 32 && !fields[32].trim().isEmpty()) {
                        thesis.setIsExternalThesis(Boolean.parseBoolean(fields[32].trim()));
                    }
                    
                    // Validate all fields using ThesisValidation
                    String validationError = validateImportedThesis(thesis, lineNumber);
                    if (validationError != null) {
                        result.addError(validationError);
                    } else {
                        // Handle based on mode: report, skip, or update
                        if (!duplicateExists) {
                            // No duplicate - create new record
                            if (!generateReport) {
                                session.persist(thesis);
                            }
                            result.addImported("Line " + lineNumber + ": Created thesis for student " + studentId);
                        } else if (generateReport) {
                            // Duplicate exists and user wants report - add to report list
                            result.addReported("Row " + lineNumber + ": Duplicate found (student_id=" + studentId + 
                                             ", degree=" + degree + ", field_of_study=" + fieldOfStudy + 
                                             ", submitted_date=" + (submittedDate != null ? submittedDate : "null") + ")");
                        } else if (!skipDuplicates) {
                            // Duplicate exists and user wants to update - find and update existing
                            Thesis existing = thesisService.findByCompositeKey(studentId, degree, fieldOfStudy, submittedDate);
                            if (existing != null) {
                                // Preserve ID and timestamps
                                thesis.setId(existing.getId());
                                thesis.setCreatedAt(existing.getCreatedAt());
                                // updatedAt will be set automatically by @UpdateTimestamp
                                
                                // Merge (update) the existing record
                                session.merge(thesis);
                                result.addUpdated("Line " + lineNumber + ": Updated thesis for student " + studentId);
                            } else {
                                // Shouldn't happen, but handle gracefully
                                result.addError("Line " + lineNumber + ": Duplicate detected but record not found");
                            }
                        } else {
                            // Duplicate exists and user wants to skip
                            result.addSkipped("Line " + lineNumber + ": Duplicate thesis for student_id + degree + field_of_study + submitted_date");
                        }
                    }
                    
                    entityCount++;
                    processedRows++;
                    
                    // Batch flush and clear to prevent memory issues
                    if (entityCount % BATCH_SIZE == 0) {
                        session.flush();
                        session.clear();
                    }
                    
                    // Update progress every 5 rows or on the last row
                    // Progress from 10% (parsing done) to 95% (processing complete)
                    if (progressCallback != null && (processedRows % 5 == 0 || processedRows == totalRows)) {
                        double percentage = 10 + (processedRows * 85.0 / totalRows);
                        progressCallback.onProgress(Math.min(percentage, 95));
                    }
                    
                } catch (Exception e) {
                    result.addError("Line " + lineNumber + ": " + e.getMessage());
                    LogManager.logSystemError("CSV import error at line " + lineNumber, e);
                    processedRows++;
                    
                    // Update progress even on errors
                    if (progressCallback != null && (processedRows % 5 == 0 || processedRows == totalRows)) {
                        double percentage = 10 + (processedRows * 85.0 / totalRows);
                        progressCallback.onProgress(Math.min(percentage, 95));
                    }
                }
                
                lineNumber++;
            }
            
            // Final flush for remaining entities
            if (!generateReport) {
                session.flush();
            }
            transaction.commit();
            
            // Report commit complete (95% of total progress)
            if (progressCallback != null) {
                progressCallback.onProgress(95);
            };
            
        } catch (Exception e) {
            if (transaction != null && transaction.getStatus().canRollback()) {
                transaction.rollback();
            }
            throw new IOException("Failed to import CSV: " + e.getMessage(), e);
        } finally {
            if (session != null && session.isOpen()) {
                session.close();
            }
        }
        
        // Generate report file if in report mode and duplicates were found
        if (generateReport && result.getTotalReported() > 0) {
            String reportPath = generateDuplicateReport(file, result);
            result.setReportFilePath(reportPath);
        }
        
        // Report completion (100% of total progress)
        if (progressCallback != null) {
            progressCallback.onProgress(100);
        }
        
        return result;
    }
    
    /**
     * Validate imported thesis fields using centralized validation
     */
    private String validateImportedThesis(Thesis thesis, int lineNumber) {
        StringBuilder errors = new StringBuilder();
        String error;
        
        // Student field validations
        error = ThesisValidation.validateStudentId(thesis.getStudentId(), true);
        if (error != null) errors.append(error).append("; ");
        
        error = ThesisValidation.validateFirstName(thesis.getName(), true);
        if (error != null) errors.append(error).append("; ");
        
        error = ThesisValidation.validateSurname(thesis.getSurname(), true);
        if (error != null) errors.append(error).append("; ");
        
        error = ThesisValidation.validateUniversityEmail(thesis.getUniEmail(), true);
        if (error != null) errors.append(error).append("; ");
        
        error = ThesisValidation.validatePrivateEmail(thesis.getPrivateEmail(), false);
        if (error != null) errors.append(error).append("; ");
        
        error = ThesisValidation.validatePhone(thesis.getPhone(), false);
        if (error != null) errors.append(error).append("; ");
        
        error = ThesisValidation.validateDegree(thesis.getDegree(), true);
        if (error != null) errors.append(error).append("; ");
        
        error = ThesisValidation.validateFieldOfStudy(thesis.getFieldOfStudy(), true);
        if (error != null) errors.append(error).append("; ");
        
        error = ThesisValidation.validateExaminationRegulations(thesis.getExaminationRegulations(), true);
        if (error != null) errors.append(error).append("; ");
        
        error = ThesisValidation.validateDateOfBirth(thesis.getDob(), true);
        if (error != null) errors.append(error).append("; ");
        
        error = ThesisValidation.validateBirthPlace(thesis.getBirthPlace(), true);
        if (error != null) errors.append(error).append("; ");
        
        // Thesis field validations
        error = ThesisValidation.validateTitle(thesis.getTitle(), true);
        if (error != null) errors.append(error).append("; ");
        
        error = ThesisValidation.validateExaminer(thesis.getExaminer(), true);
        if (error != null) errors.append(error).append("; ");
        
        error = ThesisValidation.validateReviewer(thesis.getReviewer(), true);
        if (error != null) errors.append(error).append("; ");
        
        error = ThesisValidation.validateStartDate(thesis.getStartDate(), true);
        if (error != null) errors.append(error).append("; ");
        
        error = ThesisValidation.validateEndDate(thesis.getEndDate(), false);
        if (error != null) errors.append(error).append("; ");
        
        error = ThesisValidation.validateSubmittedDate(thesis.getSubmittedDate(), false);
        if (error != null) errors.append(error).append("; ");
        
        error = ThesisValidation.validatePreferredLanguage(thesis.getPreferredLang(), true);
        if (error != null) errors.append(error).append("; ");
        
        // Comprehensive date chronology validations
        java.util.List<String> dateErrors = ThesisValidation.validateAllDateChronology(
            thesis.getStartDate(),
            thesis.getEndDate(),
            thesis.getSubmittedDate(),
            thesis.getFirstReviewDeadline(),
            thesis.getFirstReviewReceivedDate(),
            thesis.getDefenseDate(),
            thesis.getDegreeCompletionDate(),
            thesis.getCertificateIssueDate()
        );
        for (String dateError : dateErrors) {
            errors.append(dateError).append("; ");
        }
        
        if (errors.length() > 0) {
            // Remove trailing "; "
            String errorStr = errors.toString();
            if (errorStr.endsWith("; ")) {
                errorStr = errorStr.substring(0, errorStr.length() - 2);
            }
            return "Line " + lineNumber + ": " + errorStr;
        }
        
        return null;
    }
    
    // ============ HELPER METHODS ============
    
    private String escapeCsv(String value) {
        if (value == null) {
            return "";
        }
        
        // If value contains comma, quote, or newline, wrap in quotes and escape internal quotes
        if (value.contains(CSV_DELIMITER) || value.contains(CSV_QUOTE) || value.contains("\n")) {
            return CSV_QUOTE + value.replace(CSV_QUOTE, CSV_QUOTE + CSV_QUOTE) + CSV_QUOTE;
        }
        
        return value;
    }
    
    private String[] parseCsvLine(String line) {
        List<String> fields = new ArrayList<>();
        StringBuilder currentField = new StringBuilder();
        boolean inQuotes = false;
        
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            
            if (c == '"') {
                if (inQuotes && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    // Double quote - escaped quote
                    currentField.append('"');
                    i++; // Skip next quote
                } else {
                    // Toggle quote mode
                    inQuotes = !inQuotes;
                }
            } else if (c == ',' && !inQuotes) {
                // End of field
                fields.add(currentField.toString());
                currentField = new StringBuilder();
            } else {
                currentField.append(c);
            }
        }
        
        // Add last field
        fields.add(currentField.toString());
        
        return fields.toArray(new String[0]);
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
            writer.write("   - Updated (re-import with 'Update existing records' option)\n");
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
}
