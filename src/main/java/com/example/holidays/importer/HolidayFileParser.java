package com.example.holidays.importer;

import java.io.InputStream;
import java.util.List;


public interface HolidayFileParser {

    /**
     * @return the format label used in API documentation and error messages, for example {@code csv}
     */
    String format();

    boolean supports(String filename, String contentType);

    /**
     * @throws com.example.holidays.exception.FileParsingException if the file as a whole cannot be read
     */
    List<HolidayImportRow> parse(InputStream inputStream);
}
