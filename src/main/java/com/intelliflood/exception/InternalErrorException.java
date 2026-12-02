package com.intelliflood.exception;

import org.springframework.http.HttpStatus;

public class InternalErrorException extends AppException {
    public InternalErrorException(String message, Throwable cause) {
        super(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", message, cause);
    }
}
