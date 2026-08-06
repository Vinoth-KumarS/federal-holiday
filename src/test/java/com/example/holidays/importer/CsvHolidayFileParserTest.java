package com.example.holidays.importer;

import com.example.holidays.exception.FileParsingException;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CsvHolidayFileParserTest {

    private final CsvHolidayFileParser parser = new CsvHolidayFileParser();

    private static InputStream csv(String content) {
        return new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void reportsItsFormat() {
        assertThat(parser.format()).isEqualTo("csv");
    }

    @Test
    void supportsFilesByExtensionRegardlessOfCase() {
        assertThat(parser.supports("holidays.csv", null)).isTrue();
        assertThat(parser.supports("HOLIDAYS.CSV", "application/octet-stream")).isTrue();
    }

    @Test
    void supportsFilesByContentTypeWhenTheNameIsUnhelpful() {
        assertThat(parser.supports("upload", "text/csv; charset=UTF-8")).isTrue();
        assertThat(parser.supports(null, "application/csv")).isTrue();
    }

    @Test
    void rejectsFilesItCannotHandle() {
        assertThat(parser.supports("holidays.json", "application/json")).isFalse();
        assertThat(parser.supports("holidays", null)).isFalse();
        assertThat(parser.supports(null, null)).isFalse();
    }

    @Test
    void parsesRowsIntoHolidays() {
        List<HolidayImportRow> rows = parser.parse(csv("""
                name,date,description
                Canada Day,2025-07-01,Confederation
                Labour Day,2025-09-01,
                """));

        assertThat(rows).hasSize(2);
        assertThat(rows.get(0).isValid()).isTrue();
        assertThat(rows.get(0).rowNumber()).isEqualTo(1);
        assertThat(rows.get(0).holiday().name()).isEqualTo("Canada Day");
        assertThat(rows.get(0).holiday().date()).isEqualTo(LocalDate.of(2025, 7, 1));
        assertThat(rows.get(0).holiday().description()).isEqualTo("Confederation");
        assertThat(rows.get(1).holiday().description()).isNull();
    }

    @Test
    void acceptsColumnsInAnyOrderAndIgnoresHeaderCasing() {
        List<HolidayImportRow> rows = parser.parse(csv("""
                Date,DESCRIPTION,Name
                2025-07-04,Fireworks,Independence Day
                """));

        assertThat(rows).hasSize(1);
        assertThat(rows.get(0).holiday().name()).isEqualTo("Independence Day");
        assertThat(rows.get(0).holiday().description()).isEqualTo("Fireworks");
    }

    @Test
    void treatsTheDescriptionColumnAsOptional() {
        List<HolidayImportRow> rows = parser.parse(csv("""
                name,date
                Victoria Day,2025-05-19
                """));

        assertThat(rows).hasSize(1);
        assertThat(rows.get(0).holiday().description()).isNull();
    }

    @Test
    void honoursQuotedValuesContainingCommas() {
        List<HolidayImportRow> rows = parser.parse(csv("""
                name,date,description
                "Thanksgiving, Canadian",2025-10-13,"Harvest, family"
                """));

        assertThat(rows.get(0).holiday().name()).isEqualTo("Thanksgiving, Canadian");
        assertThat(rows.get(0).holiday().description()).isEqualTo("Harvest, family");
    }

    @Test
    void skipsBlankLinesWithoutCountingThem() {
        List<HolidayImportRow> rows = parser.parse(csv("""
                name,date
                Canada Day,2025-07-01

                Labour Day,2025-09-01
                """));

        assertThat(rows).hasSize(2);
        assertThat(rows.get(1).rowNumber()).isEqualTo(2);
    }

    @Test
    void rejectsRowsWithoutANameButKeepsReadingTheFile() {
        List<HolidayImportRow> rows = parser.parse(csv("""
                name,date
                 ,2025-07-01
                Labour Day,2025-09-01
                """));

        assertThat(rows).hasSize(2);
        assertThat(rows.get(0).isValid()).isFalse();
        assertThat(rows.get(0).error()).isEqualTo("name is required");
        assertThat(rows.get(1).isValid()).isTrue();
    }

    @Test
    void rejectsRowsWithoutADate() {
        List<HolidayImportRow> rows = parser.parse(csv("""
                name,date
                Canada Day,
                """));

        assertThat(rows.get(0).error()).isEqualTo("date is required");
    }

    @Test
    void rejectsRowsWithAnUnparseableDate() {
        List<HolidayImportRow> rows = parser.parse(csv("""
                name,date
                Canada Day,01/07/2025
                """));

        assertThat(rows.get(0).error()).isEqualTo("'01/07/2025' is not a valid date, expected yyyy-MM-dd");
    }

    @Test
    void rejectsRowsThatStopBeforeTheDateColumn() {
        List<HolidayImportRow> rows = parser.parse(csv("""
                name,date
                Canada Day
                """));

        assertThat(rows.get(0).error()).isEqualTo("date is required");
    }

    @Test
    void failsWhenTheFileIsEmpty() {
        assertThatThrownBy(() -> parser.parse(csv("")))
                .isInstanceOf(FileParsingException.class)
                .hasMessage("The CSV file is empty");
    }

    @Test
    void failsWhenRequiredColumnsAreMissing() {
        assertThatThrownBy(() -> parser.parse(csv("holiday,when\nCanada Day,2025-07-01\n")))
                .isInstanceOf(FileParsingException.class)
                .hasMessageContaining("must contain the columns 'name' and 'date'");
    }

    @Test
    void failsWhenAQuotedFieldIsNeverClosed() {
        assertThatThrownBy(() -> parser.parse(csv("""
                name,date
                "Canada Day,2025-07-01
                Labour Day,2025-09-01
                Victoria Day,2025-05-19
                """)))
                .isInstanceOf(FileParsingException.class)
                .hasMessageContaining("could not be read");
    }
}
