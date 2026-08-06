package com.example.holidays;

import com.example.holidays.web.dto.HolidayRequest;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;


@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class HolidayApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String json(String name, LocalDate date, String description) throws Exception {
        return objectMapper.writeValueAsString(new HolidayRequest(name, date, description));
    }

    private long addHoliday(String countryCode, String name, LocalDate date) throws Exception {
        String body = mockMvc.perform(post("/api/v1/countries/{code}/holidays", countryCode)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(name, date, null)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        return objectMapper.readTree(body).get("id").asLong();
    }

    private MockMultipartFile csv(String content) {
        return new MockMultipartFile("file", "holidays.csv", "text/csv", content.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void migrationsSeedTheSupportedCountries() throws Exception {
        mockMvc.perform(get("/api/v1/countries"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].code", Matchers.containsInAnyOrder("CA", "US")));
    }

    @Test
    void addsAHolidayAndReadsItBack() throws Exception {
        long id = addHoliday("CA", "Canada Day", LocalDate.of(2025, 7, 1));

        mockMvc.perform(get("/api/v1/countries/CA/holidays/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Canada Day"))
                .andExpect(jsonPath("$.countryCode").value("CA"))
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.updatedAt").isNotEmpty());
    }

    @Test
    void acceptsALowercaseCountryCode() throws Exception {
        addHoliday("ca", "Canada Day", LocalDate.of(2025, 7, 1));

        mockMvc.perform(get("/api/v1/countries/ca/holidays"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void refusesTheSameHolidayTwice() throws Exception {
        addHoliday("CA", "Canada Day", LocalDate.of(2025, 7, 1));

        mockMvc.perform(post("/api/v1/countries/CA/holidays")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("Canada Day", LocalDate.of(2025, 7, 1), null)))
                .andExpect(status().isConflict());
    }

    @Test
    void keepsCountriesIsolatedFromEachOther() throws Exception {
        long canadian = addHoliday("CA", "Canada Day", LocalDate.of(2025, 7, 1));
        addHoliday("US", "Independence Day", LocalDate.of(2025, 7, 4));

        mockMvc.perform(get("/api/v1/countries/US/holidays"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].name").value("Independence Day"));

        mockMvc.perform(get("/api/v1/countries/US/holidays/{id}", canadian))
                .andExpect(status().isNotFound());
    }

    @Test
    void updatesAHoliday() throws Exception {
        long id = addHoliday("CA", "Canada Day", LocalDate.of(2025, 7, 1));

        mockMvc.perform(put("/api/v1/countries/CA/holidays/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("Canada Day (observed)", LocalDate.of(2025, 7, 2), "Moved to the Wednesday")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Canada Day (observed)"))
                .andExpect(jsonPath("$.date").value("2025-07-02"))
                .andExpect(jsonPath("$.description").value("Moved to the Wednesday"));
    }

    @Test
    void reportsTheUpdateTimestampOnTheResponseThatChangedIt() throws Exception {
        long id = addHoliday("CA", "Canada Day", LocalDate.of(2025, 7, 1));

        String body = mockMvc.perform(put("/api/v1/countries/CA/holidays/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("Canada Day", LocalDate.of(2025, 7, 1), "Revised")))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        JsonNode updated = objectMapper.readTree(body);
        assertThat(Instant.parse(updated.get("updatedAt").asText()))
                .isAfter(Instant.parse(updated.get("createdAt").asText()));
    }

    @Test
    void deletesAHoliday() throws Exception {
        long id = addHoliday("CA", "Canada Day", LocalDate.of(2025, 7, 1));

        mockMvc.perform(delete("/api/v1/countries/CA/holidays/{id}", id)).andExpect(status().isNoContent());
        mockMvc.perform(get("/api/v1/countries/CA/holidays/{id}", id)).andExpect(status().isNotFound());
    }

    @Test
    void filtersByYear() throws Exception {
        addHoliday("CA", "Canada Day", LocalDate.of(2025, 7, 1));
        addHoliday("CA", "Canada Day", LocalDate.of(2026, 7, 1));

        mockMvc.perform(get("/api/v1/countries/CA/holidays").param("year", "2026"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].date").value("2026-07-01"));
    }

    @Test
    void filtersByDateRangeAndName() throws Exception {
        addHoliday("CA", "New Year's Day", LocalDate.of(2025, 1, 1));
        addHoliday("CA", "Canada Day", LocalDate.of(2025, 7, 1));
        addHoliday("CA", "Labour Day", LocalDate.of(2025, 9, 1));

        mockMvc.perform(get("/api/v1/countries/CA/holidays")
                        .param("from", "2025-06-01")
                        .param("to", "2025-12-31"))
                .andExpect(jsonPath("$.totalElements").value(2));

        mockMvc.perform(get("/api/v1/countries/CA/holidays").param("name", "DAY"))
                .andExpect(jsonPath("$.totalElements").value(3));

        mockMvc.perform(get("/api/v1/countries/CA/holidays").param("name", "labour"))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void sortsByDateAndPagesResults() throws Exception {
        addHoliday("CA", "Labour Day", LocalDate.of(2025, 9, 1));
        addHoliday("CA", "New Year's Day", LocalDate.of(2025, 1, 1));
        addHoliday("CA", "Canada Day", LocalDate.of(2025, 7, 1));

        mockMvc.perform(get("/api/v1/countries/CA/holidays").param("size", "2"))
                .andExpect(jsonPath("$.content[0].name").value("New Year's Day"))
                .andExpect(jsonPath("$.content[1].name").value("Canada Day"))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.last").value(false));

        mockMvc.perform(get("/api/v1/countries/CA/holidays").param("size", "2").param("page", "1"))
                .andExpect(jsonPath("$.content[0].name").value("Labour Day"))
                .andExpect(jsonPath("$.last").value(true));
    }

    @Test
    void rejectsAnUnsupportedCountry() throws Exception {
        mockMvc.perform(get("/api/v1/countries/MX/holidays"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Country 'MX' is not supported"));
    }

    @Test
    void uploadsAFileAndThenUpdatesTheSameHolidaysOnReupload() throws Exception {
        mockMvc.perform(multipart("/api/v1/countries/CA/holidays/upload").file(csv("""
                        name,date,description
                        New Year's Day,2025-01-01,
                        Canada Day,2025-07-01,Confederation
                        Labour Day,2025-09-01,
                        """)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalRows").value(3))
                .andExpect(jsonPath("$.created").value(3))
                .andExpect(jsonPath("$.failed").value(0));

        mockMvc.perform(multipart("/api/v1/countries/CA/holidays/upload").file(csv("""
                        name,date,description
                        Canada Day,2025-07-01,Anniversary of Confederation
                        """)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.created").value(0))
                .andExpect(jsonPath("$.updated").value(1));

        mockMvc.perform(get("/api/v1/countries/CA/holidays").param("name", "Canada Day"))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].description").value("Anniversary of Confederation"));
    }

    @Test
    void appliesTheGoodRowsOfAPartiallyInvalidUpload() throws Exception {
        mockMvc.perform(multipart("/api/v1/countries/US/holidays/upload").file(csv("""
                        name,date
                        Independence Day,2025-07-04
                        Thanksgiving,the fourth Thursday
                        ,2025-12-25
                        """)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.created").value(1))
                .andExpect(jsonPath("$.failed").value(2))
                .andExpect(jsonPath("$.errors[0].row").value(2))
                .andExpect(jsonPath("$.errors[1].row").value(3));

        mockMvc.perform(get("/api/v1/countries/US/holidays"))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void uploadsAJsonFile() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "holidays.json", "application/json", """
                [
                  {"name": "Independence Day", "date": "2025-07-04", "description": "Fireworks"},
                  {"name": "Veterans Day", "date": "2025-11-11"}
                ]
                """.getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(multipart("/api/v1/countries/US/holidays/upload").file(file))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.created").value(2));
    }

    @Test
    void refusesAFileFormatWithoutAParser() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "holidays.xlsx",
                "application/vnd.ms-excel", "irrelevant".getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(multipart("/api/v1/countries/CA/holidays/upload").file(file))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.detail", Matchers.containsString("csv, json")));
    }

    @Test
    void publishesTheOpenApiSpecification() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("Federal Holidays API"))
                .andExpect(jsonPath("$.paths['/api/v1/countries/{countryCode}/holidays']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/countries/{countryCode}/holidays/upload']").exists());
    }
}
