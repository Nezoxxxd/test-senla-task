package com.asms.testtask.scheduler;

import com.asms.testtask.config.BinanceClient;
import com.asms.testtask.dto.BinanceAvgPriceResponse;
import com.asms.testtask.entity.CryptoRateNote;
import com.asms.testtask.exception.BinanceRateLimitException;
import com.asms.testtask.repository.CryptoRateNoteRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Slf4j
@Component
@RequiredArgsConstructor
public class BinanceRateScheduler {

    private final BinanceClient binanceClient;
    private final CryptoRateNoteRepository repository;

    @Value("${binance.api.symbol}")
    private String symbol;

    private volatile Instant backoffUntil = Instant.EPOCH;

    @Scheduled(fixedDelayString = "${binance.api.poll-interval}")
    public void pollRate() {
        if (Instant.now().isBefore(backoffUntil)) {
            log.warn("Skipping Binance poll due to active rate-limit backoff until {}", backoffUntil);
            return;
        }

        String formattedSymbol = symbol.trim().toUpperCase();
        try {
            BinanceAvgPriceResponse response = binanceClient.getAvgPrice(formattedSymbol);

            if (response == null) {
                log.warn("Received empty response from Binance for symbol {}", formattedSymbol);
                return;
            }

            CryptoRateNote note = CryptoRateNote.builder()
                    .symbol(formattedSymbol)
                    .price(response.price())
                    .build();

            repository.save(note);
            log.info("Saved rate note for {}: {}", formattedSymbol, response.price());
        } catch (BinanceRateLimitException ex) {
            backoffUntil = Instant.now().plus(ex.getRetryAfter());
            log.warn("{}. Pause requests until {}", ex.getMessage(), backoffUntil);
        } catch (Exception ex) {
            log.error("Failed to fetch or save rate for symbol {}: {}", formattedSymbol, ex.getMessage());
        }
    }
}
