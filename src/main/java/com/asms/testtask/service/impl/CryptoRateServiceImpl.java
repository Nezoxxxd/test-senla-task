package com.asms.testtask.service.impl;

import com.asms.testtask.dto.AveragePriceResponse;
import com.asms.testtask.dto.PriceTrend;
import com.asms.testtask.dto.RateResponse;
import com.asms.testtask.dto.RateTrendResponse;
import com.asms.testtask.entity.CryptoRateNote;
import com.asms.testtask.exception.RateNotFoundException;
import com.asms.testtask.repository.CryptoRateNoteRepository;
import com.asms.testtask.service.CryptoRateService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Slf4j
@Service
@RequiredArgsConstructor
public class CryptoRateServiceImpl implements CryptoRateService {

    private final CryptoRateNoteRepository repository;

    @Transactional(readOnly = true)
    @Override
    public RateResponse getLatestRate(String symbol) {
        String formattedSymbol = formatSymbol(symbol);
        log.debug("Fetching latest rate for symbol={}", formattedSymbol);

        CryptoRateNote latestNote = repository.findFirstBySymbolOrderByFetchedAtDesc(formattedSymbol)
                .orElseThrow(
                        () -> new RateNotFoundException(
                                "No rate records founds for symbol: %s".formatted(formattedSymbol)
                        )
                );

        return new RateResponse(
                latestNote.getSymbol(),
                latestNote.getPrice(),
                latestNote.getFetchedAt()
        );
    }

    @Transactional(readOnly = true)
    @Override
    public AveragePriceResponse getAvgPriceInRange(String symbol, Instant from, Instant to) {
        validatePeriod(from, to);

        String formattedSymbol = formatSymbol(symbol);
        log.debug("Calculating average price for symbol={}, from={}, to={}", formattedSymbol, from, to);

        BigDecimal avgPrice = repository.findAveragePriceBySymbolAndPeriod(formattedSymbol, from, to)
                .orElseThrow(() -> new RateNotFoundException(
                        "No rate records found for symbol %s in period [%s, %s]".formatted(formattedSymbol, from, to)
                ));

        return new AveragePriceResponse(avgPrice);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<RateResponse> getRateNotes(String symbol, Instant from, Instant to, int page, int size) {
        validatePeriod(from, to);

        Pageable pageable = PageRequest.of(page, size);
        String formattedSymbol = formatSymbol(symbol);

        log.debug("Fetching paged rates in period [{}, {}], page={}", from, to, page);
        Page<CryptoRateNote> notes = repository.findAllBySymbolAndFetchedAtBetween(
                formattedSymbol, from, to, pageable
        );

        return notes.map(note ->
                new RateResponse(
                        note.getSymbol(),
                        note.getPrice(),
                        note.getFetchedAt()
                )
        );
    }

    @Transactional(readOnly = true)
    @Override
    public RateTrendResponse getPriceTrend(String symbol, Instant from, Instant to) {
        validatePeriod(from, to);

        String formattedSymbol = formatSymbol(symbol);
        log.debug("Calculating trend for symbol={}, from={}, to={}", formattedSymbol, from, to);

        CryptoRateNote firstNote = repository
                .findFirstBySymbolAndFetchedAtBetweenOrderByFetchedAtAsc(formattedSymbol, from, to)
                .orElseThrow(() -> new RateNotFoundException(
                        "No rate records found for symbol %s in period [%s, %s]".formatted(formattedSymbol, from, to)
                ));

        CryptoRateNote lastNote = repository
                .findFirstBySymbolAndFetchedAtBetweenOrderByFetchedAtDesc(formattedSymbol, from, to)
                .orElseThrow(() -> new RateNotFoundException(
                        "No rate records found for symbol %s in period [%s, %s]".formatted(formattedSymbol, from, to)
                ));

        PriceTrend trend = calculateTrend(firstNote.getPrice(), lastNote.getPrice());

        return new RateTrendResponse(
                formattedSymbol,
                LocalDateTime.ofInstant(from, ZoneOffset.UTC),
                LocalDateTime.ofInstant(to, ZoneOffset.UTC),
                trend
        );
    }

    private void validatePeriod(Instant from, Instant to) {
        if (from.isAfter(to)) {
            throw new IllegalArgumentException("'from' parameter must not be after 'to'");
        }
    }

    private String formatSymbol(String symbol) {
        return symbol.trim().toUpperCase();
    }

    private PriceTrend calculateTrend(BigDecimal firstPrice, BigDecimal lastPrice) {
        final BigDecimal TREND_THRESHOLD_PERCENT = new BigDecimal("0.5");

        if (firstPrice.compareTo(lastPrice) == 0) {
            return PriceTrend.FLAT;
        }

        BigDecimal changePercent = lastPrice.subtract(firstPrice)
                .divide(firstPrice, 6, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100));

        if (changePercent.compareTo(TREND_THRESHOLD_PERCENT) > 0) {
            return PriceTrend.UPWARD;
        }

        if (changePercent.compareTo(TREND_THRESHOLD_PERCENT.negate()) < 0) {
            return PriceTrend.DOWNWARD;
        }

        return PriceTrend.FLAT;
    }
}
