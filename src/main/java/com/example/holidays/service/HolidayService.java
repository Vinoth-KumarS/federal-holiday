package com.example.holidays.service;

import com.example.holidays.domain.Country;
import com.example.holidays.domain.Holiday;
import com.example.holidays.exception.DuplicateHolidayException;
import com.example.holidays.exception.ResourceNotFoundException;
import com.example.holidays.repository.HolidayRepository;
import com.example.holidays.repository.HolidaySpecifications;
import com.example.holidays.web.dto.HolidayRequest;
import com.example.holidays.web.dto.HolidayResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;
import java.util.Optional;

@Service
@Transactional(readOnly = true)
public class HolidayService {

    private final HolidayRepository holidayRepository;
    private final CountryService countryService;
    private final HolidayMapper holidayMapper;

    public HolidayService(HolidayRepository holidayRepository,
                          CountryService countryService,
                          HolidayMapper holidayMapper) {
        this.holidayRepository = holidayRepository;
        this.countryService = countryService;
        this.holidayMapper = holidayMapper;
    }

    public Page<HolidayResponse> list(HolidayQuery query, Pageable pageable) {
        countryService.requireByCode(query.countryCode());

        Specification<Holiday> specification = Specification
                .where(HolidaySpecifications.hasCountryCode(query.countryCode()))
                .and(HolidaySpecifications.dateOnOrAfter(query.from()))
                .and(HolidaySpecifications.dateOnOrBefore(query.to()))
                .and(HolidaySpecifications.nameContains(query.name()));

        return holidayRepository.findAll(specification, pageable).map(holidayMapper::toResponse);
    }

    public HolidayResponse get(String countryCode, Long holidayId) {
        Country country = countryService.requireByCode(countryCode);
        return holidayMapper.toResponse(requireHoliday(country, holidayId));
    }

    @Transactional
    public HolidayResponse create(String countryCode, HolidayRequest request) {
        Country country = countryService.requireByCode(countryCode);
        findExisting(country, request).ifPresent(existing -> {
            throw new DuplicateHolidayException(country.getCode(), request.name(), request.date());
        });

        Holiday holiday = new Holiday(country, request.name().trim(), request.date(), request.description());
        return holidayMapper.toResponse(holidayRepository.saveAndFlush(holiday));
    }

    @Transactional
    public HolidayResponse update(String countryCode, Long holidayId, HolidayRequest request) {
        Country country = countryService.requireByCode(countryCode);
        Holiday holiday = requireHoliday(country, holidayId);

        findExisting(country, request)
                .filter(other -> !Objects.equals(other.getId(), holidayId))
                .ifPresent(other -> {
                    throw new DuplicateHolidayException(country.getCode(), request.name(), request.date());
                });

        applyChanges(holiday, request);
        return holidayMapper.toResponse(holidayRepository.saveAndFlush(holiday));
    }

    @Transactional
    public void delete(String countryCode, Long holidayId) {
        Country country = countryService.requireByCode(countryCode);
        holidayRepository.delete(requireHoliday(country, holidayId));
    }


    @Transactional
    public boolean upsert(Country country, HolidayRequest request) {
        Optional<Holiday> existing = findExisting(country, request);
        if (existing.isPresent()) {
            Holiday holiday = existing.get();
            applyChanges(holiday, request);
            holidayRepository.save(holiday);
            return false;
        }

        holidayRepository.save(new Holiday(country, request.name().trim(), request.date(), request.description()));
        return true;
    }

    private void applyChanges(Holiday holiday, HolidayRequest request) {
        holiday.setName(request.name().trim());
        holiday.setDate(request.date());
        holiday.setDescription(request.description());
    }

    private Optional<Holiday> findExisting(Country country, HolidayRequest request) {
        return holidayRepository.findByCountryAndDateAndNameIgnoreCase(country, request.date(), request.name().trim());
    }

    private Holiday requireHoliday(Country country, Long holidayId) {
        Holiday holiday = holidayRepository.findById(holidayId)
                .orElseThrow(() -> ResourceNotFoundException.holiday(holidayId));

        if (!Objects.equals(holiday.getCountry().getId(), country.getId())) {
            throw ResourceNotFoundException.holiday(holidayId);
        }
        return holiday;
    }
}
