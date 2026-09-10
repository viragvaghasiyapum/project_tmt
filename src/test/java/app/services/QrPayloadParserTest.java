package app.services;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class QrPayloadParserTest {

    @Test
    void parsesJsonObjectPayload() {
        String json = """
            {
              "student_id": "STU90001",
              "name": "Anna",
              "surname": "Schmidt",
              "uni_email": "anna.schmidt@uni-marburg.de",
              "alumni_participation": true
            }
            """;

        QrPayloadParser.QrParseResult result = QrPayloadParser.parse(json);

        assertThat(result.valid()).isTrue();
        assertThat(result.compressed()).isFalse();
        assertThat(result.fields())
            .containsEntry("student_id", "STU90001")
            .containsEntry("name", "Anna")
            .containsEntry("alumni_participation", "1");
    }

    @Test
    void parsesJsonArrayPayloadUsingFieldOrder() {
        String json = """
            ["STU90002","Tom","Becker","tom.becker@uni-marburg.de","1999-01-10"]
            """;

        QrPayloadParser.QrParseResult result = QrPayloadParser.parse(json);

        assertThat(result.valid()).isTrue();
        assertThat(result.fields())
            .containsEntry("student_id", "STU90002")
            .containsEntry("name", "Tom")
            .containsEntry("dob", "1999-01-10");
    }

    @Test
    void parsesCompressedPayload() throws Exception {
        String json = "{\"student_id\":\"STU90003\",\"name\":\"Eva\",\"surname\":\"Lang\"}";
        String compressed = QrPayloadParser.compressForTesting(json);

        QrPayloadParser.QrParseResult result = QrPayloadParser.parse(compressed);

        assertThat(result.valid()).isTrue();
        assertThat(result.compressed()).isTrue();
        assertThat(result.fields()).containsEntry("student_id", "STU90003");
        assertThat(result.decodedPayload()).contains("Eva");
    }

    @Test
    void returnsInvalidForUnrecognizedPayload() {
        QrPayloadParser.QrParseResult result = QrPayloadParser.parse("plain-text-not-json");

        assertThat(result.valid()).isFalse();
        assertThat(result.fields()).isEmpty();
    }
}
