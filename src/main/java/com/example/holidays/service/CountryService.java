package com.example.holidays.service;

import com.example.holidays.domain.Country;
import com.example.holidays.exception.ResourceNotFoundException;
import com.example.holidays.repository.CountryRepository;
import com.example.holidays.web.dto.CountryResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
@Transactional(readOnly = true)
public class CountryService {

    private final CountryRepository countryRepository;
    private final HolidayMapper holidayMapper;

    public CountryService(CountryRepository countryRepository, HolidayMapper holidayMapper) {
        this.countryRepository = countryRepository;
        this.holidayMapper = holidayMapper;
    }

    public List<CountryResponse> listCountries() {
        return countryRepository.findAllByOrderByNameAsc().stream()
                .map(holidayMapper::toResponse)
                .toList();
    }

    public Country requireByCode(String code) {
        String normalised = normalise(code);
        return countryRepository.findByCode(normalised)
                .orElseThrow(() -> ResourceNotFoundException.country(normalised));
    }

    private String normalise(String code) {
        return code == null ? "" : code.trim().toUpperCase(Locale.ROOT);
    }
}
