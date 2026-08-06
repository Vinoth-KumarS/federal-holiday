package com.example.holidays.importer;

import com.example.holidays.exception.UnsupportedFileFormatException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class HolidayFileParserRegistryTest {

    private final CsvHolidayFileParser csvParser = new CsvHolidayFileParser();
    private final JsonHolidayFileParser jsonParser = new JsonHolidayFileParser(new ObjectMapper());
    private final HolidayFileParserRegistry registry =
            new HolidayFileParserRegistry(List.of(csvParser, jsonParser));

    @Test
    void resolvesTheParserThatSupportsTheUpload() {
        assertThat(registry.resolve("holidays.csv", "text/csv")).isSameAs(csvParser);
        assertThat(registry.resolve("holidays.json", "application/json")).isSameAs(jsonParser);
    }

    @Test
    void failsWhenNoParserSupportsTheUpload() {
        assertThatThrownBy(() -> registry.resolve("holidays.xlsx", "application/vnd.ms-excel"))
                .isInstanceOf(UnsupportedFileFormatException.class)
                .hasMessageContaining("holidays.xlsx")
                .hasMessageContaining("csv, json");
    }

    @Test
    void listsTheSupportedFormatsAlphabetically() {
        assertThat(registry.supportedFormats()).containsExactly("csv", "json");
    }

    @Test
    void picksUpAnyNewlyRegisteredParserWithoutFurtherChanges() {
        HolidayFileParser xmlParser = new HolidayFileParser() {
            @Override
            public String format() {
                return "xml";
            }

            @Override
            public boolean supports(String filename, String contentType) {
                return filename != null && filename.endsWith(".xml");
            }

            @Override
            public List<HolidayImportRow> parse(InputStream inputStream) {
                return List.of();
            }
        };

        HolidayFileParserRegistry extended = new HolidayFileParserRegistry(List.of(csvParser, xmlParser));

        assertThat(extended.resolve("holidays.xml", null)).isSameAs(xmlParser);
        assertThat(extended.supportedFormats()).containsExactly("csv", "xml");
    }
}
