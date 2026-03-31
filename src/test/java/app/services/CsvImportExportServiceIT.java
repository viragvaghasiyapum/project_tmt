package app.services;

import app.entities.Student;
import app.entities.Thesis;
import app.integration.IntegrationTestBase;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CsvImportExportServiceIT extends IntegrationTestBase {

    private Student createStudent(String id, String name, String surname, String email) {
        Student student = new Student(name, surname, email);
        student.setStudentId(id);
        student.setDob(LocalDate.of(1999, 2, 1));
        student.setBirthPlace("Marburg");
        student.setDegree("MSc");
        student.setFieldOfStudy("Computer Science");
        student.setExaminationRegulations("PO2024");
        return student;
    }

    @Test
    void export_selected_and_combined_generate_valid_csv() throws Exception {
        StudentService studentService = new StudentService();
        ThesisService thesisService = new ThesisService();
        CsvImportExportService csvService = new CsvImportExportService();

        Student student = createStudent("S5001", "Csv", "Export", "csv.export@uni.de");
        studentService.save(student);
        Student persisted = studentService.findByStudentId("S5001");

        Thesis thesis = new Thesis(persisted, "CSV Thesis", "Prof CSV", "Dr CSV", LocalDate.now().minusDays(2));
        thesis.setEndDate(LocalDate.now().plusDays(20));
        thesisService.save(thesis);

        List<Thesis> all = thesisService.getAll();
        assertFalse(all.isEmpty());

        File selectedOut = File.createTempFile("selected-", ".csv");
        File combinedOut = File.createTempFile("combined-", ".csv");

        csvService.exportSelectedToCSV(selectedOut, all);
        csvService.exportCombinedToCSV(combinedOut);

        String selectedText = Files.readString(selectedOut.toPath(), StandardCharsets.UTF_8);
        String combinedText = Files.readString(combinedOut.toPath(), StandardCharsets.UTF_8);

        assertTrue(selectedText.contains("student_id,name,surname"));
        assertTrue(selectedText.contains("CSV Thesis"));
        assertTrue(combinedText.contains("CSV Thesis"));

        assertTrue(selectedOut.delete());
        assertTrue(combinedOut.delete());
    }

    @Test
    void import_creates_updates_and_skips_duplicates() throws Exception {
        CsvImportExportService csvService = new CsvImportExportService();
        StudentService studentService = new StudentService();
        ThesisService thesisService = new ThesisService();

        File input = File.createTempFile("import-", ".csv");
        String header = "student_id,name,surname,uni_email,private_email,phone,postal_address,dob,birth_place,degree,field_of_study,examination_regulations,title,examiner,reviewer,start_date,end_date,submitted_date,preferred_lang,alumni_participation,requirement_met,comment\n";
        String line1 = "S6001,Alice,Import,alice.import@uni.de,alice@private.de,+49123,Street 1,2000-01-01,Marburg,MSc,Computer Science,PO2024,Imported Thesis,Prof A,Dr B,2025-01-01,2025-06-01,,EN,true,false,first\n";
        String line2 = "S6001,Alice,Import,alice.import@uni.de,alice@private.de,+49123,Street 1,2000-01-01,Marburg,MSc,Computer Science,PO2024,Imported Thesis,Prof A2,Dr B2,2025-01-01,2025-07-01,,EN,false,true,updated\n";
        Files.writeString(input.toPath(), header + line1 + line2, StandardCharsets.UTF_8);

        CsvImportExportService.ImportResult first = csvService.importCombinedFromCSV(input, false);
        assertTrue(first.getTotalImported() > 0 || first.getTotalUpdated() > 0);
        assertFalse(first.hasErrors());

        Student student = studentService.findByStudentId("S6001");
        assertNotNull(student);

        Thesis thesis = thesisService.findByStudentIdAndTitle("S6001", "Imported Thesis");
        assertNotNull(thesis);
        assertEquals("Prof A2", thesis.getExaminer());

        CsvImportExportService.ImportResult second = csvService.importCombinedFromCSV(input, true);
        assertTrue(second.getTotalSkipped() > 0);

        assertTrue(input.delete());
    }
}
