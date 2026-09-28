package app.services;

import app.entities.Thesis;
import app.support.DatabaseIntegrationTest;
import app.support.TestThesisFactory;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class QrImportServiceIntegrationTest extends DatabaseIntegrationTest {

    private final ConfigService configService = new ConfigService();
    private final QrImportService qrImportService = new QrImportService(configService);

    @Test
    void internationalProfessorQrPersistsNamesWithoutChangingCharacters() {
        String[] columns = new String[32];
        Arrays.fill(columns, "");
        columns[0] = "'Prof. Dr. John Smith";
        columns[2] = "'Prof. Dr. Alice Brown";
        columns[3] = "'QR-UNICODE-01";
        columns[4] = "'Şahin";
        columns[5] = "'İpek";
        columns[6] = "'Computer Science";
        columns[7] = "'Master";
        columns[8] = "'MPO 2020";
        columns[9] = "'Über die Analyse von öğrenci verileri";
        columns[10] = "'2026-09-11";
        columns[21] = "'ipek@students.uni-marburg.de";
        columns[24] = "'FALSE";
        columns[26] = "'en";
        columns[27] = "'1998-05-20";
        columns[28] = "'İzmir";
        columns[29] = "'zugelassen";
        columns[31] = "'umr-fb12-finalthesis_1.0.2_2026-01-20";

        QrPayloadParser.QrParseResult parsed = QrPayloadParser.parse(String.join("\t", columns));
        assertThat(parsed.valid()).isTrue();
        Thesis thesis = QrImportService.createThesisFromFields(parsed.fields());
        LinkedHashMap<String, String> newDropdownValues = qrImportService.reconcileConfiguredValues(thesis);
        assertThat(app.utils.ThesisValidation.validateThesisData(thesis, false)).isEmpty();
        qrImportService.importAtomically(thesis, newDropdownValues);

        Thesis loaded = new ThesisService().findByStudentId("QR-UNICODE-01").get(0);
        assertThat(loaded.getName()).isEqualTo("İpek");
        assertThat(loaded.getSurname()).isEqualTo("Şahin");
        assertThat(loaded.getBirthPlace()).isEqualTo("İzmir");
        assertThat(loaded.getTitle()).isEqualTo("Über die Analyse von öğrenci verileri");
    }

    @Test
    void reconcileConfiguredValues_usesCanonicalSpellingAliasesAndLanguageCodes() {
        Thesis thesis = TestThesisFactory.validThesis("QR-RECONCILE");
        thesis.setDegree(" master ");
        thesis.setFieldOfStudy("computer science");
        thesis.setExaminationRegulations("since winter 2023/24");
        thesis.setExaminer(" Dr. Ada Lovelace ");
        thesis.setReviewer("prof. dr. alice brown");
        thesis.setPreferredLang("English");

        LinkedHashMap<String, String> unknown = qrImportService.reconcileConfiguredValues(thesis);

        assertThat(thesis.getDegree()).isEqualTo("Master");
        assertThat(thesis.getFieldOfStudy()).isEqualTo("Computer Science");
        assertThat(thesis.getExaminationRegulations()).isEqualTo("Winter 2023/24");
        assertThat(thesis.getReviewer()).isEqualTo("Prof. Dr. Alice Brown");
        assertThat(thesis.getPreferredLang()).isEqualTo("EN");
        assertThat(unknown).containsExactly(
            Map.entry(QrImportService.EXAMINER, "Dr. Ada Lovelace")
        );
    }

    @Test
    void reconcileConfiguredValues_mapsCompactRegulationCode() {
        Thesis thesis = TestThesisFactory.validThesis("QR-REGULATION");
        thesis.setExaminationRegulations("20232");

        LinkedHashMap<String, String> unknown = qrImportService.reconcileConfiguredValues(thesis);

        assertThat(thesis.getExaminationRegulations()).isEqualTo("Winter 2023/24");
        assertThat(unknown).doesNotContainKey(QrImportService.EXAMINATION_REGULATIONS);
    }

    @Test
    void createThesisFromFields_mapsPreviewAndDirectImportDataIdentically() {
        Thesis thesis = QrImportService.createThesisFromFields(Map.ofEntries(
            Map.entry("student_id", "2312412"),
            Map.entry("name", "Jaera"),
            Map.entry("surname", "kadnslkfn"),
            Map.entry("uni_email", "safasaf@students.uni-marburg.de"),
            Map.entry("private_email", "pvt@gmail.com"),
            Map.entry("phone", "1232415123"),
            Map.entry("postal_address", "postal address"),
            Map.entry("dob", "2000-02-02"),
            Map.entry("birth_place", "makfds"),
            Map.entry("degree", "Master"),
            Map.entry("field_of_study", "Data Science"),
            Map.entry("examination_regulations", "20232"),
            Map.entry("examiner", "Prof. Dr. Christin Seifert"),
            Map.entry("reviewer", "Prof. Dr. Elmar Tischhauser"),
            Map.entry("title", "A sufficiently long title"),
            Map.entry("start_date", "2026-09-11"),
            Map.entry("preferred_lang", "en"),
            Map.entry("alumni_participation", "1"),
            Map.entry("requirement_met", "1"),
            Map.entry("is_external_thesis", "1"),
            Map.entry("comment", "Comments"),
            Map.entry("form_version", "umr-fb12-finalthesis_1.0.2_2026-01-20")
        ));

        assertThat(thesis.getStudentId()).isEqualTo("2312412");
        assertThat(thesis.getStartDate()).isEqualTo(LocalDate.of(2026, 9, 11));
        assertThat(thesis.getEndDate()).isEqualTo(LocalDate.of(2027, 3, 11));
        assertThat(thesis.getAlumniParticipation()).isTrue();
        assertThat(thesis.getRequirementMet()).isTrue();
        assertThat(thesis.getIsExternalThesis()).isTrue();
        assertThat(thesis.getRegistrationEmailSent()).isFalse();
        assertThat(thesis.getSubmissionEmailSent()).isFalse();
        assertThat(thesis.getDeadlineEmailSent()).isFalse();
    }

    @Test
    void createThesisFromFields_usesFourMonthsForBachelorAndNoDefaultForOtherDegrees() {
        Map<String, String> bachelorFields = Map.of(
            "degree", "Bachelor",
            "start_date", "2026-09-11"
        );
        Map<String, String> otherFields = Map.of(
            "degree", "Doctorate",
            "start_date", "2026-09-11"
        );

        assertThat(QrImportService.createThesisFromFields(bachelorFields).getEndDate())
            .isEqualTo(LocalDate.of(2027, 1, 11));
        assertThat(QrImportService.createThesisFromFields(otherFields).getEndDate()).isNull();
    }

    @Test
    void createThesisFromFields_preservesExplicitEndDate() {
        Thesis thesis = QrImportService.createThesisFromFields(Map.of(
            "degree", "Master",
            "start_date", "2026-09-11",
            "end_date", "2026-12-24"
        ));

        assertThat(thesis.getEndDate()).isEqualTo(LocalDate.of(2026, 12, 24));
    }

    @Test
    void findDuplicate_detectsExistingCompositeKeyBeforeImport() {
        Thesis existing = TestThesisFactory.validThesis("QR-PREFLIGHT-DUP");
        assertThat(new ThesisService().saveSanitizedWithResult(existing)).isTrue();

        Thesis scanned = TestThesisFactory.validThesis("QR-PREFLIGHT-DUP");

        assertThat(qrImportService.findDuplicate(scanned))
            .isNotNull()
            .extracting(Thesis::getStudentId)
            .isEqualTo("STUQR-PREFLIGHT-DUP");
    }

    @Test
    void importAtomically_persistsThesisAndApprovedDropdownValue() {
        String examiner = "Dr. QR Import Success";
        Thesis thesis = TestThesisFactory.validThesis("QR-ATOMIC-SUCCESS");
        thesis.setExaminer(examiner);
        thesis.setExaminationRegulations("Winter 2023/24");

        qrImportService.importAtomically(thesis, Map.of(QrImportService.EXAMINER, examiner));

        assertThat(new ThesisService().findByStudentId(thesis.getStudentId()))
            .singleElement()
            .extracting(Thesis::getExaminer)
            .isEqualTo(examiner);
        assertThat(configService.getDropdownValues(QrImportService.EXAMINER)).contains(examiner);
    }

    @Test
    void importAtomically_rollsBackDropdownWhenThesisPersistenceFails() {
        String reviewer = "Dr. QR Import Rollback";
        Thesis existingThesis = TestThesisFactory.validThesis("QR-ATOMIC-FAIL");
        assertThat(new ThesisService().saveSanitizedWithResult(existingThesis)).isTrue();

        Thesis duplicateThesis = TestThesisFactory.validThesis("QR-ATOMIC-FAIL");
        duplicateThesis.setReviewer(reviewer);

        assertThatThrownBy(() -> qrImportService.importAtomically(
            duplicateThesis,
            Map.of(QrImportService.REVIEWER, reviewer)
        )).isInstanceOf(QrImportService.QrImportException.class)
          .satisfies(exception -> assertThat(
              ((QrImportService.QrImportException) exception).getFailure()
          ).isEqualTo(QrImportService.ImportFailure.DUPLICATE));

        ConfigService.clearDropdownCache();
        assertThat(configService.getDropdownValues(QrImportService.REVIEWER)).doesNotContain(reviewer);
        assertThat(new ThesisService().countAll()).isEqualTo(1);
    }
}
