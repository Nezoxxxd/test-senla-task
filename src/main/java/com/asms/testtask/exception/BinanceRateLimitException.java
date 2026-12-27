package com.asms.testtask.exception;

import lombok.Getter;

import java.time.Duration;

@Getter
public class BinanceRateLimitException extends RuntimeException {
    private final Duration retryAfter;

    public BinanceRateLimitException(String message, Duration retryAfter) {
        super(message);
        this.retryAfter = retryAfter;
    }
}
