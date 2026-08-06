package com.example.holidays;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;


@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OpenApiSnapshotTest {

    private static final Path SNAPSHOT = Path.of("docs", "openapi.yaml");

    @Autowired
    private MockMvc mockMvc;

    @Test
    void writesTheSpecificationSnapshot() throws Exception {
        String specification = mockMvc.perform(get("/v3/api-docs.yaml"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(specification).contains("title: Federal Holidays API");

        Files.createDirectories(SNAPSHOT.getParent());
        Files.writeString(SNAPSHOT, specification, StandardCharsets.UTF_8);
    }
}
