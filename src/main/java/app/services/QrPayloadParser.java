package app.services;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Parses the tab-separated QR payload emitted by the university final-thesis form.
 */
public final class QrPayloadParser {

    private static final int PROFESSOR_FIELD_COUNT = 32;
    private static final String PROFESSOR_FORM_VERSION =
        "umr-fb12-finalthesis_1.0.2_2026-01-20";
    private static final String EXTERNAL_COMMENT_PREFIX = "[EXTERN]";

    private QrPayloadParser() {
    }

    public static QrParseResult parse(String rawData) {
        if (rawData == null || rawData.isBlank()) {
            return QrParseResult.empty();
        }

        String data = rawData.strip().replaceFirst("^\\uFEFF", "");
        Map<String, String> fields = parseProfessorPayload(data);
        return new QrParseResult(fields, !fields.isEmpty());
    }

    /**
     * Parses the fixed 32-column layout used by umr-fb12-finalthesis v1.0.2.
     * Empty columns are significant and must be retained so later values do
     * not shift into the wrong fields.
     */
    private static Map<String, String> parseProfessorPayload(String payload) {
        if (!payload.contains("\t")) {
            return Map.of();
        }

        String[] rawFields = payload.split("\t", -1);
        if (rawFields.length != PROFESSOR_FIELD_COUNT) {
            return Map.of();
        }

        String[] values = Arrays.stream(rawFields)
            .map(QrPayloadParser::normalizeProfessorValue)
            .toArray(String[]::new);

        if (!PROFESSOR_FORM_VERSION.equals(values[31])) {
            return Map.of();
        }

        String alumniParticipation = parseProfessorBoolean(values[24]);
        if (alumniParticipation == null) {
            return Map.of();
        }

        Map<String, String> result = new LinkedHashMap<>();
        putIfPresent(result, "examiner", values[0]);
        putIfPresent(result, "reviewer", values[2]);
        putIfPresent(result, "student_id", values[3]);
        putIfPresent(result, "surname", values[4]);
        putIfPresent(result, "name", values[5]);
        putIfPresent(result, "field_of_study", values[6]);
        putIfPresent(result, "degree", values[7]);
        putIfPresent(result, "examination_regulations", values[8]);
        putIfPresent(result, "title", values[9]);
        putIfPresent(result, "start_date", values[10]);

        // Positions 12-21 are reserved/administrative fields in this form version.
        putIfPresent(result, "uni_email", values[21]);
        putIfPresent(result, "private_email", values[22]);
        putIfPresent(result, "phone", values[23]);
        result.put("alumni_participation", alumniParticipation);
        putIfPresent(result, "postal_address", values[25]);
        putIfPresent(result, "preferred_lang", values[26]);
        putIfPresent(result, "dob", values[27]);
        putIfPresent(result, "birth_place", values[28]);

        // The form exports only its aggregate admission state, not individual checkpoints.
        result.put("requirement_met", "zugelassen".equalsIgnoreCase(values[29]) ? "1" : "0");

        String comment = values[30];
        boolean externalThesis = comment.startsWith(EXTERNAL_COMMENT_PREFIX);
        result.put("is_external_thesis", externalThesis ? "1" : "0");
        if (externalThesis) {
            comment = comment.substring(EXTERNAL_COMMENT_PREFIX.length()).trim();
        }
        putIfPresent(result, "comment", comment);
        result.put("form_version", values[31]);
        return result;
    }

    private static String normalizeProfessorValue(String rawValue) {
        String value = rawValue == null ? "" : rawValue.trim();
        if (value.startsWith("'")) {
            value = value.substring(1).trim();
        }
        return value;
    }

    private static String parseProfessorBoolean(String value) {
        if ("TRUE".equalsIgnoreCase(value)) {
            return "1";
        }
        if ("FALSE".equalsIgnoreCase(value)) {
            return "0";
        }
        return null;
    }

    private static void putIfPresent(Map<String, String> fields, String key, String value) {
        if (value != null && !value.isBlank()) {
            fields.put(key, value);
        }
    }

    public record QrParseResult(
        Map<String, String> fields,
        boolean valid
    ) {
        public static QrParseResult empty() {
            return new QrParseResult(Map.of(), false);
        }
    }
}
