package app.services;

import app.entities.Student;
import app.entities.Thesis;
import app.integration.IntegrationTestBase;
import org.junit.jupiter.api.Test;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.Duration;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class CsvImportExportStressIT extends IntegrationTestBase {

    private static final String HEADER = "student_id,name,surname,uni_email,private_email,phone,postal_address,dob,birth_place,degree,field_of_study,examination_regulations,title,examiner,reviewer,start_date,end_date,submitted_date,preferred_lang,alumni_participation,requirement_met,comment\n";

    private int getRows() {
        return Integer.parseInt(System.getProperty("tmt.csv.stress.rows", "3000"));
    }

    private long getImportMaxSeconds() {
        return Long.parseLong(System.getProperty("tmt.csv.import.max.seconds", "120"));
    }

    private long getExportMaxSeconds() {
        return Long.parseLong(System.getProperty("tmt.csv.export.max.seconds", "90"));
    }

    private File createLargeCsv(int rows) throws Exception {
        File file = File.createTempFile("csv-stress-", ".csv");

        try (BufferedWriter writer = new BufferedWriter(new FileWriter(file, StandardCharsets.UTF_8))) {
            writer.write(HEADER);

            for (int i = 0; i < rows; i++) {
                String studentId = "STRESS-" + i;
                String line = String.format(
                        "%s,Name%s,Surname%s,%s@uni.de,%s@example.com,+49123%s,Street %s,2000-01-01,Marburg,MSc,Computer Science,PO2024,Thesis %s,Prof %s,Dr %s,2025-01-01,2025-06-01,,EN,false,true,comment %s\n",
                        studentId, i, i, studentId.toLowerCase(), studentId.toLowerCase(), i, i, i, i, i, i
                );
                writer.write(line);
            }
        }

        return file;
    }

    @Test
    void import_large_csv_is_robust_and_within_practical_time() throws Exception {
        CsvImportExportService csvService = new CsvImportExportService();
        StudentService studentService = new StudentService();
        ThesisService thesisService = new ThesisService();

        int rows = getRows();
        File file = createLargeCsv(rows);

        long startNs = System.nanoTime();
        CsvImportExportService.ImportResult result = csvService.importCombinedFromCSV(file, false);
        long durationSeconds = Duration.ofNanos(System.nanoTime() - startNs).toSeconds();

        assertFalse(result.hasErrors(), "Import should be robust for well-formed large CSV");
        assertEquals(rows, studentService.count(null));
        assertEquals(rows, thesisService.count(null));
        assertTrue(durationSeconds <= getImportMaxSeconds(),
                "Import took too long: " + durationSeconds + "s for rows=" + rows);

        assertTrue(file.delete());
    }

    @Test
    void export_large_csv_completes_and_contains_expected_volume() throws Exception {
        CsvImportExportService csvService = new CsvImportExportService();
        StudentService studentService = new StudentService();
        ThesisService thesisService = new ThesisService();

        int rows = getRows();

        for (int i = 0; i < rows; i++) {
            Student student = new Student("ExName" + i, "ExSurname" + i, "export" + i + "@uni.de");
            student.setStudentId("EXP-" + i);
            student.setDob(LocalDate.of(2000, 1, 1));
            student.setBirthPlace("Marburg");
            student.setDegree("MSc");
            student.setFieldOfStudy("Computer Science");
            student.setExaminationRegulations("PO2024");
            studentService.save(student);

            Student persisted = studentService.findByStudentId("EXP-" + i);
            Thesis thesis = new Thesis(persisted, "Prof E", "Dr E", "Export Thesis " + i, LocalDate.of(2025, 1, 1));
            thesisService.save(thesis);
        }

        File out = File.createTempFile("csv-export-stress-", ".csv");

        long startNs = System.nanoTime();
        csvService.exportCombinedToCSV(out);
        long durationSeconds = Duration.ofNanos(System.nanoTime() - startNs).toSeconds();

        assertTrue(Files.size(out.toPath()) > 0);

        long lineCount = Files.lines(out.toPath(), StandardCharsets.UTF_8).count();
        assertTrue(lineCount >= rows + 1, "Expected at least header + rows in export");
        assertTrue(durationSeconds <= getExportMaxSeconds(),
                "Export took too long: " + durationSeconds + "s for rows=" + rows);

        assertTrue(out.delete());
    }

    @Test
    void import_handles_malformed_lines_and_reports_errors() throws Exception {
        CsvImportExportService csvService = new CsvImportExportService();

        File file = File.createTempFile("csv-malformed-", ".csv");
        String content = HEADER +
                "OK-1,Alice,One,alice@uni.de,alice@example.com,+49123,Street 1,2000-01-01,Marburg,MSc,Computer Science,PO2024,Good Thesis,Prof A,Dr A,2025-01-01,2025-06-01,,EN,false,true,ok\n" +
                "BROKEN-LINE-WITH-TOO-FEW-FIELDS\n" +
                "OK-2,Bob,Two,bob@uni.de,bob@example.com,+49124,Street 2,invalid-date,Marburg,MSc,Computer Science,PO2024,Another Thesis,Prof B,Dr B,2025-01-01,2025-06-01,,EN,false,true,bad-date\n";
        Files.writeString(file.toPath(), content, StandardCharsets.UTF_8);

        CsvImportExportService.ImportResult result = csvService.importCombinedFromCSV(file, false);

        assertTrue(result.getTotalErrors() >= 1);
        assertTrue(result.getTotalImported() >= 1 || result.getTotalUpdated() >= 1);

        assertTrue(file.delete());
    }
}
