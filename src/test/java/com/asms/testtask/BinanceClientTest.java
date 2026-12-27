package com.asms.testtask;

import com.asms.testtask.config.BinanceClient;
import com.asms.testtask.dto.BinanceAvgPriceResponse;
import com.asms.testtask.exception.BinanceRateLimitException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.time.Duration;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class BinanceClientTest {

    private BinanceClient binanceClient;
    private MockRestServiceServer mockServer;

    @BeforeEach
    void setUp() {
        binanceClient = new BinanceClient("https://api.binance.com");

        RestClient.Builder builder = RestClient.builder().baseUrl("https://api.binance.com");
        mockServer = MockRestServiceServer.bindTo(builder).build();
        ReflectionTestUtils.setField(binanceClient, "restClient", builder.build());
    }

    @Test
    void getAvgPrice_ShouldParseResponse_WhenBinanceReturns200() {
        String jsonResponse = """
                {
                  "mins": 5,
                  "price": "464.10053479",
                  "closeTime": 1735300000000
                }
                """;

        mockServer.expect(requestTo("https://api.binance.com/api/v3/avgPrice?symbol=BNBUSDT"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess(jsonResponse, MediaType.APPLICATION_JSON));

        BinanceAvgPriceResponse response = binanceClient.getAvgPrice("BNBUSDT");

        assertThat(response).isNotNull();
        assertThat(response.price()).isEqualTo("464.10053479");
        mockServer.verify();
    }

    @Test
    void getAvgPrice_ShouldThrowRateLimitExceptionWithRetryAfter_WhenBinanceReturns429() {
        HttpHeaders headers = new HttpHeaders();
        headers.add("Retry-After", "45");

        mockServer.expect(requestTo("https://api.binance.com/api/v3/avgPrice?symbol=BNBUSDT"))
                .andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS).headers(headers));

        assertThatThrownBy(() -> binanceClient.getAvgPrice("BNBUSDT"))
                .isInstanceOf(BinanceRateLimitException.class)
                .extracting(ex -> ((BinanceRateLimitException) ex).getRetryAfter())
                .isEqualTo(Duration.ofSeconds(45));

        mockServer.verify();
    }

    @Test
    void getAvgPrice_ShouldUseDefaultRetryAfter60s_WhenHeaderIsMissing() {
        mockServer.expect(requestTo("https://api.binance.com/api/v3/avgPrice?symbol=BNBUSDT"))
                .andRespond(withStatus(HttpStatus.I_AM_A_TEAPOT));

        assertThatThrownBy(() -> binanceClient.getAvgPrice("BNBUSDT"))
                .isInstanceOf(BinanceRateLimitException.class)
                .extracting(ex -> ((BinanceRateLimitException) ex).getRetryAfter())
                .isEqualTo(Duration.ofSeconds(60));

        mockServer.verify();
    }
}
