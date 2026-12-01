package com.intelliflood.exception;

import org.springframework.http.HttpStatus;

public class RateLimitException extends AppException {
    public RateLimitException(String message) {
        super(HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMIT_EXCEEDED", message);
    }
}
