package com.example.holidays.importer;

import com.example.holidays.exception.FileParsingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JsonHolidayFileParserTest {

    private final JsonHolidayFileParser parser = new JsonHolidayFileParser(new ObjectMapper());

    private static InputStream json(String content) {
        return new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void reportsItsFormat() {
        assertThat(parser.format()).isEqualTo("json");
    }

    @Test
    void supportsJsonFilesAndContentTypes() {
        assertThat(parser.supports("holidays.json", null)).isTrue();
        assertThat(parser.supports("upload", "application/json;charset=UTF-8")).isTrue();
        assertThat(parser.supports("holidays.csv", "text/csv")).isFalse();
    }

    @Test
    void parsesAnArrayOfHolidays() {
        List<HolidayImportRow> rows = parser.parse(json("""
                [
                  {"name": "Canada Day", "date": "2025-07-01", "description": "Confederation"},
                  {"name": "Labour Day", "date": "2025-09-01"}
                ]
                """));

        assertThat(rows).hasSize(2);
        assertThat(rows.get(0).holiday().name()).isEqualTo("Canada Day");
        assertThat(rows.get(0).holiday().date()).isEqualTo(LocalDate.of(2025, 7, 1));
        assertThat(rows.get(0).holiday().description()).isEqualTo("Confederation");
        assertThat(rows.get(1).holiday().description()).isNull();
    }

    @Test
    void parsesAnEmptyArray() {
        assertThat(parser.parse(json("[]"))).isEmpty();
    }

    @Test
    void rejectsElementsThatAreNotObjects() {
        List<HolidayImportRow> rows = parser.parse(json("[\"Canada Day\"]"));

        assertThat(rows.get(0).isValid()).isFalse();
        assertThat(rows.get(0).error()).isEqualTo("expected a JSON object");
    }

    @Test
    void rejectsElementsMissingRequiredFields() {
        List<HolidayImportRow> rows = parser.parse(json("""
                [
                  {"date": "2025-07-01"},
                  {"name": "Labour Day"},
                  {"name": null, "date": "2025-07-01"},
                  {"name": 42, "date": "2025-07-01"}
                ]
                """));

        assertThat(rows).extracting(HolidayImportRow::error)
                .containsExactly("name is required", "date is required", "name is required", "name is required");
    }

    @Test
    void rejectsElementsWithAnUnparseableDate() {
        List<HolidayImportRow> rows = parser.parse(json("[{\"name\": \"Canada Day\", \"date\": \"July 1\"}]"));

        assertThat(rows.get(0).error()).isEqualTo("'July 1' is not a valid date, expected yyyy-MM-dd");
    }

    @Test
    void numbersRowsFromOne() {
        List<HolidayImportRow> rows = parser.parse(json("""
                [{"name": "A", "date": "2025-01-01"}, {"name": "B", "date": "2025-01-02"}]
                """));

        assertThat(rows).extracting(HolidayImportRow::rowNumber).containsExactly(1, 2);
    }

    @Test
    void failsWhenTheDocumentIsNotAnArray() {
        assertThatThrownBy(() -> parser.parse(json("{\"name\": \"Canada Day\"}")))
                .isInstanceOf(FileParsingException.class)
                .hasMessage("The JSON file must contain an array of holidays");
    }

    @Test
    void failsWhenTheDocumentIsMalformed() {
        assertThatThrownBy(() -> parser.parse(json("[{\"name\": ")))
                .isInstanceOf(FileParsingException.class)
                .hasMessageContaining("could not be read");
    }
}
