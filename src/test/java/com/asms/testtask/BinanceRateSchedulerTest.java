package com.asms.testtask;

import com.asms.testtask.config.BinanceClient;
import com.asms.testtask.dto.BinanceAvgPriceResponse;
import com.asms.testtask.entity.CryptoRateNote;
import com.asms.testtask.exception.BinanceRateLimitException;
import com.asms.testtask.repository.CryptoRateNoteRepository;
import com.asms.testtask.scheduler.BinanceRateScheduler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Duration;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BinanceRateSchedulerTest {

    @Mock
    private BinanceClient binanceClient;

    @Mock
    private CryptoRateNoteRepository repository;

    @InjectMocks
    private BinanceRateScheduler scheduler;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(scheduler, "symbol", "BNBUSDT");
    }

    @Test
    void pollRate_ShouldFetchAndSaveNormalizedRate_WhenResponseIsValid() {
        BinanceAvgPriceResponse response = new BinanceAvgPriceResponse(
                5,
                new BigDecimal("464.10053479"),
                1735300000000L
        );

        when(binanceClient.getAvgPrice("BNBUSDT")).thenReturn(response);

        scheduler.pollRate();

        ArgumentCaptor<CryptoRateNote> noteCaptor = ArgumentCaptor.forClass(CryptoRateNote.class);
        verify(repository).save(noteCaptor.capture());

        CryptoRateNote savedNote = noteCaptor.getValue();
        assertThat(savedNote.getSymbol()).isEqualTo("BNBUSDT");
        assertThat(savedNote.getPrice()).isEqualByComparingTo("464.10053479");
    }

    @Test
    void pollRate_ShouldPauseRequests_WhenRateLimitExceeded() {
        when(binanceClient.getAvgPrice("BNBUSDT"))
                .thenThrow(new BinanceRateLimitException("Rate limit exceeded", Duration.ofSeconds(60)));

        scheduler.pollRate();
        scheduler.pollRate();

        verify(binanceClient, times(1)).getAvgPrice("BNBUSDT");
        verifyNoMoreInteractions(binanceClient);
        verifyNoInteractions(repository);
    }

    @Test
    void pollRate_ShouldNotSaveAndNotCrash_WhenClientThrowsUnexpectedError() {
        when(binanceClient.getAvgPrice("BNBUSDT"))
                .thenThrow(new RuntimeException("Connection timed out"));

        scheduler.pollRate();

        verifyNoInteractions(repository);
    }
}
