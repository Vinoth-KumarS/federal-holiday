package com.example.holidays.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.time.LocalDate;

@Schema(description = "A federal holiday")
public record HolidayResponse(
        Long id,
        String countryCode,
        String countryName,
        String name,
        LocalDate date,
        String description,
        Instant createdAt,
        Instant updatedAt) {
}
