package app.utils;

import java.util.ArrayList;
import java.util.List;

/**
 * RFC-style CSV line parsing and escaping shared by import/export.
 */
public final class CsvParsing {

    private static final String DELIMITER = ",";
    private static final String QUOTE = "\"";

    private CsvParsing() {
    }

    public static String escape(String value) {
        if (value == null) {
            return "";
        }

        if (value.contains(DELIMITER) || value.contains(QUOTE) || value.contains("\n")) {
            return QUOTE + value.replace(QUOTE, QUOTE + QUOTE) + QUOTE;
        }

        return value;
    }

    public static String[] parseLine(String line) {
        List<String> fields = new ArrayList<>();
        StringBuilder currentField = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);

            if (c == '"') {
                if (inQuotes && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    currentField.append('"');
                    i++;
                } else {
                    inQuotes = !inQuotes;
                }
            } else if (c == ',' && !inQuotes) {
                fields.add(currentField.toString());
                currentField = new StringBuilder();
            } else {
                currentField.append(c);
            }
        }

        fields.add(currentField.toString());
        return fields.toArray(new String[0]);
    }

    public static String formatBoolean(Boolean value) {
        return Boolean.TRUE.equals(value) ? "1" : "0";
    }

    public static boolean parseBoolean(String value) {
        if (value == null) {
            throw new IllegalArgumentException("Boolean CSV value is required");
        }

        String normalized = value.trim();
        if (normalized.equals("1")) {
            return true;
        }
        if (normalized.equals("0")) {
            return false;
        }

        throw new IllegalArgumentException("Boolean CSV value must be 0 or 1, got: " + value);
    }
}
