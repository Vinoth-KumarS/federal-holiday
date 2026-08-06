package com.example.holidays.exception;

import java.time.LocalDate;

public class DuplicateHolidayException extends RuntimeException {

    public DuplicateHolidayException(String countryCode, String name, LocalDate date) {
        super("Holiday '" + name + "' on " + date + " already exists for country '" + countryCode + "'");
    }
}
