package com.example.holidays.importer;

import com.example.holidays.web.dto.HolidayRequest;


public record HolidayImportRow(int rowNumber, HolidayRequest holiday, String error) {

    public static HolidayImportRow parsed(int rowNumber, HolidayRequest holiday) {
        return new HolidayImportRow(rowNumber, holiday, null);
    }

    public static HolidayImportRow rejected(int rowNumber, String error) {
        return new HolidayImportRow(rowNumber, null, error);
    }

    public boolean isValid() {
        return error == null;
    }
}
