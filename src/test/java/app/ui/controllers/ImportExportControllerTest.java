package app.ui.controllers;

import app.support.JavaFxTestSupport;
import app.support.DatabaseIntegrationTest;
import app.services.ConfigService;
import app.services.CsvImportExportService.ImportResult;
import app.utils.I18nManager;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import java.io.File;
import java.util.Locale;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ImportExportControllerTest extends DatabaseIntegrationTest {

    @BeforeAll
    static void initFx() {
        JavaFxTestSupport.initToolkit();
    }

    @Test
    void loadsImportExportFxml() {
        JavaFxTestSupport.runOnFxThread(() -> {
            try {
                FXMLLoader loader = new FXMLLoader(getClass().getResource("/ui/import-export.fxml"));
                loader.setResources(I18nManager.getInstance().getBundle());
                Parent root = loader.load();

                assertThat(root).isNotNull();
                Object controller = loader.getController();
                assertThat(controller).isNotNull().isInstanceOf(ImportExportController.class);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
    }

    @Test
    void summaryShowsAccurateCountsAndOneOkButtonAndRespectsToggle() {
        JavaFxTestSupport.runOnFxThread(() -> {
            ConfigService config = new ConfigService();
            String previous = config.getValue("general", "review_qr_before_import", "true");
            I18nManager i18n = I18nManager.getInstance();
            Locale previousLocale = i18n.getCurrentLocale();
            try {
                i18n.setLocale(Locale.ENGLISH);
                config.setValue("general", "review_qr_before_import", "true");
                FXMLLoader loader = new FXMLLoader(getClass().getResource("/ui/import-export.fxml"));
                loader.setResources(i18n.getBundle());
                loader.load();
                ImportExportController controller = loader.getController();
                ImportResult result = new ImportResult();
                result.addImported("first");
                result.addImported("second");
                result.addSkipped("duplicate");
                result.addReported("duplicate");
                result.addError("invalid row");
                result.setReportFilePath("demo_duplicate_report.txt");

                Alert summary = controller.createImportSummary(new File("demo.csv"), result);
                assertThat(summary.getButtonTypes()).containsExactly(ButtonType.OK);
                assertThat(summary.getAlertType()).isEqualTo(Alert.AlertType.WARNING);
                assertThat(summary.getContentText()).contains("demo.csv", "Rows processed: 4", "Imported: 2",
                    "Skipped: 1 (duplicates: 1)", "Errors: 1", "demo_duplicate_report.txt");

                ImportResult duplicatesOnly = new ImportResult();
                duplicatesOnly.addSkipped("duplicate");
                duplicatesOnly.addReported("duplicate");
                assertThat(controller.createImportSummary(new File("demo.csv"), duplicatesOnly).getContentText())
                    .contains("Rows processed: 1", "Imported: 0", "Skipped: 1 (duplicates: 1)", "Errors: 0");
                assertThat(controller.createImportSummary(new File("empty.csv"), new ImportResult()).getContentText())
                    .contains("Rows processed: 0", "Imported: 0");

                config.setValue("general", "review_qr_before_import", "false");
                assertThat(controller.createImportSummary(new File("demo.csv"), result)).isNull();
                config.setValue("general", "review_qr_before_import", "true");
                assertThat(controller.createImportSummary(new File("demo.csv"), result)).isNotNull();
            } catch (Exception exception) {
                throw new RuntimeException(exception);
            } finally {
                config.setValue("general", "review_qr_before_import", previous);
                i18n.setLocale(previousLocale);
            }
        });
    }
}
