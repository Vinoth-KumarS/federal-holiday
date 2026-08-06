package com.example.holidays.web;

import com.example.holidays.exception.DuplicateHolidayException;
import com.example.holidays.exception.ResourceNotFoundException;
import com.example.holidays.service.HolidayQuery;
import com.example.holidays.service.HolidayService;
import com.example.holidays.web.dto.HolidayRequest;
import com.example.holidays.web.dto.HolidayResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(HolidayController.class)
class HolidayControllerTest {

    private static final LocalDate CANADA_DAY = LocalDate.of(2025, 7, 1);

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private HolidayService holidayService;

    private HolidayResponse canadaDay() {
        return new HolidayResponse(10L, "CA", "Canada", "Canada Day", CANADA_DAY,
                "Confederation", Instant.parse("2025-01-01T00:00:00Z"), Instant.parse("2025-01-01T00:00:00Z"));
    }

    @Test
    void listsHolidaysAsAPage() throws Exception {
        Pageable pageable = PageRequest.of(0, 20, Sort.by("date"));
        given(holidayService.list(any(HolidayQuery.class), any(Pageable.class)))
                .willReturn(new PageImpl<>(List.of(canadaDay()), pageable, 1));

        mockMvc.perform(get("/api/v1/countries/CA/holidays").param("year", "2025"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", Matchers.hasSize(1)))
                .andExpect(jsonPath("$.content[0].name").value("Canada Day"))
                .andExpect(jsonPath("$.content[0].date").value("2025-07-01"))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.last").value(true));
    }

    @Test
    void passesTheRequestedFiltersToTheService() throws Exception {
        given(holidayService.list(any(HolidayQuery.class), any(Pageable.class)))
                .willReturn(new PageImpl<>(List.of(), PageRequest.of(0, 20), 0));

        mockMvc.perform(get("/api/v1/countries/CA/holidays")
                        .param("from", "2025-01-01")
                        .param("to", "2025-06-30")
                        .param("name", "day"))
                .andExpect(status().isOk());

        ArgumentCaptor<HolidayQuery> captor = ArgumentCaptor.forClass(HolidayQuery.class);
        verify(holidayService).list(captor.capture(), any(Pageable.class));
        assertThat(captor.getValue().countryCode()).isEqualTo("CA");
        assertThat(captor.getValue().from()).isEqualTo(LocalDate.of(2025, 1, 1));
        assertThat(captor.getValue().to()).isEqualTo(LocalDate.of(2025, 6, 30));
        assertThat(captor.getValue().name()).isEqualTo("day");
    }

    @Test
    void appliesTheDefaultPageSizeAndSort() throws Exception {
        given(holidayService.list(any(HolidayQuery.class), any(Pageable.class)))
                .willReturn(new PageImpl<>(List.of(), PageRequest.of(0, 20), 0));

        mockMvc.perform(get("/api/v1/countries/CA/holidays")).andExpect(status().isOk());

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(holidayService).list(any(HolidayQuery.class), captor.capture());
        assertThat(captor.getValue().getPageSize()).isEqualTo(20);
        assertThat(captor.getValue().getSort()).isEqualTo(Sort.by(Sort.Direction.ASC, "date"));
    }

    @Test
    void rejectsAYearCombinedWithARange() throws Exception {
        mockMvc.perform(get("/api/v1/countries/CA/holidays")
                        .param("year", "2025")
                        .param("from", "2025-01-01"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Invalid request"))
                .andExpect(jsonPath("$.detail", Matchers.containsString("not both")));
    }

    @Test
    void rejectsAMalformedDateFilter() throws Exception {
        mockMvc.perform(get("/api/v1/countries/CA/holidays").param("from", "01-01-2025"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail", Matchers.containsString("from")));
    }

    @Test
    void returnsNotFoundForAnUnknownCountry() throws Exception {
        given(holidayService.list(any(HolidayQuery.class), any(Pageable.class)))
                .willThrow(ResourceNotFoundException.country("MX"));

        mockMvc.perform(get("/api/v1/countries/MX/holidays"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Resource not found"))
                .andExpect(jsonPath("$.detail").value("Country 'MX' is not supported"));
    }

    @Test
    void fetchesASingleHoliday() throws Exception {
        given(holidayService.get("CA", 10L)).willReturn(canadaDay());

        mockMvc.perform(get("/api/v1/countries/CA/holidays/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.countryName").value("Canada"));
    }

    @Test
    void addsAHolidayAndReturnsItsLocation() throws Exception {
        given(holidayService.create(eq("CA"), any(HolidayRequest.class))).willReturn(canadaDay());

        mockMvc.perform(post("/api/v1/countries/CA/holidays")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new HolidayRequest("Canada Day", CANADA_DAY, "Confederation"))))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", Matchers.endsWith("/api/v1/countries/CA/holidays/10")))
                .andExpect(jsonPath("$.id").value(10));
    }

    @Test
    void rejectsAHolidayWithoutANameOrDate() throws Exception {
        mockMvc.perform(post("/api/v1/countries/CA/holidays")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Validation failed"))
                .andExpect(jsonPath("$.errors.name").value("name is required"))
                .andExpect(jsonPath("$.errors.date").value("date is required"));
    }

    @Test
    void rejectsADuplicateHoliday() throws Exception {
        given(holidayService.create(eq("CA"), any(HolidayRequest.class)))
                .willThrow(new DuplicateHolidayException("CA", "Canada Day", CANADA_DAY));

        mockMvc.perform(post("/api/v1/countries/CA/holidays")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new HolidayRequest("Canada Day", CANADA_DAY, null))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Duplicate holiday"));
    }

    @Test
    void updatesAHoliday() throws Exception {
        given(holidayService.update(eq("CA"), eq(10L), any(HolidayRequest.class))).willReturn(canadaDay());

        mockMvc.perform(put("/api/v1/countries/CA/holidays/10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new HolidayRequest("Canada Day", CANADA_DAY, "Confederation"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Canada Day"));
    }

    @Test
    void deletesAHoliday() throws Exception {
        mockMvc.perform(delete("/api/v1/countries/CA/holidays/10"))
                .andExpect(status().isNoContent());

        verify(holidayService).delete("CA", 10L);
    }

    @Test
    void reportsAnUnexpectedFailureAsAServerError() throws Exception {
        doThrow(new IllegalStateException("boom")).when(holidayService).delete("CA", 10L);

        mockMvc.perform(delete("/api/v1/countries/CA/holidays/10"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.title").value("Internal server error"));
    }
}
