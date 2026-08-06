package com.example.holidays.repository;

import com.example.holidays.domain.Country;
import com.example.holidays.domain.Holiday;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.util.Optional;

public interface HolidayRepository extends JpaRepository<Holiday, Long>, JpaSpecificationExecutor<Holiday> {

    @Override
    @EntityGraph(attributePaths = "country")
    Page<Holiday> findAll(Specification<Holiday> specification, Pageable pageable);

    @Override
    @EntityGraph(attributePaths = "country")
    Optional<Holiday> findById(Long id);

    Optional<Holiday> findByCountryAndDateAndNameIgnoreCase(Country country, LocalDate date, String name);
}
