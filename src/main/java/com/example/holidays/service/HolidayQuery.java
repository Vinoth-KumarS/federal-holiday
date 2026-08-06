package com.example.holidays.service;

import com.example.holidays.exception.InvalidRequestException;

import java.time.LocalDate;


public record HolidayQuery(String countryCode, LocalDate from, LocalDate to, String name) {

    public static HolidayQuery of(String countryCode, Integer year, LocalDate from, LocalDate to, String name) {
        if (year != null && (from != null || to != null)) {
            throw new InvalidRequestException("Provide either 'year' or a 'from'/'to' range, not both");
        }
        if (year != null) {
            return new HolidayQuery(countryCode, LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31), name);
        }
        if (from != null && to != null && from.isAfter(to)) {
            throw new InvalidRequestException("'from' must not be after 'to'");
        }
        return new HolidayQuery(countryCode, from, to, name);
    }
}
