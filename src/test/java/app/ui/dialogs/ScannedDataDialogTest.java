package app.ui.dialogs;

import app.support.JavaFxTestSupport;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ScannedDataDialogTest {

    private static final String PROFESSOR_PAYLOAD = professorPayload();

    @BeforeAll
    static void initFx() {
        JavaFxTestSupport.initToolkit();
    }

    @Test
    void parsesProfessorTabSeparatedPayload() {
        JavaFxTestSupport.runOnFxThread(() -> {
            ScannedDataDialog dialog = new ScannedDataDialog(PROFESSOR_PAYLOAD);

            assertThat(dialog.isValidPayload()).isTrue();
            Map<String, String> parsed = dialog.getParsedData();
            assertThat(parsed)
                .containsEntry("student_id", "2312412")
                .containsEntry("name", "Jaera")
                .containsEntry("end_date", "2027-03-11")
                .containsEntry("is_external_thesis", "1")
                .containsEntry("comment", "Comments");
            assertThat(dialog.getRawData()).isEqualTo(PROFESSOR_PAYLOAD);
        });
    }

    @Test
    void invalidPayload_isNotAccepted() {
        JavaFxTestSupport.runOnFxThread(() -> {
            ScannedDataDialog dialog = new ScannedDataDialog("not-professor-format");

            assertThat(dialog.isValidPayload()).isFalse();
            assertThat(dialog.getParsedData()).isEmpty();
        });
    }

    private static String professorPayload() {
        String[] fields = new String[32];
        Arrays.fill(fields, "");
        fields[0] = "'Prof. Dr. Christin Seifert";
        fields[2] = "'Prof. Dr. Elmar Tischhauser";
        fields[3] = "'2312412";
        fields[4] = "'kadnslkfn";
        fields[5] = "'Jaera";
        fields[6] = "'Data Science";
        fields[7] = "'Master";
        fields[8] = "'20232";
        fields[9] = "'affafaf";
        fields[10] = "'2026-09-11";
        fields[21] = "'safasaf@students.uni-marburg.de";
        fields[24] = "'FALSE";
        fields[26] = "'en";
        fields[27] = "'2000-02-02";
        fields[28] = "'makfds";
        fields[29] = "'zugelassen";
        fields[30] = "'[EXTERN]Comments";
        fields[31] = "'umr-fb12-finalthesis_1.0.2_2026-01-20";
        return String.join("\t", fields);
    }
}
