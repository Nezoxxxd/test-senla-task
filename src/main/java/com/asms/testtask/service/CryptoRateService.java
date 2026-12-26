package com.asms.testtask.service;

import com.asms.testtask.dto.AveragePriceResponse;
import com.asms.testtask.dto.RateResponse;
import com.asms.testtask.dto.RateTrendResponse;
import org.springframework.data.domain.Page;

import java.time.Instant;

public interface CryptoRateService {

    RateResponse getLatestRate(String symbol);

    AveragePriceResponse getAvgPriceInRange(String symbol, Instant from, Instant to);

    Page<RateResponse> getRateNotes(String symbol, Instant from, Instant to, int page, int size);

    RateTrendResponse getPriceTrend(String symbol, Instant from, Instant to);
}
