package com.example.holidays.service;

import com.example.holidays.domain.Country;
import com.example.holidays.domain.Holiday;
import com.example.holidays.exception.DuplicateHolidayException;
import com.example.holidays.exception.ResourceNotFoundException;
import com.example.holidays.repository.HolidayRepository;
import com.example.holidays.web.dto.HolidayRequest;
import com.example.holidays.web.dto.HolidayResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static com.example.holidays.DomainFixtures.CANADA_DAY;
import static com.example.holidays.DomainFixtures.canada;
import static com.example.holidays.DomainFixtures.canadaDay;
import static com.example.holidays.DomainFixtures.holiday;
import static com.example.holidays.DomainFixtures.unitedStates;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class HolidayServiceTest {

    @Mock
    private HolidayRepository holidayRepository;

    @Mock
    private CountryService countryService;

    @Captor
    private ArgumentCaptor<Holiday> holidayCaptor;

    private HolidayService holidayService;
    private Country canada;

    @BeforeEach
    void setUp() {
        holidayService = new HolidayService(holidayRepository, countryService, new HolidayMapper());
        canada = canada();
    }

    private HolidayRequest request(String name, LocalDate date, String description) {
        return new HolidayRequest(name, date, description);
    }

    @Test
    void listsHolidaysForACountry() {
        Pageable pageable = PageRequest.of(0, 20);
        given(countryService.requireByCode("CA")).willReturn(canada);
        given(holidayRepository.findAll(any(Specification.class), eq(pageable)))
                .willReturn(new PageImpl<>(List.of(canadaDay()), pageable, 1));

        Page<HolidayResponse> page = holidayService.list(HolidayQuery.of("CA", 2025, null, null, null), pageable);

        assertThat(page.getTotalElements()).isEqualTo(1);
        assertThat(page.getContent()).singleElement()
                .satisfies(response -> assertThat(response.name()).isEqualTo("Canada Day"));
    }

    @Test
    void listingAnUnknownCountryFails() {
        given(countryService.requireByCode("MX")).willThrow(ResourceNotFoundException.country("MX"));

        HolidayQuery query = HolidayQuery.of("MX", null, null, null, null);
        Pageable pageable = PageRequest.of(0, 20);

        assertThatThrownBy(() -> holidayService.list(query, pageable))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(holidayRepository, never()).findAll(any(Specification.class), any(Pageable.class));
    }

    @Test
    void fetchesASingleHoliday() {
        given(countryService.requireByCode("CA")).willReturn(canada);
        given(holidayRepository.findById(10L)).willReturn(Optional.of(canadaDay()));

        assertThat(holidayService.get("CA", 10L).name()).isEqualTo("Canada Day");
    }

    @Test
    void fetchingAMissingHolidayFails() {
        given(countryService.requireByCode("CA")).willReturn(canada);
        given(holidayRepository.findById(99L)).willReturn(Optional.empty());

        assertThatThrownBy(() -> holidayService.get("CA", 99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Holiday 99 was not found");
    }

    @Test
    void aHolidayIsInvisibleThroughAnotherCountry() {
        given(countryService.requireByCode("US")).willReturn(unitedStates());
        given(holidayRepository.findById(10L)).willReturn(Optional.of(canadaDay()));

        assertThatThrownBy(() -> holidayService.get("US", 10L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void createsAHolidayAndTrimsItsName() {
        given(countryService.requireByCode("CA")).willReturn(canada);
        given(holidayRepository.findByCountryAndDateAndNameIgnoreCase(canada, CANADA_DAY, "Canada Day"))
                .willReturn(Optional.empty());
        given(holidayRepository.saveAndFlush(any(Holiday.class)))
                .willAnswer(invocation -> stamp(invocation.getArgument(0)));

        HolidayResponse response = holidayService.create("CA", request("  Canada Day  ", CANADA_DAY, "Confederation"));

        verify(holidayRepository).saveAndFlush(holidayCaptor.capture());
        assertThat(holidayCaptor.getValue().getName()).isEqualTo("Canada Day");
        assertThat(holidayCaptor.getValue().getCountry()).isSameAs(canada);
        assertThat(response.name()).isEqualTo("Canada Day");
        assertThat(response.countryCode()).isEqualTo("CA");
    }

    @Test
    void refusesToCreateADuplicateHoliday() {
        given(countryService.requireByCode("CA")).willReturn(canada);
        given(holidayRepository.findByCountryAndDateAndNameIgnoreCase(canada, CANADA_DAY, "Canada Day"))
                .willReturn(Optional.of(canadaDay()));

        HolidayRequest request = request("Canada Day", CANADA_DAY, null);

        assertThatThrownBy(() -> holidayService.create("CA", request))
                .isInstanceOf(DuplicateHolidayException.class)
                .hasMessageContaining("already exists for country 'CA'");
        verify(holidayRepository, never()).saveAndFlush(any());
    }

    @Test
    void updatesAnExistingHoliday() {
        Holiday existing = canadaDay();
        given(countryService.requireByCode("CA")).willReturn(canada);
        given(holidayRepository.findById(10L)).willReturn(Optional.of(existing));
        given(holidayRepository.findByCountryAndDateAndNameIgnoreCase(canada, LocalDate.of(2025, 7, 2), "Canada Day observed"))
                .willReturn(Optional.empty());
        given(holidayRepository.saveAndFlush(existing)).willReturn(existing);

        HolidayResponse response = holidayService.update("CA", 10L,
                request("Canada Day observed", LocalDate.of(2025, 7, 2), "Moved"));

        assertThat(response.name()).isEqualTo("Canada Day observed");
        assertThat(response.date()).isEqualTo(LocalDate.of(2025, 7, 2));
        assertThat(response.description()).isEqualTo("Moved");
    }

    @Test
    void updatingAHolidayToItsOwnValuesIsAllowed() {
        Holiday existing = canadaDay();
        given(countryService.requireByCode("CA")).willReturn(canada);
        given(holidayRepository.findById(10L)).willReturn(Optional.of(existing));
        given(holidayRepository.findByCountryAndDateAndNameIgnoreCase(canada, CANADA_DAY, "Canada Day"))
                .willReturn(Optional.of(existing));
        given(holidayRepository.saveAndFlush(existing)).willReturn(existing);

        HolidayResponse response = holidayService.update("CA", 10L, request("Canada Day", CANADA_DAY, "Updated note"));

        assertThat(response.description()).isEqualTo("Updated note");
    }

    @Test
    void refusesToUpdateOntoAnotherHoliday() {
        Holiday existing = canadaDay();
        Holiday clash = holiday(11L, canada, "Labour Day", LocalDate.of(2025, 9, 1), null);
        given(countryService.requireByCode("CA")).willReturn(canada);
        given(holidayRepository.findById(10L)).willReturn(Optional.of(existing));
        given(holidayRepository.findByCountryAndDateAndNameIgnoreCase(canada, LocalDate.of(2025, 9, 1), "Labour Day"))
                .willReturn(Optional.of(clash));

        HolidayRequest request = request("Labour Day", LocalDate.of(2025, 9, 1), null);

        assertThatThrownBy(() -> holidayService.update("CA", 10L, request))
                .isInstanceOf(DuplicateHolidayException.class);
        verify(holidayRepository, never()).saveAndFlush(any());
    }

    @Test
    void updatingAMissingHolidayFails() {
        given(countryService.requireByCode("CA")).willReturn(canada);
        given(holidayRepository.findById(99L)).willReturn(Optional.empty());

        HolidayRequest request = request("Canada Day", CANADA_DAY, null);

        assertThatThrownBy(() -> holidayService.update("CA", 99L, request))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void deletesAHoliday() {
        Holiday existing = canadaDay();
        given(countryService.requireByCode("CA")).willReturn(canada);
        given(holidayRepository.findById(10L)).willReturn(Optional.of(existing));

        holidayService.delete("CA", 10L);

        verify(holidayRepository).delete(existing);
    }

    @Test
    void upsertCreatesWhenTheHolidayIsNew() {
        given(holidayRepository.findByCountryAndDateAndNameIgnoreCase(canada, CANADA_DAY, "Canada Day"))
                .willReturn(Optional.empty());

        boolean created = holidayService.upsert(canada, request("Canada Day", CANADA_DAY, "Confederation"));

        assertThat(created).isTrue();
        verify(holidayRepository).save(holidayCaptor.capture());
        assertThat(holidayCaptor.getValue().getName()).isEqualTo("Canada Day");
    }

    @Test
    void upsertUpdatesWhenTheHolidayAlreadyExists() {
        Holiday existing = canadaDay();
        given(holidayRepository.findByCountryAndDateAndNameIgnoreCase(canada, CANADA_DAY, "Canada Day"))
                .willReturn(Optional.of(existing));

        boolean created = holidayService.upsert(canada, request("Canada Day", CANADA_DAY, "Revised note"));

        assertThat(created).isFalse();
        assertThat(existing.getDescription()).isEqualTo("Revised note");
        verify(holidayRepository).save(existing);
    }

    private Holiday stamp(Holiday holiday) {
        return holiday(1L, holiday.getCountry(), holiday.getName(), holiday.getDate(), holiday.getDescription());
    }
}
