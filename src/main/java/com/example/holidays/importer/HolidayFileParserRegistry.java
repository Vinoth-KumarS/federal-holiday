package com.example.holidays.importer;

import com.example.holidays.exception.UnsupportedFileFormatException;
import org.springframework.stereotype.Component;

import java.util.List;


@Component
public class HolidayFileParserRegistry {

    private final List<HolidayFileParser> parsers;

    public HolidayFileParserRegistry(List<HolidayFileParser> parsers) {
        this.parsers = List.copyOf(parsers);
    }

    public HolidayFileParser resolve(String filename, String contentType) {
        return parsers.stream()
                .filter(parser -> parser.supports(filename, contentType))
                .findFirst()
                .orElseThrow(() -> new UnsupportedFileFormatException(filename, supportedFormats()));
    }

    public List<String> supportedFormats() {
        return parsers.stream().map(HolidayFileParser::format).sorted().toList();
    }
}
