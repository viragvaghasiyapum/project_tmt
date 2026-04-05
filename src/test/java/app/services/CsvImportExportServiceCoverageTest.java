package app.services;

import org.junit.jupiter.api.Test;

import java.io.File;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CsvImportExportServiceCoverageTest {

    @Test
    void export_with_empty_data_writes_header_and_reports_progress() throws Exception {
        CsvImportExportService service = new CsvImportExportService();
        File out = File.createTempFile("tmt-export-", ".csv");

        List<Double> progress = new ArrayList<>();
        assertDoesNotThrow(() -> service.exportCombinedToCSV(out, null, null, progress::add));

        String content = Files.readString(out.toPath(), StandardCharsets.UTF_8);
        assertTrue(content.contains("student_id,name,surname,uni_email"));
        assertFalse(progress.isEmpty());
        assertEquals(0.0, progress.getFirst());

        assertTrue(out.delete());
    }

    @Test
    void csv_private_helpers_and_result_model_cover_remaining_paths() throws Exception {
        CsvImportExportService service = new CsvImportExportService();

        Method escapeCsv = CsvImportExportService.class.getDeclaredMethod("escapeCsv", String.class);
        escapeCsv.setAccessible(true);
        assertEquals("", escapeCsv.invoke(service, new Object[]{null}));
        assertEquals("plain", escapeCsv.invoke(service, "plain"));
        assertEquals("\"a,b\"", escapeCsv.invoke(service, "a,b"));
        assertEquals("\"a\"\"b\"", escapeCsv.invoke(service, "a\"b"));

        Method parseCsvLine = CsvImportExportService.class.getDeclaredMethod("parseCsvLine", String.class);
        parseCsvLine.setAccessible(true);
        String[] parsed = (String[]) parseCsvLine.invoke(service, "a,\"b,c\",\"d\"\"e\"");
        assertEquals(3, parsed.length);
        assertEquals("a", parsed[0]);
        assertEquals("b,c", parsed[1]);
        assertEquals("d\"e", parsed[2]);

        Method formatCsvBoolean = CsvImportExportService.class.getDeclaredMethod("formatCsvBoolean", Boolean.class);
        formatCsvBoolean.setAccessible(true);
        assertEquals("1", formatCsvBoolean.invoke(service, Boolean.TRUE));
        assertEquals("0", formatCsvBoolean.invoke(service, Boolean.FALSE));
        assertEquals("0", formatCsvBoolean.invoke(service, new Object[]{null}));

        Method parseCsvBoolean = CsvImportExportService.class.getDeclaredMethod("parseCsvBoolean", String.class, String.class);
        parseCsvBoolean.setAccessible(true);
        assertEquals(true, parseCsvBoolean.invoke(service, "1", "f"));
        assertEquals(false, parseCsvBoolean.invoke(service, "0", "f"));
        assertThrows(Exception.class, () -> parseCsvBoolean.invoke(service, "yes", "f"));

        CsvImportExportService.ImportResult result = new CsvImportExportService.ImportResult();
        result.addImported("i");
        result.addUpdated("u");
        result.addSkipped("s");
        result.addError("e");
        result.addReported("r");
        result.setReportFilePath("/tmp/report.txt");

        assertEquals(1, result.getTotalImported());
        assertEquals(1, result.getTotalUpdated());
        assertEquals(1, result.getTotalSkipped());
        assertEquals(1, result.getTotalErrors());
        assertEquals(1, result.getTotalReported());
        assertEquals("/tmp/report.txt", result.getReportFilePath());
        assertTrue(result.hasErrors());
        assertFalse(result.isSuccess());

        CsvImportExportService.ImportResult ok = new CsvImportExportService.ImportResult();
        ok.addImported("created");
        assertTrue(ok.isSuccess());
    }
}
