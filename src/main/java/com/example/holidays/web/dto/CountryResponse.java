package com.example.holidays.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "A country supported by the API")
public record CountryResponse(
        @Schema(example = "CA") String code,
        @Schema(example = "Canada") String name) {
}
