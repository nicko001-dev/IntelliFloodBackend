package com.intelliflood.exception;

import org.springframework.http.HttpStatus;

public class UnprocessableException extends AppException {
    public UnprocessableException(String message) {
        super(HttpStatus.UNPROCESSABLE_ENTITY, "UNPROCESSABLE_ENTITY", message);
    }
}
