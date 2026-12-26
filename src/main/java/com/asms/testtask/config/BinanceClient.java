package com.asms.testtask.config;

import com.asms.testtask.dto.BinanceAvgPriceResponse;
import com.asms.testtask.exception.BinanceRateLimitException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.Duration;

@Slf4j
@Component
public class BinanceClient {

    private final RestClient restClient;

    public BinanceClient(
            @Value("${binance.api.base-url}") String baseUrl
    ) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(5));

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
                .onStatus(status -> status.value() == 429 ||
                        status.value() == 418, (req, res) -> {
                    String retryAfterHeader = res.getHeaders().getFirst("Retry-After");
                    long seconds = 60L;
                    if (retryAfterHeader != null) {
                        try {
                            seconds = Long.parseLong(retryAfterHeader.trim());
                        } catch (NumberFormatException ignored) {
                        }
                    }
                    throw new BinanceRateLimitException(
                            "Binance rate limit exceeded (HTTP %d). Retry after %d s".formatted(res.getStatusCode().value(), seconds),
                            Duration.ofSeconds(seconds)
                    );
                })
                .body(BinanceAvgPriceResponse.class);

        log.debug("Received response from Binance for symbol={}: {}", symbol, body);
        return body;
    }
}
