package com.asms.testtask.controller;

import com.asms.testtask.dto.AveragePriceResponse;
import com.asms.testtask.dto.RateResponse;
import com.asms.testtask.dto.RateTrendResponse;
import com.asms.testtask.service.CryptoRateService;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

@Slf4j
@Validated
@RestController
@RequestMapping("/api/v1/prices")
@RequiredArgsConstructor
public class CryptoRateController {

    private final CryptoRateService cryptoRateService;

    @GetMapping("/latest")
    public RateResponse getLatestRateNote(
            @RequestParam(defaultValue = "BNBUSDT")
            @NotBlank(message = "Symbol must not be blank") String symbol
    ) {
        log.info("GET /api/v1/prices/latest called with symbol={}", symbol);
        return cryptoRateService.getLatestRate(symbol);
    }

    @GetMapping("/average")
    public AveragePriceResponse getAvgPriceInRange(
            @RequestParam(defaultValue = "BNBUSDT")
            @NotBlank(message = "Symbol must not be blank") String symbol,

            @RequestParam
            @PastOrPresent(message = "'from' date must not be in the future") Instant from,

            @RequestParam
            @NotNull(message = "'to' date is required") Instant to
    ) {
        log.info("GET /api/v1/prices/average called with symbol={}, from={}, to={}", symbol, from, to);
        return cryptoRateService.getAvgPriceInRange(symbol, from, to);
    }

    @GetMapping
    public Page<RateResponse> getRates(
            @RequestParam(defaultValue = "BNBUSDT")
            @NotBlank(message = "Symbol must not be blank") String symbol,

            @RequestParam
            @PastOrPresent(message = "'from' date must not be in the future") Instant from,

            @RequestParam
            @NotNull(message = "'to' date is required") Instant to,

            @RequestParam(defaultValue = "0")
            @Min(value = 0, message = "'page' must be greater than or equal to 0") int page,

            @RequestParam(defaultValue = "20")
            @Min(value = 1, message = "'size' must be at least 1")
            @Max(value = 50, message = "'size' must not exceed 50") int size
    ) {
        log.info("GET /api/v1/prices called with symbol={}, from={}, to={}, page={}, size={}",
                symbol, from, to, page, size);
        return cryptoRateService.getRateNotes(symbol, from, to, page, size);
    }

    @GetMapping("/trend")
    public RateTrendResponse getRateTrend(
            @RequestParam(defaultValue = "BNBUSDT")
            @NotBlank(message = "Symbol must not be blank") String symbol,

            @RequestParam
            @PastOrPresent(message = "'from' date must not be in the future") Instant from,

            @RequestParam
            @NotNull(message = "'to' date is required") Instant to
    ) {
        log.info("GET /api/v1/prices/trend called with symbol={}, from={}, to={}", symbol, from, to);
        return cryptoRateService.getPriceTrend(symbol, from, to);
    }
}
