package com.secureid.dto;

import java.time.Instant;
import java.util.List;

/** Every error response has this shape. fieldErrors is empty unless input validation failed. */
public record ApiError(
        Instant timestamp,
        int status,
        String error,
        String message,
        String path,
        List<FieldError> fieldErrors) {

    public record FieldError(String field, String message) {
    }
}
