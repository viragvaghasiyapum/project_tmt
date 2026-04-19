package app.services;

import app.entities.Thesis;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class CsvImportExportServiceHelperTest {

    @Test
    void csv_helper_methods_cover_escape_parse_boolean_and_progress_logic() throws Exception {
        CsvImportExportService service = new CsvImportExportService();

        Method escapeCsv = CsvImportExportService.class.getDeclaredMethod("escapeCsv", String.class);
        escapeCsv.setAccessible(true);
        assertEquals("", escapeCsv.invoke(service, new Object[] { null }));
        assertEquals("plain", escapeCsv.invoke(service, "plain"));
        assertEquals("\"a,b\"", escapeCsv.invoke(service, "a,b"));
        assertEquals("\"a\"\"b\"", escapeCsv.invoke(service, "a\"b"));

        Method parseCsvLine = CsvImportExportService.class.getDeclaredMethod("parseCsvLine", String.class);
        parseCsvLine.setAccessible(true);
        String[] fields = (String[]) parseCsvLine.invoke(service, "a,\"b,c\",d");
        assertArrayEquals(new String[] { "a", "b,c", "d" }, fields);

        Method formatCsvBoolean = CsvImportExportService.class.getDeclaredMethod("formatCsvBoolean", Boolean.class);
        formatCsvBoolean.setAccessible(true);
        assertEquals("1", formatCsvBoolean.invoke(service, Boolean.TRUE));
        assertEquals("0", formatCsvBoolean.invoke(service, Boolean.FALSE));
        assertEquals("0", formatCsvBoolean.invoke(service, new Object[] { null }));

        Method parseCsvBoolean = CsvImportExportService.class.getDeclaredMethod("parseCsvBoolean", String.class, String.class);
        parseCsvBoolean.setAccessible(true);
        assertTrue((Boolean) parseCsvBoolean.invoke(service, "1", "f"));
        assertFalse((Boolean) parseCsvBoolean.invoke(service, "0", "f"));
        assertThrows(Exception.class, () -> parseCsvBoolean.invoke(service, "true", "f"));
        assertThrows(Exception.class, () -> parseCsvBoolean.invoke(service, "", "f"));

        Method updateProgress = CsvImportExportService.class.getDeclaredMethod("updateImportProgress", CsvImportExportService.ProgressCallback.class, int.class, int.class);
        updateProgress.setAccessible(true);
        AtomicReference<Double> progress = new AtomicReference<>(0.0);
        CsvImportExportService.ProgressCallback callback = progress::set;
        updateProgress.invoke(service, callback, 5, 10);
        assertTrue(progress.get() >= 10 && progress.get() <= 95);
        assertDoesNotThrow(() -> updateProgress.invoke(service, new Object[] { null, 1, 1 }));
    }

    @Test
    void copy_thesis_and_duplicate_report_methods_execute() throws Exception {
        CsvImportExportService service = new CsvImportExportService();

        Thesis source = new Thesis();
        source.setStudentId("S1");
        source.setName("A");
        source.setSurname("B");
        source.setUniEmail("a@uni.de");
        source.setDegree("MSc");
        source.setFieldOfStudy("CS");
        source.setExaminationRegulations("2020");
        source.setExaminer("Prof");
        source.setReviewer("Rev");
        source.setTitle("T");
        source.setStartDate(LocalDate.now());

        Method copyThesis = CsvImportExportService.class.getDeclaredMethod("copyThesis", Thesis.class);
        copyThesis.setAccessible(true);
        Thesis copied = (Thesis) copyThesis.invoke(service, source);
        assertEquals(source.getStudentId(), copied.getStudentId());
        assertEquals(source.getTitle(), copied.getTitle());

        Class<?> resultClass = Class.forName("app.services.CsvImportExportService$ImportResult");
        Constructor<?> ctor = resultClass.getDeclaredConstructor();
        ctor.setAccessible(true);
        Object result = ctor.newInstance();

        Method addReported = resultClass.getDeclaredMethod("addReported", String.class);
        addReported.setAccessible(true);
        addReported.invoke(result, "Row 7: duplicate thesis found");

        Method generateReport = CsvImportExportService.class.getDeclaredMethod("generateDuplicateReport", File.class, resultClass);
        generateReport.setAccessible(true);

        File tempCsv = File.createTempFile("tmt-import", ".csv");
        String reportPath = (String) generateReport.invoke(service, tempCsv, result);
        assertNotNull(reportPath);
        assertTrue(reportPath.endsWith(".txt"));
    }

    @Test
    void parse_and_validate_row_covers_optional_and_error_paths() throws Exception {
        CsvImportExportService service = new CsvImportExportService();

        Class<?> rowClass = Class.forName("app.services.CsvImportExportService$RowContext");
        Constructor<?> rowCtor = rowClass.getDeclaredConstructor(int.class, String[].class);
        rowCtor.setAccessible(true);

        Class<?> resultClass = Class.forName("app.services.CsvImportExportService$ImportResult");
        Constructor<?> resultCtor = resultClass.getDeclaredConstructor();
        resultCtor.setAccessible(true);
        Object result = resultCtor.newInstance();

        Method parseAndValidate = CsvImportExportService.class.getDeclaredMethod("parseAndValidateRow", rowClass, resultClass);
        parseAndValidate.setAccessible(true);

        String[] good = new String[] {
            "SCSV900", "Alex", "Meyer", "alex@uni.de", "", "+49123456", "Street", "2000-01-01", "Marburg", "MSc", "CS", "2020",
            "Title", "Prof. X", "Dr. Y", "2024-01-01", "2024-06-01", "", "DE", "1", "0", "Comment",
            "RG", "2024-02-01", "2024-03-01", "2024-04-01", "2024-04-02", "2024-05-01", "2024-06-15", "0", "2024-06-20", "v1", "0", "0", "0", "0"
        };
        Object goodRow = rowCtor.newInstance(2, good);
        assertDoesNotThrow(() -> parseAndValidate.invoke(service, goodRow, result));

        String[] tooShort = new String[] { "S1", "A" };
        Object shortRow = rowCtor.newInstance(3, tooShort);
        Object invalid = parseAndValidate.invoke(service, shortRow, result);
        assertNull(invalid);

        Method isDuplicate = CsvImportExportService.class.getDeclaredMethod("isDuplicateViolation", Throwable.class);
        isDuplicate.setAccessible(true);
        assertFalse((Boolean) isDuplicate.invoke(service, new RuntimeException("x")));
        assertTrue((Boolean) isDuplicate.invoke(service, new java.sql.SQLIntegrityConstraintViolationException("dup")));
        assertTrue((Boolean) isDuplicate.invoke(service, new java.sql.SQLException("dup", "23505")));

        Method addUpdated = resultClass.getDeclaredMethod("addUpdated", String.class);
        addUpdated.setAccessible(true);
        addUpdated.invoke(result, "updated");
        Method hasErrors = resultClass.getDeclaredMethod("hasErrors");
        hasErrors.setAccessible(true);
        assertTrue((Boolean) hasErrors.invoke(result));
        Method isSuccess = resultClass.getDeclaredMethod("isSuccess");
        isSuccess.setAccessible(true);
        assertFalse((Boolean) isSuccess.invoke(result));
    }
}
