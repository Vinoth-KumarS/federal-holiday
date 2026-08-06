package com.example.holidays;

import com.example.holidays.domain.Country;
import com.example.holidays.domain.Holiday;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;

public final class DomainFixtures {

    public static final LocalDate CANADA_DAY = LocalDate.of(2025, 7, 1);

    private DomainFixtures() {
    }

    public static Country country(Long id, String code, String name) {
        Country country = new Country(code, name);
        ReflectionTestUtils.setField(country, "id", id);
        return country;
    }

    public static Country canada() {
        return country(1L, "CA", "Canada");
    }

    public static Country unitedStates() {
        return country(2L, "US", "United States");
    }

    public static Holiday holiday(Long id, Country country, String name, LocalDate date, String description) {
        Holiday holiday = new Holiday(country, name, date, description);
        ReflectionTestUtils.setField(holiday, "id", id);
        ReflectionTestUtils.invokeMethod(holiday, "onCreate");
        return holiday;
    }

    public static Holiday canadaDay() {
        return holiday(10L, canada(), "Canada Day", CANADA_DAY, "Confederation");
    }
}
