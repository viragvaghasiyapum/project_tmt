package app.services;

import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;

class QrPayloadParserTest {

    private static final String PROFESSOR_FORM_VERSION =
        "umr-fb12-finalthesis_1.0.2_2026-01-20";

    @Test
    void parsesProfessorMasterPayload() {
        String payload = professorPayload(
            "Data Science", "Master", "pvt@gmail.com", "1232415123",
            "TRUE", "postal address", "[EXTERN]Comments", PROFESSOR_FORM_VERSION
        );

        QrPayloadParser.QrParseResult result = QrPayloadParser.parse(payload);

        assertThat(result.valid()).isTrue();
        assertThat(result.fields())
            .containsEntry("examiner", "Prof. Dr. Christin Seifert")
            .containsEntry("reviewer", "Prof. Dr. Elmar Tischhauser")
            .containsEntry("student_id", "2312412")
            .containsEntry("surname", "kadnslkfn")
            .containsEntry("name", "Jaera")
            .containsEntry("field_of_study", "Data Science")
            .containsEntry("degree", "Master")
            .containsEntry("examination_regulations", "20232")
            .containsEntry("title", "affafaf")
            .containsEntry("start_date", "2026-09-11")
            .containsEntry("uni_email", "safasaf@students.uni-marburg.de")
            .containsEntry("private_email", "pvt@gmail.com")
            .containsEntry("phone", "1232415123")
            .containsEntry("alumni_participation", "1")
            .containsEntry("postal_address", "postal address")
            .containsEntry("preferred_lang", "en")
            .containsEntry("dob", "2000-02-02")
            .containsEntry("birth_place", "makfds")
            .containsEntry("requirement_met", "1")
            .containsEntry("is_external_thesis", "1")
            .containsEntry("comment", "Comments")
            .containsEntry("form_version", PROFESSOR_FORM_VERSION);
    }

    @Test
    void parsesProfessorPayloadWithEmptyOptionalFields() {
        String payload = professorPayload(
            "Data Science", "Master", "", "", "FALSE", "", "", PROFESSOR_FORM_VERSION
        );

        QrPayloadParser.QrParseResult result = QrPayloadParser.parse(payload);

        assertThat(result.valid()).isTrue();
        assertThat(result.fields())
            .containsEntry("alumni_participation", "0")
            .containsEntry("requirement_met", "1")
            .containsEntry("is_external_thesis", "0")
            .doesNotContainKeys("private_email", "phone", "postal_address", "comment");
    }

    @Test
    void trimsProfessorValuesAndUsesSameLayoutForBachelorPayload() {
        String payload = professorPayload(
            "Wirtschaftsinformatik ", "Bachelor", "pvt@gmail.com", "1232415123",
            "TRUE", "postal address", "[EXTERN]Comments", PROFESSOR_FORM_VERSION
        );

        QrPayloadParser.QrParseResult result = QrPayloadParser.parse(payload);

        assertThat(result.valid()).isTrue();
        assertThat(result.fields())
            .containsEntry("field_of_study", "Wirtschaftsinformatik")
            .containsEntry("degree", "Bachelor");
    }

    @Test
    void keepsOrdinaryCommentAndMarksThesisAsInternal() {
        String payload = professorPayload(
            "Data Science", "Master", "", "", "FALSE", "", "Ordinary comment",
            PROFESSOR_FORM_VERSION
        );

        QrPayloadParser.QrParseResult result = QrPayloadParser.parse(payload);

        assertThat(result.valid()).isTrue();
        assertThat(result.fields())
            .containsEntry("is_external_thesis", "0")
            .containsEntry("comment", "Ordinary comment");
    }

    @Test
    void rejectsUnknownVersionShiftedColumnsAndInvalidBoolean() {
        String validPayload = professorPayload(
            "Data Science", "Master", "", "", "FALSE", "", "", PROFESSOR_FORM_VERSION
        );
        String unknownVersion = professorPayload(
            "Data Science", "Master", "", "", "FALSE", "", "",
            "umr-fb12-finalthesis_1.0.3_2026-09-11"
        );
        String invalidBoolean = professorPayload(
            "Data Science", "Master", "", "", "maybe", "", "", PROFESSOR_FORM_VERSION
        );
        String shiftedColumns = validPayload.replaceFirst("\t\t", "\t");

        assertThat(QrPayloadParser.parse(unknownVersion).valid()).isFalse();
        assertThat(QrPayloadParser.parse(invalidBoolean).valid()).isFalse();
        assertThat(QrPayloadParser.parse(shiftedColumns).valid()).isFalse();
    }

    @Test
    void rejectsLegacyJsonAndUnrecognizedText() {
        assertThat(QrPayloadParser.parse("{\"student_id\":\"2312412\"}").valid()).isFalse();
        assertThat(QrPayloadParser.parse("plain-text-not-professor-format").valid()).isFalse();
        assertThat(QrPayloadParser.parse("  ").valid()).isFalse();
        assertThat(QrPayloadParser.parse(null).valid()).isFalse();
    }

    @Test
    void preservesInternationalNamesAndTitles() {
        String[] fields = professorPayload(
            "Data Science", "Master", "", "", "FALSE", "", "", PROFESSOR_FORM_VERSION
        ).split("\t", -1);
        fields[4] = "'Şahin";
        fields[5] = "'İpek";
        fields[9] = "'Über die Analyse von öğrenci verileri";

        QrPayloadParser.QrParseResult result = QrPayloadParser.parse(String.join("\t", fields));
        assertThat(result.valid()).isTrue();
        assertThat(result.fields())
            .containsEntry("surname", "Şahin")
            .containsEntry("name", "İpek")
            .containsEntry("title", "Über die Analyse von öğrenci verileri");
    }

    private static String professorPayload(
        String fieldOfStudy,
        String degree,
        String privateEmail,
        String phone,
        String alumniParticipation,
        String postalAddress,
        String comment,
        String version
    ) {
        String[] fields = new String[32];
        Arrays.fill(fields, "");
        fields[0] = "'Prof. Dr. Christin Seifert";
        fields[2] = "'Prof. Dr. Elmar Tischhauser";
        fields[3] = "'2312412";
        fields[4] = "'kadnslkfn";
        fields[5] = "'Jaera";
        fields[6] = "'" + fieldOfStudy;
        fields[7] = "'" + degree;
        fields[8] = "'20232";
        fields[9] = "'affafaf";
        fields[10] = "'2026-09-11";
        fields[21] = "'safasaf@students.uni-marburg.de";
        fields[22] = "'" + privateEmail;
        fields[23] = "'" + phone;
        fields[24] = "'" + alumniParticipation;
        fields[25] = "'" + postalAddress;
        fields[26] = "'en";
        fields[27] = "'2000-02-02";
        fields[28] = "'makfds";
        fields[29] = "'zugelassen";
        fields[30] = "'" + comment;
        fields[31] = "'" + version;
        return String.join("\t", fields);
    }
}
