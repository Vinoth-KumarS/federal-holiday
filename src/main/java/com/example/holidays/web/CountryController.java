package com.example.holidays.web;

import com.example.holidays.service.CountryService;
import com.example.holidays.web.dto.CountryResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/countries")
@Tag(name = "Countries", description = "Countries for which holidays can be managed")
public class CountryController {

    private final CountryService countryService;

    public CountryController(CountryService countryService) {
        this.countryService = countryService;
    }

    @GetMapping
    @Operation(summary = "List supported countries",
            description = "Countries are stored as data, so this list grows without a code change.")
    public ResponseEntity<List<CountryResponse>> listCountries() {
        return ResponseEntity.ok(countryService.listCountries());
    }
}
