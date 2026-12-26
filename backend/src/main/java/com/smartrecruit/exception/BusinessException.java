package com.smartrecruit.exception;

import org.springframework.http.HttpStatus;

// Erreur métier avec son code HTTP et un code d'erreur lisible par le frontend
public class BusinessException extends RuntimeException {

    private final HttpStatus status;
    private final String errorCode;

    public BusinessException(HttpStatus status, String errorCode, String message) {
        super(message);
        this.status = status;
        this.errorCode = errorCode;
    }

    public HttpStatus getStatus() { return status; }
    public String getErrorCode() { return errorCode; }
}
