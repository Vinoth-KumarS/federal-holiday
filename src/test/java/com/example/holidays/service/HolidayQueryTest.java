package com.example.holidays.service;

import com.example.holidays.exception.InvalidRequestException;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class HolidayQueryTest {

    @Test
    void expandsAYearIntoAFullDateRange() {
        HolidayQuery query = HolidayQuery.of("CA", 2025, null, null, null);

        assertThat(query.from()).isEqualTo(LocalDate.of(2025, 1, 1));
        assertThat(query.to()).isEqualTo(LocalDate.of(2025, 12, 31));
    }

    @Test
    void keepsAnExplicitRange() {
        LocalDate from = LocalDate.of(2025, 3, 1);
        LocalDate to = LocalDate.of(2025, 4, 1);

        HolidayQuery query = HolidayQuery.of("US", null, from, to, "day");

        assertThat(query.countryCode()).isEqualTo("US");
        assertThat(query.from()).isEqualTo(from);
        assertThat(query.to()).isEqualTo(to);
        assertThat(query.name()).isEqualTo("day");
    }

    @Test
    void allowsAnOpenEndedRange() {
        HolidayQuery query = HolidayQuery.of("CA", null, LocalDate.of(2025, 3, 1), null, null);

        assertThat(query.from()).isEqualTo(LocalDate.of(2025, 3, 1));
        assertThat(query.to()).isNull();
    }

    @Test
    void allowsNoFiltersAtAll() {
        HolidayQuery query = HolidayQuery.of("CA", null, null, null, null);

        assertThat(query.from()).isNull();
        assertThat(query.to()).isNull();
    }

    @Test
    void rejectsAYearCombinedWithARange() {
        assertThatThrownBy(() -> HolidayQuery.of("CA", 2025, LocalDate.of(2025, 1, 1), null, null))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("not both");

        assertThatThrownBy(() -> HolidayQuery.of("CA", 2025, null, LocalDate.of(2025, 1, 1), null))
                .isInstanceOf(InvalidRequestException.class);
    }

    @Test
    void rejectsAnInvertedRange() {
        assertThatThrownBy(() -> HolidayQuery.of("CA", null, LocalDate.of(2025, 5, 1), LocalDate.of(2025, 4, 1), null))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("must not be after");
    }
}
