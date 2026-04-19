package app.services;

import app.entities.Thesis;
import app.integration.IntegrationTestBase;
import org.hibernate.Session;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CsvImportExportServiceIT extends IntegrationTestBase {

    @Test
    void export_and_import_cover_roundtrip_duplicate_and_progress_paths() throws Exception {
        ThesisService thesisService = new ThesisService();
        CsvImportExportService csvService = new CsvImportExportService();

        Thesis existing = createThesis("S-CSV-1", "one@uni.de", "Existing Thesis");
        assertTrue(thesisService.saveWithResult(existing));

        File exportFile = File.createTempFile("tmt-export", ".csv");
        List<Double> progress = new ArrayList<>();
        csvService.exportCombinedToCSV(exportFile, null, null, progress::add);

        assertTrue(exportFile.exists());
        assertFalse(progress.isEmpty());

        String csv = "student_id,name,surname,uni_email,private_email,phone,postal_address,"
            + "dob,birth_place,degree,field_of_study,examination_regulations,"
            + "title,examiner,reviewer,start_date,end_date,submitted_date,"
            + "preferred_lang,alumni_participation,requirement_met,comment,"
            + "research_group,extension_1,extension_2,first_review_deadline,"
            + "first_review_received_date,defense_date,degree_completion_date,"
            + "certificate_issued,certificate_issue_date,form_version,is_external_thesis,"
            + "registration_email_sent,submission_email_sent,deadline_email_sent\n"
            + "S-CSV-1,Alex,Meyer,one@uni.de,,,+49,2000-01-01,Marburg,MSc,CS,2020,Duplicate,Prof. X,Dr. Y,2024-01-01,2024-06-01,,DE,1,0,dup,,,,,,,,,,0,,0,0,0\n"
            + "S-CSV-2,Alex,Meyer,two@uni.de,,,+49,2000-01-01,Marburg,MSc,CS,2020,New,Prof. X,Dr. Y,2024-01-01,2024-06-01,,DE,1,0,new,,,,,,,,,,0,,0,0,0\n";
        File importFile = File.createTempFile("tmt-import", ".csv");
        Files.writeString(importFile.toPath(), csv, StandardCharsets.UTF_8);

        List<Double> importProgress = new ArrayList<>();
        CsvImportExportService.ImportResult result = csvService.importCombinedFromCSV(importFile, true, importProgress::add);

        assertTrue(result.getTotalImported() + result.getTotalSkipped() + result.getTotalErrors() >= 1);
        assertTrue(result.getTotalSkipped() >= 1 || result.getTotalErrors() >= 1);
        assertTrue(importProgress.contains(100.0));

        assertNotNull(thesisService.getAll());
    }

    @Test
    void import_empty_file_throws_useful_error() throws Exception {
        CsvImportExportService csvService = new CsvImportExportService();
        File empty = File.createTempFile("tmt-empty", ".csv");
        Files.writeString(empty.toPath(), "", StandardCharsets.UTF_8);

        assertThrows(Exception.class, () -> csvService.importCombinedFromCSV(empty, false));
    }

    @Test
    void export_selected_to_csv_writes_header_and_rows() throws Exception {
        CsvImportExportService csvService = new CsvImportExportService();
        Thesis thesis = createThesis("S-CSV-3", "three@uni.de", "Selected");

        File selected = File.createTempFile("tmt-selected", ".csv");
        csvService.exportSelectedToCSV(selected, List.of(thesis));

        String content = Files.readString(selected.toPath(), StandardCharsets.UTF_8);
        assertTrue(content.contains("student_id,name,surname"));
        assertTrue(content.contains("S-CSV-3"));
    }

    private Thesis createThesis(String studentId, String uniEmail, String title) {
        Thesis thesis = new Thesis();
        thesis.setStudentId(studentId);
        thesis.setName("Alex");
        thesis.setSurname("Meyer");
        thesis.setUniEmail(uniEmail);
        thesis.setPrivateEmail("");
        thesis.setPhone("+49123456");
        thesis.setPostalAddress("Main Street");
        thesis.setDob(LocalDate.of(2000, 1, 1));
        thesis.setBirthPlace("Marburg");
        thesis.setDegree("MSc");
        thesis.setFieldOfStudy("CS");
        thesis.setExaminationRegulations("2020");
        thesis.setTitle(title);
        thesis.setExaminer("Prof. X");
        thesis.setReviewer("Dr. Y");
        thesis.setStartDate(LocalDate.of(2024, 1, 1));
        thesis.setEndDate(LocalDate.of(2024, 6, 1));
        thesis.setPreferredLang("DE");
        thesis.setAlumniParticipation(false);
        thesis.setRequirementMet(false);
        thesis.setComment("ok");
        return thesis;
    }
}
