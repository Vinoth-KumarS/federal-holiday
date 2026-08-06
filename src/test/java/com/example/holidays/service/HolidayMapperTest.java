package com.example.holidays.service;

import com.example.holidays.domain.Holiday;
import com.example.holidays.web.dto.CountryResponse;
import com.example.holidays.web.dto.HolidayResponse;
import org.junit.jupiter.api.Test;

import static com.example.holidays.DomainFixtures.CANADA_DAY;
import static com.example.holidays.DomainFixtures.canada;
import static com.example.holidays.DomainFixtures.canadaDay;
import static org.assertj.core.api.Assertions.assertThat;

class HolidayMapperTest {

    private final HolidayMapper mapper = new HolidayMapper();

    @Test
    void mapsAHolidayWithItsCountryDetails() {
        Holiday holiday = canadaDay();

        HolidayResponse response = mapper.toResponse(holiday);

        assertThat(response.id()).isEqualTo(10L);
        assertThat(response.countryCode()).isEqualTo("CA");
        assertThat(response.countryName()).isEqualTo("Canada");
        assertThat(response.name()).isEqualTo("Canada Day");
        assertThat(response.date()).isEqualTo(CANADA_DAY);
        assertThat(response.description()).isEqualTo("Confederation");
        assertThat(response.createdAt()).isEqualTo(holiday.getCreatedAt());
        assertThat(response.updatedAt()).isEqualTo(holiday.getUpdatedAt());
    }

    @Test
    void mapsACountry() {
        assertThat(mapper.toResponse(canada())).isEqualTo(new CountryResponse("CA", "Canada"));
    }
}
