package com.example.holidays.importer;

import com.example.holidays.exception.FileParsingException;
import com.example.holidays.web.dto.HolidayRequest;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;


@Component
public class JsonHolidayFileParser implements HolidayFileParser {

    private static final List<String> CONTENT_TYPES = List.of("application/json", "text/json");

    private final ObjectMapper objectMapper;

    public JsonHolidayFileParser(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public String format() {
        return "json";
    }

    @Override
    public boolean supports(String filename, String contentType) {
        return FileFormatMatcher.matches(filename, contentType, ".json", CONTENT_TYPES);
    }

    @Override
    public List<HolidayImportRow> parse(InputStream inputStream) {
        JsonNode root = readTree(inputStream);
        if (!root.isArray()) {
            throw new FileParsingException("The JSON file must contain an array of holidays");
        }

        List<HolidayImportRow> rows = new ArrayList<>();
        int rowNumber = 0;
        for (JsonNode element : root) {
            rowNumber++;
            rows.add(toRow(rowNumber, element));
        }
        return rows;
    }

    private JsonNode readTree(InputStream inputStream) {
        try {
            return objectMapper.readTree(inputStream);
        } catch (IOException e) {
            throw new FileParsingException("The JSON file could not be read: " + e.getMessage(), e);
        }
    }

    private HolidayImportRow toRow(int rowNumber, JsonNode element) {
        if (!element.isObject()) {
            return HolidayImportRow.rejected(rowNumber, "expected a JSON object");
        }

        String name = textOrNull(element, "name");
        String rawDate = textOrNull(element, "date");

        if (name == null || name.isBlank()) {
            return HolidayImportRow.rejected(rowNumber, "name is required");
        }
        if (rawDate == null || rawDate.isBlank()) {
            return HolidayImportRow.rejected(rowNumber, "date is required");
        }

        try {
            LocalDate date = LocalDate.parse(rawDate.trim());
            return HolidayImportRow.parsed(rowNumber,
                    new HolidayRequest(name.trim(), date, textOrNull(element, "description")));
        } catch (DateTimeParseException e) {
            return HolidayImportRow.rejected(rowNumber, "'" + rawDate.trim() + "' is not a valid date, expected yyyy-MM-dd");
        }
    }

    private String textOrNull(JsonNode element, String field) {
        JsonNode value = element.get(field);
        if (value == null || value.isNull() || !value.isTextual() || value.asText().isBlank()) {
            return null;
        }
        return value.asText().trim();
    }
}
