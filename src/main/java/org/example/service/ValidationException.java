package org.example.service;

import java.util.Map;

/** Thrown when a request fails validation. */
public class ValidationException extends RuntimeException {
    private final transient Map<String, String> fieldErrors;

    /**
     * Creates the exception.
     *
     * @param message     summary message
     * @param fieldErrors per-field error messages
     */
    public ValidationException(String message, Map<String, String> fieldErrors) {
        super(message);
        this.fieldErrors = fieldErrors;
    }

    /**
     * Returns per-field errors.
     *
     * @return field error map
     */
    public Map<String, String> getFieldErrors() {
        return fieldErrors;
    }
}
