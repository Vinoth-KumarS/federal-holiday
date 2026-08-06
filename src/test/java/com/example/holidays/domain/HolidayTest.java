package com.example.holidays.domain;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;

import static com.example.holidays.DomainFixtures.canada;
import static com.example.holidays.DomainFixtures.country;
import static com.example.holidays.DomainFixtures.holiday;
import static org.assertj.core.api.Assertions.assertThat;

class HolidayTest {

    @Test
    void stampsCreationAndUpdateTimesWhenFirstPersisted() {
        Holiday holiday = new Holiday(canada(), "Canada Day", LocalDate.of(2025, 7, 1), null);

        holiday.onCreate();

        assertThat(holiday.getCreatedAt()).isNotNull();
        assertThat(holiday.getUpdatedAt()).isEqualTo(holiday.getCreatedAt());
    }

    @Test
    void movesTheUpdateTimeForwardOnModification() {
        Holiday holiday = holiday(1L, canada(), "Canada Day", LocalDate.of(2025, 7, 1), null);
        Instant createdAt = holiday.getCreatedAt();

        holiday.onUpdate();

        assertThat(holiday.getCreatedAt()).isEqualTo(createdAt);
        assertThat(holiday.getUpdatedAt()).isAfterOrEqualTo(createdAt);
    }

    @Test
    void exposesItsMutableState() {
        Holiday holiday = holiday(1L, canada(), "Canada Day", LocalDate.of(2025, 7, 1), "old");
        Country unitedStates = country(2L, "US", "United States");

        holiday.setCountry(unitedStates);
        holiday.setName("Independence Day");
        holiday.setDate(LocalDate.of(2025, 7, 4));
        holiday.setDescription("new");

        assertThat(holiday.getCountry()).isEqualTo(unitedStates);
        assertThat(holiday.getName()).isEqualTo("Independence Day");
        assertThat(holiday.getDate()).isEqualTo(LocalDate.of(2025, 7, 4));
        assertThat(holiday.getDescription()).isEqualTo("new");
    }

    @Test
    void identifiesHolidaysByPersistedIdentity() {
        Holiday persisted = holiday(1L, canada(), "Canada Day", LocalDate.of(2025, 7, 1), null);
        Holiday sameId = holiday(1L, canada(), "Renamed", LocalDate.of(2025, 8, 1), null);
        Holiday otherId = holiday(2L, canada(), "Canada Day", LocalDate.of(2025, 7, 1), null);
        Holiday unsaved = new Holiday(canada(), "Canada Day", LocalDate.of(2025, 7, 1), null);

        assertThat(persisted).isEqualTo(persisted)
                .isEqualTo(sameId)
                .isNotEqualTo(otherId)
                .isNotEqualTo(unsaved)
                .isNotEqualTo("not a holiday");
        assertThat(persisted).hasSameHashCodeAs(otherId);
    }

    @Test
    void describesItselfForLogging() {
        assertThat(holiday(1L, canada(), "Canada Day", LocalDate.of(2025, 7, 1), null))
                .hasToString("Holiday{id=1, name='Canada Day', date=2025-07-01}");
    }
}
