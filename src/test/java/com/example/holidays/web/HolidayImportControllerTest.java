package com.example.holidays.web;

import com.example.holidays.exception.FileParsingException;
import com.example.holidays.exception.InvalidRequestException;
import com.example.holidays.exception.ResourceNotFoundException;
import com.example.holidays.exception.UnsupportedFileFormatException;
import com.example.holidays.importer.HolidayFileParserRegistry;
import com.example.holidays.service.HolidayImportService;
import com.example.holidays.web.dto.ImportResultResponse;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(HolidayImportController.class)
class HolidayImportControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private HolidayImportService holidayImportService;

    @MockBean
    private HolidayFileParserRegistry parserRegistry;

    private MockMultipartFile file() {
        return new MockMultipartFile("file", "holidays.csv", "text/csv",
                "name,date\nCanada Day,2025-07-01\n".getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void reportsThePerRowOutcomeOfAnUpload() throws Exception {
        given(holidayImportService.importFile(eq("CA"), any())).willReturn(new ImportResultResponse(
                "CA", "holidays.csv", 3, 2, 0, 1,
                List.of(new ImportResultResponse.ImportError(3, "date is required"))));

        mockMvc.perform(multipart("/api/v1/countries/CA/holidays/upload").file(file()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.countryCode").value("CA"))
                .andExpect(jsonPath("$.totalRows").value(3))
                .andExpect(jsonPath("$.created").value(2))
                .andExpect(jsonPath("$.updated").value(0))
                .andExpect(jsonPath("$.failed").value(1))
                .andExpect(jsonPath("$.errors", Matchers.hasSize(1)))
                .andExpect(jsonPath("$.errors[0].row").value(3))
                .andExpect(jsonPath("$.errors[0].message").value("date is required"));
    }

    @Test
    void rejectsAnEmptyUpload() throws Exception {
        given(holidayImportService.importFile(eq("CA"), any()))
                .willThrow(new InvalidRequestException("The uploaded file is empty"));

        mockMvc.perform(multipart("/api/v1/countries/CA/holidays/upload").file(file()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("The uploaded file is empty"));
    }

    @Test
    void rejectsAStructurallyInvalidFile() throws Exception {
        given(holidayImportService.importFile(eq("CA"), any()))
                .willThrow(new FileParsingException("The CSV file is empty"));

        mockMvc.perform(multipart("/api/v1/countries/CA/holidays/upload").file(file()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Invalid request"));
    }

    @Test
    void rejectsAnUnsupportedFileFormat() throws Exception {
        given(holidayImportService.importFile(eq("CA"), any()))
                .willThrow(new UnsupportedFileFormatException("holidays.xlsx", List.of("csv", "json")));

        mockMvc.perform(multipart("/api/v1/countries/CA/holidays/upload").file(file()))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.title").value("Unsupported file format"));
    }

    @Test
    void returnsNotFoundForAnUnknownCountry() throws Exception {
        given(holidayImportService.importFile(eq("MX"), any()))
                .willThrow(ResourceNotFoundException.country("MX"));

        mockMvc.perform(multipart("/api/v1/countries/MX/holidays/upload").file(file()))
                .andExpect(status().isNotFound());
    }

    @Test
    void rejectsAnUploadWithoutAFilePart() throws Exception {
        mockMvc.perform(multipart("/api/v1/countries/CA/holidays/upload"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void listsTheAcceptedFileFormats() throws Exception {
        given(parserRegistry.supportedFormats()).willReturn(List.of("csv", "json"));

        mockMvc.perform(get("/api/v1/countries/CA/holidays/upload/formats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", Matchers.contains("csv", "json")));
    }
}
