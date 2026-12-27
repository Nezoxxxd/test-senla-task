package com.asms.testtask.service;

import com.asms.testtask.dto.AveragePriceResponse;
import com.asms.testtask.dto.PriceTrend;
import com.asms.testtask.dto.RateResponse;
import com.asms.testtask.dto.RateTrendResponse;
import com.asms.testtask.entity.CryptoRateNote;
import com.asms.testtask.exception.RateNotFoundException;
import com.asms.testtask.repository.CryptoRateNoteRepository;
import com.asms.testtask.service.impl.CryptoRateServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CryptoRateServiceTest {

    @Mock
    private CryptoRateNoteRepository repository;

    @InjectMocks
    private CryptoRateServiceImpl service;

    // 1. LatestRate method tests

    @Test
    void getLatestRate_ShouldReturnNormalizedResponse_WhenRecordExists() {
        Instant now = Instant.now();
        CryptoRateNote rateNote = CryptoRateNote.builder()
                .id(UUID.randomUUID())
                .symbol("BNBUSDT")
                .price(new BigDecimal("471.35611097"))
                .fetchedAt(now)
                .build();

        when(repository.findFirstBySymbolOrderByFetchedAtDesc("BNBUSDT"))
                .thenReturn(Optional.of(rateNote));

        RateResponse response = service.getLatestRate("bnbusdt");

        assertThat(response.symbol()).isEqualTo("BNBUSDT");
        assertThat(response.price()).isEqualByComparingTo("471.35611097");
        assertThat(response.fetchedAt()).isEqualTo(now);
    }

    @Test
    void getLatestRate_ShouldThrowNotFound_WhenNoRecordsExists() {
        when(repository.findFirstBySymbolOrderByFetchedAtDesc("UNKNOWN"))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getLatestRate("unknown"))
                .isInstanceOf(RateNotFoundException.class)
                .hasMessageContaining("UNKNOWN");
    }

    // 2. AveragePrice method tests

    @Test
    void getAveragePrice_ShouldReturnAverage_WhenRecordsExist() {
        Instant from = Instant.parse("2026-12-27T10:00:00Z");
        Instant to = Instant.parse("2026-12-27T12:00:00Z");
        when(repository.findAveragePriceBySymbolAndPeriod("BNBUSDT", from, to))
                .thenReturn(Optional.of(new BigDecimal("464.10053479")));

        AveragePriceResponse avgPriceResponse = service.getAvgPriceInRange("BNBUSDT", from, to);

        assertThat(avgPriceResponse.averagePrice()).isEqualByComparingTo("464.10053479");
    }

    @Test
    void getAveragePrice_ShouldThrowIllegalArgument_WhenFromIsAfterTo() {
        Instant from = Instant.parse("2026-12-27T12:00:00Z");
        Instant to = Instant.parse("2026-12-27T10:00:00Z");

        assertThatThrownBy(() -> service.getAvgPriceInRange("BNBUSDT", from, to))
                .isInstanceOf(IllegalArgumentException.class);

        verifyNoInteractions(repository);
    }

    @Test
    void getAveragePrice_ShouldThrowNotFound_WhenNoRecordsExistInRange() {
        Instant from = Instant.parse("2026-12-27T10:00:00Z");
        Instant to = Instant.parse("2026-12-27T12:00:00Z");

        when(repository.findAveragePriceBySymbolAndPeriod("BNBUSDT", from, to))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getAvgPriceInRange("BNBUSDT", from, to))
                .isInstanceOf(RateNotFoundException.class)
                .hasMessageContaining("BNBUSDT");
    }

    // 3. RatesNotes

    @Test
    void getRateNotes_ShouldMapPageToDto() {
        Instant from = Instant.parse("2026-12-27T10:00:00Z");
        Instant to = Instant.parse("2026-12-27T12:00:00Z");
        CryptoRateNote note = CryptoRateNote.builder()
                .symbol("BNBUSDT")
                .price(new BigDecimal("470.00903887"))
                .fetchedAt(from)
                .build();

        Page<CryptoRateNote> entityPage = new PageImpl<>(List.of(note), PageRequest.of(0, 20), 1);
        when(repository.findAllBySymbolAndFetchedAtBetween(eq("BNBUSDT"), eq(from), eq(to), any(Pageable.class)))
                .thenReturn(entityPage);

        Page<RateResponse> result = service.getRateNotes("BNBUSDT", from, to, 0, 20);

        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result.getContent().getFirst().price()).isEqualByComparingTo("470.00903887");

    }

    // 4. PriceTrend

    @Test
    void getPriceTrend_ShouldReturnUpward_WhenPriceIncreasedAboveThreshold() {
        Instant from = Instant.parse("2026-12-27T10:00:00Z");
        Instant to = Instant.parse("2026-12-27T12:00:00Z");

        mockFirstAndLastPrice("BNBUSDT", from, to, "100.00", "102.00");

        RateTrendResponse trendResponse = service.getPriceTrend("BNBUSDT", from, to);

        assertThat(trendResponse.trend()).isEqualTo(PriceTrend.UPWARD);
        assertThat(trendResponse.startDate()).isEqualTo(LocalDateTime.of(2026, 12, 27, 10, 0));
        assertThat(trendResponse.endDate()).isEqualTo(LocalDateTime.of(2026, 12, 27, 12, 0));
    }

    @Test
    void getPriceTrend_ShouldReturnDownward_WhenPriceDroppedBelowThreshold() {
        Instant from = Instant.parse("2026-12-27T10:00:00Z");
        Instant to = Instant.parse("2026-12-27T12:00:00Z");

        mockFirstAndLastPrice("BNBUSDT", from, to, "100.00", "98.00");

        RateTrendResponse trendResponse = service.getPriceTrend("BNBUSDT", from, to);

        assertThat(trendResponse.trend()).isEqualTo(PriceTrend.DOWNWARD);
    }

    @Test
    void getPriceTrend_ShouldReturnFlat_WhenChangeIsWithinThreshold() {
        Instant from = Instant.parse("2026-12-27T10:00:00Z");
        Instant to = Instant.parse("2026-12-27T12:00:00Z");

        mockFirstAndLastPrice("BNBUSDT", from, to, "100.00", "100.20");

        RateTrendResponse trendResponse = service.getPriceTrend("BNBUSDT", from, to);

        assertThat(trendResponse.trend()).isEqualTo(PriceTrend.FLAT);
    }

    @Test
    void getPriceTrend_ShouldThrowNotFound_WhenNoRecordsExistInRange() {
        Instant from = Instant.parse("2026-12-27T10:00:00Z");
        Instant to = Instant.parse("2026-12-27T12:00:00Z");

        when(repository.findFirstBySymbolAndFetchedAtBetweenOrderByFetchedAtAsc("BNBUSDT", from, to))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getPriceTrend("BNBUSDT", from, to))
                .isInstanceOf(RateNotFoundException.class)
                .hasMessageContaining("BNBUSDT");

        verify(repository, never())
                .findFirstBySymbolAndFetchedAtBetweenOrderByFetchedAtDesc(any(), any(), any());
    }

    private void mockFirstAndLastPrice(String symbol, Instant from, Instant to, String first, String last) {
        CryptoRateNote firstNote = CryptoRateNote.builder()
                .symbol(symbol)
                .price(new BigDecimal(first))
                .fetchedAt(from)
                .build();

        CryptoRateNote lastNote = CryptoRateNote.builder()
                .symbol(symbol)
                .price(new BigDecimal(last))
                .fetchedAt(to)
                .build();

        when(repository.findFirstBySymbolAndFetchedAtBetweenOrderByFetchedAtAsc(symbol, from, to))
                .thenReturn(Optional.of(firstNote));
        when(repository.findFirstBySymbolAndFetchedAtBetweenOrderByFetchedAtDesc(symbol, from, to))
                .thenReturn(Optional.of(lastNote));
    }
}
