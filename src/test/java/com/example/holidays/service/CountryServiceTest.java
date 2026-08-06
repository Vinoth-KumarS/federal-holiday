package com.example.holidays.service;

import com.example.holidays.domain.Country;
import com.example.holidays.exception.ResourceNotFoundException;
import com.example.holidays.repository.CountryRepository;
import com.example.holidays.web.dto.CountryResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static com.example.holidays.DomainFixtures.canada;
import static com.example.holidays.DomainFixtures.unitedStates;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;

@ExtendWith(MockitoExtension.class)
class CountryServiceTest {

    @Mock
    private CountryRepository countryRepository;

    @Spy
    private HolidayMapper holidayMapper = new HolidayMapper();

    @InjectMocks
    private CountryService countryService;

    @Test
    void listsSupportedCountries() {
        given(countryRepository.findAllByOrderByNameAsc()).willReturn(List.of(canada(), unitedStates()));

        List<CountryResponse> countries = countryService.listCountries();

        assertThat(countries).containsExactly(
                new CountryResponse("CA", "Canada"),
                new CountryResponse("US", "United States"));
    }

    @Test
    void findsACountryByItsCode() {
        Country canada = canada();
        given(countryRepository.findByCode("CA")).willReturn(Optional.of(canada));

        assertThat(countryService.requireByCode("CA")).isSameAs(canada);
    }

    @Test
    void normalisesTheCodeBeforeLookingItUp() {
        Country canada = canada();
        given(countryRepository.findByCode("CA")).willReturn(Optional.of(canada));

        assertThat(countryService.requireByCode(" ca ")).isSameAs(canada);
    }

    @Test
    void failsForAnUnsupportedCountry() {
        given(countryRepository.findByCode("MX")).willReturn(Optional.empty());

        assertThatThrownBy(() -> countryService.requireByCode("mx"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Country 'MX' is not supported");
    }

    @Test
    void failsForAMissingCountryCode() {
        given(countryRepository.findByCode("")).willReturn(Optional.empty());

        assertThatThrownBy(() -> countryService.requireByCode(null))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
