package app.services;

import app.config.LogManager;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonSyntaxException;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/**
 * Parses QR / scanner payloads: JSON object, JSON array, or Base64+GZIP compressed JSON.
 */
public final class QrPayloadParser {

    private static final Gson GSON = new GsonBuilder().create();

    private static final Set<String> BOOLEAN_FIELDS = Set.of(
        "alumni_participation",
        "requirement_met",
        "certificate_issued",
        "is_external_thesis",
        "registration_email_sent",
        "submission_email_sent",
        "deadline_email_sent"
    );

    /** Field order when payload is a JSON array instead of an object. */
    private static final String[] ARRAY_FIELD_ORDER = {
        "student_id", "name", "surname", "uni_email", "dob", "birth_place",
        "degree", "field_of_study", "examination_regulations", "examiner",
        "reviewer", "title", "start_date", "end_date", "submitted_date",
        "preferred_lang", "alumni_participation", "requirement_met", "comment",
        "private_email", "phone", "postal_address", "research_group",
        "extension_1", "extension_2", "first_review_deadline",
        "first_review_received_date", "defense_date", "degree_completion_date",
        "certificate_issued", "certificate_issue_date", "form_version",
        "is_external_thesis", "registration_email_sent", "submission_email_sent",
        "deadline_email_sent"
    };

    private static final Set<String> KNOWN_FIELD_KEYS = buildKnownFieldKeys();

    private QrPayloadParser() {
    }

    public static QrParseResult parse(String rawData) {
        if (rawData == null || rawData.trim().isEmpty()) {
            return QrParseResult.empty();
        }

        String data = rawData.trim().replaceAll("^\\uFEFF", "");
        String decodedPayload = data;
        boolean compressed = false;

        Map<String, String> fields = tryParseJsonPayload(data);
        if (!fields.isEmpty()) {
            return new QrParseResult(fields, true, compressed, decodedPayload);
        }

        String decompressed = tryDecompress(data);
        if (decompressed != null) {
            decodedPayload = decompressed;
            compressed = true;
            fields = tryParseJsonPayload(decompressed);
            if (!fields.isEmpty()) {
                return new QrParseResult(fields, true, compressed, decodedPayload);
            }
        }

        return new QrParseResult(Map.of(), false, compressed, decodedPayload);
    }

    /**
     * Compresses JSON for round-trip tests (GZIP + standard Base64).
     */
    public static String compressForTesting(String json) throws IOException {
        ByteArrayOutputStream byteStream = new ByteArrayOutputStream();
        try (GZIPOutputStream gzip = new GZIPOutputStream(byteStream)) {
            gzip.write(json.getBytes(StandardCharsets.UTF_8));
        }
        return Base64.getEncoder().encodeToString(byteStream.toByteArray());
    }

    private static Map<String, String> tryParseJsonPayload(String payload) {
        if (payload.startsWith("{")) {
            Map<String, String> objectFields = parseJsonObject(payload);
            if (!objectFields.isEmpty()) {
                return objectFields;
            }
        }
        if (payload.startsWith("[")) {
            Map<String, String> arrayFields = parseJsonArray(payload);
            if (!arrayFields.isEmpty()) {
                return arrayFields;
            }
        }
        return Map.of();
    }

    private static Map<String, String> parseJsonArray(String jsonArray) {
        Map<String, String> result = new LinkedHashMap<>();

        try {
            Object[] array = GSON.fromJson(jsonArray, Object[].class);
            if (array == null || array.length == 0) {
                return result;
            }

            for (int i = 0; i < array.length && i < ARRAY_FIELD_ORDER.length; i++) {
                if (array[i] != null) {
                    String value = convertValueToString(ARRAY_FIELD_ORDER[i], array[i]);
                    if (!value.isEmpty()) {
                        result.put(ARRAY_FIELD_ORDER[i], value);
                    }
                }
            }
        } catch (JsonSyntaxException e) {
            LogManager.logSystemWarning("Failed to parse QR JSON array: " + e.getMessage());
        }

        return result;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, String> parseJsonObject(String json) {
        Map<String, String> result = new LinkedHashMap<>();

        try {
            Map<String, Object> jsonMap = GSON.fromJson(json, Map.class);
            if (jsonMap == null) {
                return result;
            }

            for (String key : KNOWN_FIELD_KEYS) {
                if (jsonMap.containsKey(key)) {
                    Object value = jsonMap.get(key);
                    if (value != null) {
                        result.put(key, convertValueToString(key, value));
                    }
                }
            }

            for (Map.Entry<String, Object> entry : jsonMap.entrySet()) {
                String key = entry.getKey();
                if (!KNOWN_FIELD_KEYS.contains(key) && !key.equals("id")
                    && !key.equals("created_at") && !key.equals("updated_at")) {
                    Object value = entry.getValue();
                    if (value != null) {
                        result.put(key, convertValueToString(key, value));
                    }
                }
            }
        } catch (JsonSyntaxException e) {
            LogManager.logSystemWarning("Failed to parse QR JSON object: " + e.getMessage());
        }

        return result;
    }

    private static String tryDecompress(String data) {
        try {
            byte[] compressed;
            try {
                compressed = Base64.getUrlDecoder().decode(data);
            } catch (IllegalArgumentException e) {
                try {
                    compressed = Base64.getDecoder().decode(data);
                } catch (IllegalArgumentException e2) {
                    return null;
                }
            }

            if (compressed.length < 2
                || (compressed[0] & 0xFF) != 0x1F
                || (compressed[1] & 0xFF) != 0x8B) {
                return null;
            }

            try (GZIPInputStream gzip = new GZIPInputStream(new ByteArrayInputStream(compressed));
                 ByteArrayOutputStream out = new ByteArrayOutputStream()) {

                byte[] buffer = new byte[1024];
                int len;
                while ((len = gzip.read(buffer)) > 0) {
                    out.write(buffer, 0, len);
                }
                return out.toString(StandardCharsets.UTF_8);
            }
        } catch (IOException | IllegalArgumentException e) {
            LogManager.logSystemWarning("Failed to decompress QR payload: " + e.getMessage());
            return null;
        }
    }

    private static String convertValueToString(String fieldKey, Object value) {
        if (value == null) {
            return "";
        }

        if (isBooleanField(fieldKey)) {
            return normalizeBooleanValue(value);
        }

        if (value instanceof Boolean) {
            return value.toString();
        }
        if (value instanceof Number number) {
            double d = number.doubleValue();
            if (d == Math.floor(d) && !Double.isInfinite(d)) {
                return String.valueOf((long) d);
            }
            return value.toString();
        }
        return value.toString();
    }

    private static boolean isBooleanField(String fieldKey) {
        return fieldKey != null && BOOLEAN_FIELDS.contains(fieldKey);
    }

    private static String normalizeBooleanValue(Object value) {
        if (value instanceof Boolean boolValue) {
            return boolValue ? "1" : "0";
        }

        if (value instanceof Number numberValue) {
            double number = numberValue.doubleValue();
            if (number == 1d) {
                return "1";
            }
            if (number == 0d) {
                return "0";
            }
            if (number == Math.floor(number) && !Double.isInfinite(number)) {
                return String.valueOf((long) number);
            }
            return value.toString();
        }

        String text = value.toString().trim();
        String lower = text.toLowerCase();
        if (lower.equals("1") || lower.equals("true") || lower.equals("yes")) {
            return "1";
        }
        if (lower.equals("0") || lower.equals("false") || lower.equals("no")) {
            return "0";
        }
        return text;
    }

    private static Set<String> buildKnownFieldKeys() {
        Set<String> keys = new LinkedHashSet<>();
        for (String key : ARRAY_FIELD_ORDER) {
            keys.add(key);
        }
        return keys;
    }

    public record QrParseResult(
        Map<String, String> fields,
        boolean valid,
        boolean compressed,
        String decodedPayload
    ) {
        public static QrParseResult empty() {
            return new QrParseResult(Map.of(), false, false, "");
        }
    }
}
