package org.example.http;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.Map;

/**
 * JSON error body.
 *
 * @param error       error code (VALIDATION, NOT_FOUND, PERSISTENCE, ...)
 * @param message     human-readable message
 * @param fieldErrors per-field errors, only for validation errors
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorResponse(String error, String message, Map<String, String> fieldErrors) {
    /**
     * Creates an error without field errors.
     *
     * @param error   code
     * @param message message
     * @return response body
     */
    public static ErrorResponse of(String error, String message) {
        return new ErrorResponse(error, message, null);
    }
}
