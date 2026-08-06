package com.example.holidays.web;

import com.example.holidays.importer.HolidayFileParserRegistry;
import com.example.holidays.service.HolidayImportService;
import com.example.holidays.web.dto.ImportResultResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/v1/countries/{countryCode}/holidays")
@Tag(name = "Holiday uploads", description = "Bulk load holidays from a file")
public class HolidayImportController {

    private final HolidayImportService holidayImportService;
    private final HolidayFileParserRegistry parserRegistry;

    public HolidayImportController(HolidayImportService holidayImportService,
                                   HolidayFileParserRegistry parserRegistry) {
        this.holidayImportService = holidayImportService;
        this.parserRegistry = parserRegistry;
    }

    @PostMapping(path = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload a file of holidays",
            description = "Each row is applied independently: a holiday that already exists for the "
                    + "country on that date is updated, otherwise it is created. Rows that cannot be "
                    + "applied are listed in the response instead of failing the whole upload.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "The file was processed, see the per row outcome"),
            @ApiResponse(responseCode = "400", description = "The file is empty or structurally invalid", content = @Content),
            @ApiResponse(responseCode = "404", description = "Unknown country", content = @Content),
            @ApiResponse(responseCode = "415", description = "No parser supports the uploaded file type", content = @Content)
    })
    public ResponseEntity<ImportResultResponse> uploadHolidays(
            @Parameter(description = "ISO 3166-1 alpha-2 country code", example = "US")
            @PathVariable String countryCode,

            @Parameter(description = "A .csv or .json file of holidays")
            @RequestParam("file") MultipartFile file) {

        return ResponseEntity.ok(holidayImportService.importFile(countryCode, file));
    }

    @GetMapping("/upload/formats")
    @Operation(summary = "List the file formats accepted by the upload endpoint")
    public ResponseEntity<List<String>> supportedFormats() {
        return ResponseEntity.ok(parserRegistry.supportedFormats());
    }
}
