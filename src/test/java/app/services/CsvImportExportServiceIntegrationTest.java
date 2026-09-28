package app.services;

import app.config.HibernateUtil;
import app.entities.Thesis;
import app.support.DatabaseIntegrationTest;
import app.support.TestCsvSamples;
import app.support.TestThesisFactory;
import app.utils.ThesisValidation;
import org.hibernate.Session;
import org.hibernate.Transaction;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CsvImportExportServiceIntegrationTest extends DatabaseIntegrationTest {

    private final CsvImportExportService csvService = new CsvImportExportService();
    private final ThesisService thesisService = new ThesisService();

    @Test
    void exportThenImport_roundTripPreservesThesis() throws Exception {
        Thesis thesis = TestThesisFactory.validThesis("CSV01");
        ThesisValidation.sanitizeThesis(thesis);
        assertThat(thesisService.saveSanitizedWithResult(thesis)).isTrue();

        File exportFile = File.createTempFile("tmt-export-", ".csv");
        exportFile.deleteOnExit();
        csvService.exportCombinedToCSV(exportFile);

        assertThat(exportFile).exists();
        assertThat(Files.size(exportFile.toPath())).isGreaterThan(0);

        clearAllTheses();

        CsvImportExportService.ImportResult result =
            csvService.importCombinedFromCSV(exportFile, false);
        assertThat(result.getTotalErrors()).isZero();
        assertThat(result.getTotalImported() + result.getTotalUpdated()).isGreaterThan(0);

        List<Thesis> loaded = thesisService.findByStudentId("STUCSV01");
        assertThat(loaded).isNotEmpty();
        assertThat(loaded.get(0).getUniEmail()).contains("csv01");
    }

    @Test
    void utf8CsvAndDatabaseRoundTripPreservesInternationalText() throws Exception {
        Thesis thesis = TestThesisFactory.validThesis("CSV-UNICODE");
        thesis.setName("İpek");
        thesis.setSurname("Şahin");
        thesis.setBirthPlace("İzmir");
        thesis.setTitle("Über die Analyse von öğrenci verileri");
        thesis.setComment("Müller, Nguyễn, 李; 😀");
        assertThat(thesisService.saveSanitizedWithResult(thesis)).isTrue();

        File exportFile = File.createTempFile("tmt-unicode-", ".csv");
        exportFile.deleteOnExit();
        csvService.exportCombinedToCSV(exportFile);
        String csv = Files.readString(exportFile.toPath(), StandardCharsets.UTF_8);
        assertThat(csv).contains("İpek", "Şahin", "Nguyễn", "李", "😀");

        clearAllTheses();
        CsvImportExportService.ImportResult result = csvService.importCombinedFromCSV(exportFile, false);
        assertThat(result.getTotalErrors()).isZero();
        assertThat(result.getTotalImported()).isEqualTo(1);
        Thesis loaded = thesisService.findByStudentId("STUCSV-UNICODE").get(0);
        assertThat(loaded.getName()).isEqualTo("İpek");
        assertThat(loaded.getSurname()).isEqualTo("Şahin");
        assertThat(loaded.getBirthPlace()).isEqualTo("İzmir");
        assertThat(loaded.getTitle()).isEqualTo("Über die Analyse von öğrenci verileri");
        assertThat(loaded.getComment()).isEqualTo("Müller, Nguyễn, 李; 😀");
    }

    @Test
    void importRejectsMalformedUtf8InsteadOfReplacingStudentName() throws Exception {
        File importFile = File.createTempFile("tmt-invalid-utf8-", ".csv");
        importFile.deleteOnExit();
        String header = TestCsvSamples.headerLine() + "\n";
        String csv = header + TestCsvSamples.validDataLine("BAD-UTF8") + "\n";
        byte[] content = csv.getBytes(StandardCharsets.UTF_8);
        int nameStart = (header + "STUBAD-UTF8,").getBytes(StandardCharsets.UTF_8).length;
        content[nameStart] = (byte) 0xff;
        Files.write(importFile.toPath(), content);

        assertThatThrownBy(() -> csvService.importCombinedFromCSV(importFile, false))
            .isInstanceOf(java.io.IOException.class);
        assertThat(thesisService.findByStudentId("STUBAD-UTF8")).isEmpty();
    }

    @Test
    void importFromMinimalCsv_insertsRow() throws Exception {
        File importFile = File.createTempFile("tmt-import-", ".csv");
        importFile.deleteOnExit();
        String csv = TestCsvSamples.headerLine() + "\n" + TestCsvSamples.validDataLine("IMP02") + "\n";
        Files.writeString(importFile.toPath(), csv, StandardCharsets.UTF_8);

        CsvImportExportService.ImportResult result =
            csvService.importCombinedFromCSV(importFile, false);

        assertThat(result.getTotalErrors()).isZero();
        assertThat(thesisService.findByStudentId("STUIMP02")).isNotEmpty();
    }

    @Test
    void importWithProgressCallback_completes() throws Exception {
        File importFile = File.createTempFile("tmt-progress-", ".csv");
        importFile.deleteOnExit();
        String csv = TestCsvSamples.headerLine() + "\n" + TestCsvSamples.validDataLine("PRG01") + "\n";
        Files.writeString(importFile.toPath(), csv, StandardCharsets.UTF_8);

        double[] lastProgress = {0};
        CsvImportExportService.ImportResult result =
            csvService.importCombinedFromCSV(importFile, false, value -> lastProgress[0] = value);

        assertThat(result.getTotalErrors()).isZero();
        assertThat(lastProgress[0]).isEqualTo(100.0);
    }

    @Test
    void reimportingAnExport_reportsDuplicatesAndStillCompletesProgress() throws Exception {
        Thesis thesis = TestThesisFactory.validThesis("CSV-DUPLICATE");
        ThesisValidation.sanitizeThesis(thesis);
        assertThat(thesisService.saveSanitizedWithResult(thesis)).isTrue();

        File exportFile = File.createTempFile("tmt-duplicate-export-", ".csv");
        exportFile.deleteOnExit();
        csvService.exportCombinedToCSV(exportFile);

        double[] lastProgress = {0};
        CsvImportExportService.ImportResult result = csvService.importCombinedFromCSV(
            exportFile,
            true,
            value -> lastProgress[0] = value
        );

        assertThat(result.getTotalImported()).isZero();
        assertThat(result.getTotalSkipped()).isEqualTo(1);
        assertThat(result.getTotalReported()).isEqualTo(1);
        assertThat(result.getTotalErrors()).isZero();
        assertThat(lastProgress[0]).isEqualTo(100.0);
    }

    @Test
    void importHonorsThreadInterruptionBeforeReadingTheFile() throws Exception {
        File importFile = File.createTempFile("tmt-cancelled-import-", ".csv");
        importFile.deleteOnExit();
        Files.writeString(importFile.toPath(), TestCsvSamples.headerLine(), StandardCharsets.UTF_8);

        Thread.currentThread().interrupt();
        try {
            org.assertj.core.api.Assertions.assertThatThrownBy(() ->
                csvService.importCombinedFromCSV(importFile, false)
            ).isInstanceOf(CsvImportExportService.ImportCancelledException.class);
        } finally {
            Thread.interrupted();
        }
    }

    @Test
    void importInvalidRow_reportsError() throws Exception {
        File importFile = File.createTempFile("tmt-bad-", ".csv");
        importFile.deleteOnExit();
        String csv = TestCsvSamples.headerLine() + "\n" + "too,few,columns\n";
        Files.writeString(importFile.toPath(), csv, StandardCharsets.UTF_8);

        CsvImportExportService.ImportResult result =
            csvService.importCombinedFromCSV(importFile, false);

        assertThat(result.getTotalErrors()).isGreaterThan(0);
    }

    @Test
    void exportSelectedList_writesRows() throws Exception {
        Thesis thesis = TestThesisFactory.validThesis("SEL01");
        ThesisValidation.sanitizeThesis(thesis);
        thesisService.saveSanitizedWithResult(thesis);

        File exportFile = File.createTempFile("tmt-selected-", ".csv");
        exportFile.deleteOnExit();
        csvService.exportSelectedToCSV(exportFile, thesisService.findByStudentId("STUSEL01"));

        assertThat(Files.readString(exportFile.toPath(), StandardCharsets.UTF_8))
            .contains("STUSEL01");
    }

    private void clearAllTheses() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Transaction transaction = session.beginTransaction();
            session.createMutationQuery("DELETE FROM Thesis").executeUpdate();
            transaction.commit();
        }
    }
}
