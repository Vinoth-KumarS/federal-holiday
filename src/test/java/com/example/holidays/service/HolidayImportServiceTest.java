package com.example.holidays.service;

import com.example.holidays.domain.Country;
import com.example.holidays.exception.FileParsingException;
import com.example.holidays.exception.InvalidRequestException;
import com.example.holidays.exception.ResourceNotFoundException;
import com.example.holidays.exception.UnsupportedFileFormatException;
import com.example.holidays.importer.CsvHolidayFileParser;
import com.example.holidays.importer.HolidayFileParserRegistry;
import com.example.holidays.importer.JsonHolidayFileParser;
import com.example.holidays.web.dto.HolidayRequest;
import com.example.holidays.web.dto.ImportResultResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

import static com.example.holidays.DomainFixtures.canada;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class HolidayImportServiceTest {

    @Mock
    private CountryService countryService;

    @Mock
    private HolidayService holidayService;

    private HolidayImportService importService;
    private Country canada;

    @BeforeEach
    void setUp() {
        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        Validator validator = factory.getValidator();
        HolidayFileParserRegistry registry = new HolidayFileParserRegistry(
                List.of(new CsvHolidayFileParser(), new JsonHolidayFileParser(new ObjectMapper())));

        importService = new HolidayImportService(registry, countryService, holidayService, validator);
        canada = canada();
        given(countryService.requireByCode("CA")).willReturn(canada);
    }

    private MultipartFile csv(String content) {
        return new MockMultipartFile("file", "holidays.csv", "text/csv", content.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void createsEveryRowOfAValidFile() {
        given(holidayService.upsert(eq(canada), any(HolidayRequest.class))).willReturn(true);

        ImportResultResponse result = importService.importFile("CA", csv("""
                name,date,description
                Canada Day,2025-07-01,Confederation
                Labour Day,2025-09-01,
                """));

        assertThat(result.countryCode()).isEqualTo("CA");
        assertThat(result.filename()).isEqualTo("holidays.csv");
        assertThat(result.totalRows()).isEqualTo(2);
        assertThat(result.created()).isEqualTo(2);
        assertThat(result.updated()).isZero();
        assertThat(result.failed()).isZero();
        assertThat(result.errors()).isEmpty();
        verify(holidayService).upsert(canada, new HolidayRequest("Canada Day", LocalDate.of(2025, 7, 1), "Confederation"));
    }

    @Test
    void countsRowsThatUpdatedAnExistingHolidaySeparately() {
        given(holidayService.upsert(eq(canada), any(HolidayRequest.class))).willReturn(false);

        ImportResultResponse result = importService.importFile("CA", csv("""
                name,date
                Canada Day,2025-07-01
                """));

        assertThat(result.created()).isZero();
        assertThat(result.updated()).isEqualTo(1);
    }

    @Test
    void reportsUnreadableRowsWithoutAbandoningTheFile() {
        given(holidayService.upsert(eq(canada), any(HolidayRequest.class))).willReturn(true);

        ImportResultResponse result = importService.importFile("CA", csv("""
                name,date
                Canada Day,not-a-date
                Labour Day,2025-09-01
                """));

        assertThat(result.totalRows()).isEqualTo(2);
        assertThat(result.created()).isEqualTo(1);
        assertThat(result.failed()).isEqualTo(1);
        assertThat(result.errors()).singleElement().satisfies(error -> {
            assertThat(error.row()).isEqualTo(1);
            assertThat(error.message()).contains("not a valid date");
        });
    }

    @Test
    void appliesTheSameValidationRulesAsTheRestEndpoints() {
        String tooLongName = "x".repeat(151);

        ImportResultResponse result = importService.importFile("CA", csv("""
                name,date
                %s,2025-07-01
                """.formatted(tooLongName)));

        assertThat(result.failed()).isEqualTo(1);
        assertThat(result.errors().get(0).message()).isEqualTo("name must not exceed 150 characters");
        verify(holidayService, never()).upsert(any(), any());
    }

    @Test
    void readsJsonUploadsThroughTheSamePath() {
        given(holidayService.upsert(eq(canada), any(HolidayRequest.class))).willReturn(true);
        MultipartFile file = new MockMultipartFile("file", "holidays.json", "application/json",
                "[{\"name\": \"Canada Day\", \"date\": \"2025-07-01\"}]".getBytes(StandardCharsets.UTF_8));

        ImportResultResponse result = importService.importFile("CA", file);

        assertThat(result.created()).isEqualTo(1);
        assertThat(result.filename()).isEqualTo("holidays.json");
    }

    @Test
    void rejectsAnEmptyUpload() {
        MultipartFile empty = new MockMultipartFile("file", "holidays.csv", "text/csv", new byte[0]);

        assertThatThrownBy(() -> importService.importFile("CA", empty))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessage("The uploaded file is empty");
    }

    @Test
    void rejectsAMissingUpload() {
        assertThatThrownBy(() -> importService.importFile("CA", null))
                .isInstanceOf(InvalidRequestException.class);
    }

    @Test
    void rejectsAnUnsupportedFileType() {
        MultipartFile file = new MockMultipartFile("file", "holidays.xlsx",
                "application/vnd.ms-excel", "irrelevant".getBytes(StandardCharsets.UTF_8));

        assertThatThrownBy(() -> importService.importFile("CA", file))
                .isInstanceOf(UnsupportedFileFormatException.class);
    }

    @Test
    void checksTheCountryBeforeReadingTheFile() {
        given(countryService.requireByCode("MX")).willThrow(ResourceNotFoundException.country("MX"));
        MultipartFile file = csv("name,date\nCanada Day,2025-07-01\n");

        assertThatThrownBy(() -> importService.importFile("MX", file))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(holidayService, never()).upsert(any(), any());
    }

    @Test
    void failsWhenTheUploadedFileCannotBeOpened() throws IOException {
        MultipartFile file = new MockMultipartFile("file", "holidays.csv", "text/csv", "content".getBytes()) {
            @Override
            public java.io.InputStream getInputStream() throws IOException {
                throw new IOException("stream closed");
            }
        };

        assertThatThrownBy(() -> importService.importFile("CA", file))
                .isInstanceOf(FileParsingException.class)
                .hasMessageContaining("could not be read");
    }
}
