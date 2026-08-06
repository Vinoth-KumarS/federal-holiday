package com.example.holidays.importer;

import com.example.holidays.exception.FileParsingException;
import com.example.holidays.web.dto.HolidayRequest;
import com.opencsv.CSVReader;
import com.opencsv.exceptions.CsvValidationException;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;


@Component
public class CsvHolidayFileParser implements HolidayFileParser {

    private static final String NAME_COLUMN = "name";
    private static final String DATE_COLUMN = "date";
    private static final String DESCRIPTION_COLUMN = "description";
    private static final List<String> CONTENT_TYPES = List.of("text/csv", "application/csv", "text/comma-separated-values");

    @Override
    public String format() {
        return "csv";
    }

    @Override
    public boolean supports(String filename, String contentType) {
        return FileFormatMatcher.matches(filename, contentType, ".csv", CONTENT_TYPES);
    }

    @Override
    public List<HolidayImportRow> parse(InputStream inputStream) {
        try (Reader reader = new InputStreamReader(inputStream, StandardCharsets.UTF_8);
             CSVReader csvReader = new CSVReader(reader)) {

            Map<String, Integer> columns = readHeader(csvReader);
            return readRows(csvReader, columns);

        } catch (IOException | CsvValidationException e) {
            throw new FileParsingException("The CSV file could not be read: " + e.getMessage(), e);
        }
    }

    private Map<String, Integer> readHeader(CSVReader csvReader) throws IOException, CsvValidationException {
        String[] header = csvReader.readNext();
        if (header == null) {
            throw new FileParsingException("The CSV file is empty");
        }

        Map<String, Integer> columns = new HashMap<>();
        for (int i = 0; i < header.length; i++) {
            columns.put(header[i].trim().toLowerCase(Locale.ROOT), i);
        }
        if (!columns.containsKey(NAME_COLUMN) || !columns.containsKey(DATE_COLUMN)) {
            throw new FileParsingException("The CSV header must contain the columns 'name' and 'date'");
        }
        return columns;
    }

    private List<HolidayImportRow> readRows(CSVReader csvReader, Map<String, Integer> columns)
            throws IOException, CsvValidationException {

        List<HolidayImportRow> rows = new ArrayList<>();
        int rowNumber = 0;
        String[] values;

        while ((values = csvReader.readNext()) != null) {
            if (isBlank(values)) {
                continue;
            }
            rowNumber++;
            rows.add(toRow(rowNumber, values, columns));
        }
        return rows;
    }

    private HolidayImportRow toRow(int rowNumber, String[] values, Map<String, Integer> columns) {
        String name = valueAt(values, columns.get(NAME_COLUMN));
        String rawDate = valueAt(values, columns.get(DATE_COLUMN));
        String description = valueAt(values, columns.get(DESCRIPTION_COLUMN));

        if (name == null || name.isBlank()) {
            return HolidayImportRow.rejected(rowNumber, "name is required");
        }
        if (rawDate == null || rawDate.isBlank()) {
            return HolidayImportRow.rejected(rowNumber, "date is required");
        }

        try {
            LocalDate date = LocalDate.parse(rawDate.trim());
            return HolidayImportRow.parsed(rowNumber, new HolidayRequest(name.trim(), date, trimToNull(description)));
        } catch (DateTimeParseException e) {
            return HolidayImportRow.rejected(rowNumber, "'" + rawDate.trim() + "' is not a valid date, expected yyyy-MM-dd");
        }
    }

    private String valueAt(String[] values, Integer index) {
        return index == null || index >= values.length ? null : values[index];
    }

    private String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private boolean isBlank(String[] values) {
        return Arrays.stream(values).allMatch(value -> value == null || value.isBlank());
    }
}
