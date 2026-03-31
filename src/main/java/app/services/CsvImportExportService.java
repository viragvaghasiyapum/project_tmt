package app.services;

import app.entities.Student;
import app.entities.Thesis;
import app.config.SessionManager;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

public class CsvImportExportService {
    
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final String CSV_DELIMITER = ",";
    private static final String CSV_QUOTE = "\"";
    
    private final StudentService studentService;
    private final ThesisService thesisService;
    
    public CsvImportExportService() {
        this.studentService = new StudentService();
        this.thesisService = new ThesisService();
    }
    
    // ============ EXPORT METHODS ============
    
    public void exportCombinedToCSV(File file) throws IOException {
        exportCombinedToCSV(file, null, null);
    }
    
    public void exportCombinedToCSV(File file, Instant fromDate, Instant toDate) throws IOException {
        List<Thesis> thesisList;
        
        // Use optimized date-filtered query if date range provided
        if (fromDate != null && toDate != null) {
            thesisList = thesisService.getAllByDateRange(fromDate, toDate);
        } else {
            thesisList = thesisService.getAll();
        }
        
        exportThesisListToCSV(file, thesisList);
    }
    
    public void exportSelectedToCSV(File file, List<Thesis> thesisList) throws IOException {
        exportThesisListToCSV(file, thesisList);
    }
    
    private void exportThesisListToCSV(File file, List<Thesis> thesisList) throws IOException {
        try (BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8))) {
            
            // Write BOM for Excel compatibility
            writer.write('\ufeff');
            
            // Write header with all fields from both tables
            writer.write("student_id,name,surname,uni_email,private_email,phone,postal_address," +
                        "dob,birth_place,degree,field_of_study,examination_regulations," +
                        "title,examiner,reviewer,start_date,end_date,submitted_date," +
                        "preferred_lang,alumni_participation,requirement_met,comment\n");
            
            // Write data
            for (Thesis thesis : thesisList) {
                Student student = thesis.getStudent();
                writer.write(String.format("%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s\n",
                    escapeCsv(student.getStudentId()),
                    escapeCsv(student.getName()),
                    escapeCsv(student.getSurname()),
                    escapeCsv(student.getUniEmail()),
                    escapeCsv(student.getPrivateEmail()),
                    escapeCsv(student.getPhone()),
                    escapeCsv(student.getPostalAddress()),
                    student.getDob() != null ? student.getDob().format(DATE_FORMATTER) : "",
                    escapeCsv(student.getBirthPlace()),
                    escapeCsv(student.getDegree()),
                    escapeCsv(student.getFieldOfStudy()),
                    escapeCsv(student.getExaminationRegulations()),
                    escapeCsv(thesis.getTitle()),
                    escapeCsv(thesis.getExaminer()),
                    escapeCsv(thesis.getReviewer()),
                    thesis.getStartDate() != null ? thesis.getStartDate().format(DATE_FORMATTER) : "",
                    thesis.getEndDate() != null ? thesis.getEndDate().format(DATE_FORMATTER) : "",
                    thesis.getSubmittedDate() != null ? thesis.getSubmittedDate().format(DATE_FORMATTER) : "",
                    escapeCsv(thesis.getPreferredLang()),
                    thesis.getAlumniParticipation() != null ? thesis.getAlumniParticipation().toString() : "false",
                    thesis.getRequirementMet() != null ? thesis.getRequirementMet().toString() : "false",
                    escapeCsv(thesis.getComment())
                ));
            }
        }
    }
    
    // ============ IMPORT METHODS ============
    
    public ImportResult importCombinedFromCSV(File file, boolean skipDuplicates) throws IOException {
        ImportResult result = new ImportResult();
        
        // Use batch processing for better performance
        org.hibernate.Session session = null;
        org.hibernate.Transaction transaction = null;
        final int BATCH_SIZE = 50; // Flush every 50 entities
        int entityCount = 0;
        
        try {
            session = app.config.HibernateUtil.getSessionFactory().openSession();
            transaction = session.beginTransaction();
            
            BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8));
            
            // Skip BOM if present
            reader.mark(1);
            if (reader.read() != 0xFEFF) {
                reader.reset();
            }
            
            // Read and skip header
            String headerLine = reader.readLine();
            if (headerLine == null) {
                reader.close();
                throw new IOException("CSV file is empty");
            }
            
            String line;
            int lineNumber = 2; // Start from 2 (after header)
            
            while ((line = reader.readLine()) != null) {
                if (line.trim().isEmpty()) {
                    continue;
                }
                
                try {
                    String[] fields = parseCsvLine(line);
                    
                    if (fields.length < 22) {
                        result.addError("Line " + lineNumber + ": Insufficient fields (expected 22, got " + fields.length + ")");
                        lineNumber++;
                        continue;
                    }
                    
                    // Parse student data
                    String studentId = fields[0].trim();
                    
                    // Check if student exists using current session
                    Student existingStudent = session.createQuery(
                        "FROM Student WHERE studentId = :studentId", Student.class)
                        .setParameter("studentId", studentId)
                        .uniqueResult();
                    
                    final Student student;
                    if (existingStudent == null) {
                        // Create new student
                        student = new Student();
                        student.setStudentId(fields[0].trim());
                        student.setName(fields[1].trim());
                        student.setSurname(fields[2].trim());
                        student.setUniEmail(fields[3].trim());
                        student.setPrivateEmail(fields[4].trim());
                        student.setPhone(fields[5].trim());
                        student.setPostalAddress(fields[6].trim());
                        
                        if (!fields[7].trim().isEmpty()) {
                            student.setDob(LocalDate.parse(fields[7].trim(), DATE_FORMATTER));
                        }
                        
                        student.setBirthPlace(fields[8].trim());
                        student.setDegree(fields[9].trim());
                        student.setFieldOfStudy(fields[10].trim());
                        student.setExaminationRegulations(fields[11].trim());
                        
                        session.persist(student);
                        result.addImported("Line " + lineNumber + ": Created student - " + studentId);
                    } else {
                        // Update existing student
                        student = existingStudent;
                        student.setName(fields[1].trim());
                        student.setSurname(fields[2].trim());
                        student.setUniEmail(fields[3].trim());
                        student.setPrivateEmail(fields[4].trim());
                        student.setPhone(fields[5].trim());
                        student.setPostalAddress(fields[6].trim());
                        
                        if (!fields[7].trim().isEmpty()) {
                            student.setDob(LocalDate.parse(fields[7].trim(), DATE_FORMATTER));
                        }
                        
                        student.setBirthPlace(fields[8].trim());
                        student.setDegree(fields[9].trim());
                        student.setFieldOfStudy(fields[10].trim());
                        student.setExaminationRegulations(fields[11].trim());
                        
                        session.merge(student);
                        result.addUpdated("Line " + lineNumber + ": Updated student - " + studentId);
                    }
                    
                    entityCount++;
                    
                    // Parse thesis data
                    String thesisTitle = fields[12].trim();
                    
                    if (!thesisTitle.isEmpty()) {
                        // Check if thesis exists using current session
                        Thesis thesis = session.createQuery(
                            "FROM Thesis t WHERE t.student.studentId = :studentId AND t.title = :title", Thesis.class)
                            .setParameter("studentId", studentId)
                            .setParameter("title", thesisTitle)
                            .uniqueResult();
                        
                        if (thesis == null) {
                            // Create new thesis
                            thesis = new Thesis();
                            thesis.setStudent(student);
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
                            
                            thesis.setPreferredLang(fields[18].trim().isEmpty() ? "DE" : fields[18].trim());
                            thesis.setAlumniParticipation(Boolean.parseBoolean(fields[19].trim()));
                            thesis.setRequirementMet(Boolean.parseBoolean(fields[20].trim()));
                            thesis.setComment(fields[21].trim());
                            
                            session.persist(thesis);
                            result.addImported("Line " + lineNumber + ": Created thesis - " + thesisTitle);
                        } else if (!skipDuplicates) {
                            // Update existing thesis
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
                            
                            thesis.setPreferredLang(fields[18].trim().isEmpty() ? "DE" : fields[18].trim());
                            thesis.setAlumniParticipation(Boolean.parseBoolean(fields[19].trim()));
                            thesis.setRequirementMet(Boolean.parseBoolean(fields[20].trim()));
                            thesis.setComment(fields[21].trim());
                            
                            session.merge(thesis);
                            result.addUpdated("Line " + lineNumber + ": Updated thesis - " + thesisTitle);
                        } else {
                            result.addSkipped("Line " + lineNumber + ": Duplicate thesis - " + thesisTitle);
                        }
                        
                        entityCount++;
                    }
                    
                    // Batch flush and clear to prevent memory issues
                    if (entityCount % BATCH_SIZE == 0) {
                        session.flush();
                        session.clear();
                    }
                    
                } catch (Exception e) {
                    result.addError("Line " + lineNumber + ": " + e.getMessage());
                    e.printStackTrace();
                }
                
                lineNumber++;
            }
            
            reader.close();
            
            // Final flush for remaining entities
            session.flush();
            transaction.commit();
            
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
        
        return result;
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
    
    // ============ RESULT CLASS ============
    
    public static class ImportResult {
        private final List<String> imported = new ArrayList<>();
        private final List<String> updated = new ArrayList<>();
        private final List<String> skipped = new ArrayList<>();
        private final List<String> errors = new ArrayList<>();
        
        public void addImported(String message) { imported.add(message); }
        public void addUpdated(String message) { updated.add(message); }
        public void addSkipped(String message) { skipped.add(message); }
        public void addError(String message) { errors.add(message); }
        
        public List<String> getImported() { return imported; }
        public List<String> getUpdated() { return updated; }
        public List<String> getSkipped() { return skipped; }
        public List<String> getErrors() { return errors; }
        
        public int getTotalImported() { return imported.size(); }
        public int getTotalUpdated() { return updated.size(); }
        public int getTotalSkipped() { return skipped.size(); }
        public int getTotalErrors() { return errors.size(); }
        
        public boolean hasErrors() { return !errors.isEmpty(); }
        public boolean isSuccess() { return errors.isEmpty() && (imported.size() > 0 || updated.size() > 0); }
    }
}
