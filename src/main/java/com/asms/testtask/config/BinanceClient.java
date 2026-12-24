package com.asms.testtask.config;

import com.asms.testtask.dto.BinanceAvgPriceResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Slf4j
@Component
public class BinanceClient {

    private final RestClient restClient;

    public BinanceClient(
            @Value("${binance.api.base-url}") String baseUrl
    ) {
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .build();
    }

    public BinanceAvgPriceResponse getAvgPrice(String symbol) {
        log.debug("Sending request to API avgPrice endpoint for symbol={}", symbol);

        BinanceAvgPriceResponse body = restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/api/v3/avgPrice")
                        .queryParam("symbol", symbol)
                        .build())
                .retrieve()
                .body(BinanceAvgPriceResponse.class);

        log.debug("Received response from Binance for symbol={}: {}", symbol, body);
        return body;
    }
}
