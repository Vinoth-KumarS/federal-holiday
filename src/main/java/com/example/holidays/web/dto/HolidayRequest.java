package com.example.holidays.web.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

@Schema(description = "Payload used to create or replace a federal holiday")
public record HolidayRequest(

        @Schema(example = "Canada Day")
        @NotBlank(message = "name is required")
        @Size(max = 150, message = "name must not exceed 150 characters")
        String name,

        @Schema(example = "2025-07-01", type = "string", format = "date")
        @NotNull(message = "date is required")
        @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
        LocalDate date,

        @Schema(example = "Marks the anniversary of Confederation")
        @Size(max = 500, message = "description must not exceed 500 characters")
        String description) {
}
