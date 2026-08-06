package com.example.holidays.service;

import com.example.holidays.domain.Country;
import com.example.holidays.exception.FileParsingException;
import com.example.holidays.exception.InvalidRequestException;
import com.example.holidays.importer.HolidayFileParser;
import com.example.holidays.importer.HolidayFileParserRegistry;
import com.example.holidays.importer.HolidayImportRow;
import com.example.holidays.web.dto.HolidayRequest;
import com.example.holidays.web.dto.ImportResultResponse;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;


@Service
public class HolidayImportService {

    private final HolidayFileParserRegistry parserRegistry;
    private final CountryService countryService;
    private final HolidayService holidayService;
    private final Validator validator;

    public HolidayImportService(HolidayFileParserRegistry parserRegistry,
                                CountryService countryService,
                                HolidayService holidayService,
                                Validator validator) {
        this.parserRegistry = parserRegistry;
        this.countryService = countryService;
        this.holidayService = holidayService;
        this.validator = validator;
    }

    @Transactional
    public ImportResultResponse importFile(String countryCode, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new InvalidRequestException("The uploaded file is empty");
        }

        Country country = countryService.requireByCode(countryCode);
        HolidayFileParser parser = parserRegistry.resolve(file.getOriginalFilename(), file.getContentType());
        List<HolidayImportRow> rows = parse(parser, file);

        List<ImportResultResponse.ImportError> errors = new ArrayList<>();
        int created = 0;
        int updated = 0;

        for (HolidayImportRow row : rows) {
            if (!row.isValid()) {
                errors.add(new ImportResultResponse.ImportError(row.rowNumber(), row.error()));
                continue;
            }

            String violations = validate(row.holiday());
            if (violations != null) {
                errors.add(new ImportResultResponse.ImportError(row.rowNumber(), violations));
                continue;
            }

            if (holidayService.upsert(country, row.holiday())) {
                created++;
            } else {
                updated++;
            }
        }

        return new ImportResultResponse(country.getCode(), file.getOriginalFilename(),
                rows.size(), created, updated, errors.size(), errors);
    }

    private List<HolidayImportRow> parse(HolidayFileParser parser, MultipartFile file) {
        try (InputStream inputStream = file.getInputStream()) {
            return parser.parse(inputStream);
        } catch (IOException e) {
            throw new FileParsingException("The uploaded file could not be read: " + e.getMessage(), e);
        }
    }

    private String validate(HolidayRequest request) {
        Set<ConstraintViolation<HolidayRequest>> violations = validator.validate(request);
        if (violations.isEmpty()) {
            return null;
        }
        return violations.stream()
                .map(ConstraintViolation::getMessage)
                .sorted()
                .collect(Collectors.joining("; "));
    }
}
