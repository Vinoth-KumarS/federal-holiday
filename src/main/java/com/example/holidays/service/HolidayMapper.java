package com.example.holidays.service;

import com.example.holidays.domain.Holiday;
import com.example.holidays.web.dto.CountryResponse;
import com.example.holidays.domain.Country;
import com.example.holidays.web.dto.HolidayResponse;
import org.springframework.stereotype.Component;

@Component
public class HolidayMapper {

    public HolidayResponse toResponse(Holiday holiday) {
        Country country = holiday.getCountry();
        return new HolidayResponse(
                holiday.getId(),
                country.getCode(),
                country.getName(),
                holiday.getName(),
                holiday.getDate(),
                holiday.getDescription(),
                holiday.getCreatedAt(),
                holiday.getUpdatedAt());
    }

    public CountryResponse toResponse(Country country) {
        return new CountryResponse(country.getCode(), country.getName());
    }
}
