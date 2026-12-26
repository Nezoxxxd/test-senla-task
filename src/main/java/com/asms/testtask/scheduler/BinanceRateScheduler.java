package com.asms.testtask.scheduler;

import com.asms.testtask.config.BinanceClient;
import com.asms.testtask.dto.BinanceAvgPriceResponse;
import com.asms.testtask.entity.CryptoRateNote;
import com.asms.testtask.repository.CryptoRateNoteRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class BinanceRateScheduler {

    private final BinanceClient binanceClient;
    private final CryptoRateNoteRepository repository;

    @Value("${binance.api.symbol}")
    private String symbol;

    @Scheduled(fixedDelayString = "${binance.api.poll-interval}")
    public void pollRate() {
        try {
            BinanceAvgPriceResponse response = binanceClient.getAvgPrice(symbol);

            if (response == null) {
                log.warn("Received empty response from Binance for symbol {}", symbol);
                return;
            }

            CryptoRateNote note = CryptoRateNote.builder()
                    .symbol(symbol.trim().toUpperCase())
                    .price(response.price())
                    .build();

            repository.save(note);
            log.info("Saved rate note for {}: {}", symbol, response.price());
        } catch (Exception ex) {
            log.error("Failed to fetch or save rate for symbol {}: {}", symbol, ex.getMessage());
        }
    }
}
