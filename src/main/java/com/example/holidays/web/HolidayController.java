package com.example.holidays.web;

import com.example.holidays.service.HolidayQuery;
import com.example.holidays.service.HolidayService;
import com.example.holidays.web.dto.HolidayRequest;
import com.example.holidays.web.dto.HolidayResponse;
import com.example.holidays.web.dto.PagedResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/countries/{countryCode}/holidays")
@Tag(name = "Holidays", description = "Add, update and list the federal holidays of a country")
public class HolidayController {

    private final HolidayService holidayService;

    public HolidayController(HolidayService holidayService) {
        this.holidayService = holidayService;
    }

    @GetMapping
    @Operation(summary = "List holidays",
            description = "Filter by a whole year or by an explicit from/to range, optionally narrowed by name.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "A page of holidays"),
            @ApiResponse(responseCode = "400", description = "Conflicting or invalid filters", content = @Content),
            @ApiResponse(responseCode = "404", description = "Unknown country", content = @Content)
    })
    public ResponseEntity<PagedResponse<HolidayResponse>> listHolidays(
            @Parameter(description = "ISO 3166-1 alpha-2 country code", example = "CA")
            @PathVariable String countryCode,

            @Parameter(description = "Restrict to a calendar year", example = "2025")
            @RequestParam(required = false) Integer year,

            @Parameter(description = "Inclusive start date", example = "2025-01-01")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,

            @Parameter(description = "Inclusive end date", example = "2025-12-31")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,

            @Parameter(description = "Case-insensitive partial match on the holiday name", example = "day")
            @RequestParam(required = false) String name,

            @ParameterObject @PageableDefault(size = 20, sort = "date", direction = Sort.Direction.ASC) Pageable pageable) {

        HolidayQuery query = HolidayQuery.of(countryCode, year, from, to, name);
        Page<HolidayResponse> page = holidayService.list(query, pageable);
        return ResponseEntity.ok(PagedResponse.from(page));
    }

    @GetMapping("/{holidayId}")
    @Operation(summary = "Fetch a single holiday")
    public ResponseEntity<HolidayResponse> getHoliday(@PathVariable String countryCode,
                                                      @PathVariable Long holidayId) {
        return ResponseEntity.ok(holidayService.get(countryCode, holidayId));
    }

    @PostMapping
    @Operation(summary = "Add a holiday")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "The holiday was created"),
            @ApiResponse(responseCode = "409", description = "The country already has that holiday on that date", content = @Content)
    })
    public ResponseEntity<HolidayResponse> addHoliday(@PathVariable String countryCode,
                                                      @Valid @RequestBody HolidayRequest request,
                                                      UriComponentsBuilder uriBuilder) {
        HolidayResponse created = holidayService.create(countryCode, request);
        URI location = uriBuilder.path("/api/v1/countries/{countryCode}/holidays/{holidayId}")
                .buildAndExpand(countryCode, created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{holidayId}")
    @Operation(summary = "Update a holiday", description = "Replaces the name, date and description of an existing holiday.")
    public ResponseEntity<HolidayResponse> updateHoliday(@PathVariable String countryCode,
                                                         @PathVariable Long holidayId,
                                                         @Valid @RequestBody HolidayRequest request) {
        return ResponseEntity.ok(holidayService.update(countryCode, holidayId, request));
    }

    @DeleteMapping("/{holidayId}")
    @Operation(summary = "Delete a holiday")
    public ResponseEntity<Void> deleteHoliday(@PathVariable String countryCode,
                                              @PathVariable Long holidayId) {
        holidayService.delete(countryCode, holidayId);
        return ResponseEntity.noContent().build();
    }
}
