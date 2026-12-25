package com.smartrecruit.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import org.springframework.http.HttpStatus;

import java.time.OffsetDateTime;
import java.util.Map;

// Format unique des erreurs renvoyées par l'API
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiError(
        OffsetDateTime timestamp,
        int status,
        String errorCode,
        String message,
        Map<String, String> details,
        String path
) {
    public static ApiError of(HttpStatus status, String code, String message, Map<String, String> details, String path) {
        return new ApiError(OffsetDateTime.now(), status.value(), code, message, details, path);
    }
}
