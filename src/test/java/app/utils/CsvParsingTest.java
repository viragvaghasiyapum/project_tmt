package app.utils;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CsvParsingTest {

    @Test
    void escapesCommasAndQuotes() {
        String escaped = CsvParsing.escape("title, with \"quotes\"");
        assertThat(escaped).isEqualTo("\"title, with \"\"quotes\"\"\"");
    }

    @Test
    void parsesQuotedFieldsWithEscapedQuotes() {
        String[] fields = CsvParsing.parseLine("a,\"b \"\"quoted\"\"\",c");

        assertThat(fields).containsExactly("a", "b \"quoted\"", "c");
    }

    @Test
    void roundTripsBooleanValues() {
        assertThat(CsvParsing.formatBoolean(true)).isEqualTo("1");
        assertThat(CsvParsing.parseBoolean("0")).isFalse();
        assertThat(CsvParsing.parseBoolean("1")).isTrue();
    }

    @Test
    void rejectsInvalidBooleanCsvValues() {
        assertThatThrownBy(() -> CsvParsing.parseBoolean("yes"))
            .isInstanceOf(IllegalArgumentException.class);
    }
}
