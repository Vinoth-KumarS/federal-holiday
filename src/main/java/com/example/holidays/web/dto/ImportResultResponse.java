package com.example.holidays.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "Outcome of a holiday file upload, reported per row")
public record ImportResultResponse(
        @Schema(example = "CA") String countryCode,
        @Schema(example = "holidays-ca-2025.csv") String filename,
        @Schema(description = "Rows found in the file, excluding the header") int totalRows,
        @Schema(description = "Rows that created a new holiday") int created,
        @Schema(description = "Rows that updated an existing holiday") int updated,
        @Schema(description = "Rows that could not be applied") int failed,
        List<ImportError> errors) {

    @Schema(description = "A single rejected row")
    public record ImportError(
            @Schema(description = "1-based row number within the file, excluding the header") int row,
            String message) {
    }
}
