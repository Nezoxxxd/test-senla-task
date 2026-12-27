package com.asms.testtask;

import com.asms.testtask.entity.CryptoRateNote;
import com.asms.testtask.repository.CryptoRateNoteRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = "spring.task.scheduling.enabled=false")
class CryptoRateControllerIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CryptoRateNoteRepository repository;

    @BeforeEach
    void setUp() {
        repository.deleteAll();

        List<CryptoRateNote> notes = List.of(
                CryptoRateNote.builder()
                        .symbol("BNBUSDT")
                        .price(new BigDecimal("100.00000000"))
                        .fetchedAt(Instant.parse("2026-12-27T10:00:00Z"))
                        .build(),
                CryptoRateNote.builder()
                        .symbol("BNBUSDT")
                        .price(new BigDecimal("110.00000000"))
                        .fetchedAt(Instant.parse("2026-12-27T11:00:00Z"))
                        .build(),
                CryptoRateNote.builder()
                        .symbol("BNBUSDT")
                        .price(new BigDecimal("120.00000000"))
                        .fetchedAt(Instant.parse("2026-12-27T12:00:00Z"))
                        .build()
        );
        repository.saveAll(notes);
    }

    @Test
    void getLatestPrice_ShouldReturnMostRecentRecordFromDb() throws Exception {
        mockMvc.perform(get("/api/v1/prices/latest"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.symbol").value("BNBUSDT"))
                .andExpect(jsonPath("$.price").value(120.0))
                .andExpect(jsonPath("$.fetchedAt").value("2026-12-27T12:00:00Z"));
    }

    @Test
    void getAveragePrice_ShouldCalculateAvgInPostgres() throws Exception {
        mockMvc.perform(get("/api/v1/prices/average")
                        .param("from", "2026-12-27T10:00:00Z")
                        .param("to", "2026-12-27T12:00:00Z"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.averagePrice").value(110.0));
    }

    @Test
    void getRates_ShouldReturnPagedRecordsFromDb() throws Exception {
        mockMvc.perform(get("/api/v1/prices")
                        .param("from", "2026-12-27T10:00:00Z")
                        .param("to", "2026-12-27T12:00:00Z")
                        .param("page", "0")
                        .param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].price").value(120.0));
    }

    @Test
    void getPriceTrend_ShouldCalculateUpwardTrendFromDb() throws Exception {
        mockMvc.perform(get("/api/v1/prices/trend")
                        .param("from", "2026-12-27T10:00:00Z")
                        .param("to", "2026-12-27T12:00:00Z"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.symbol").value("BNBUSDT"))
                .andExpect(jsonPath("$.trend").value("UPWARD"));
    }

    @Test
    void getAveragePrice_ShouldReturn400_WhenFromIsAfterTo() throws Exception {
        mockMvc.perform(get("/api/v1/prices/average")
                        .param("from", "2026-12-27T12:00:00Z")
                        .param("to", "2026-12-27T10:00:00Z"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getLatestPrice_ShouldReturn404_WhenSymbolNotFound() throws Exception {
        mockMvc.perform(get("/api/v1/prices/latest")
                        .param("symbol", "NONEXISTENT"))
                .andExpect(status().isNotFound());
    }
}
