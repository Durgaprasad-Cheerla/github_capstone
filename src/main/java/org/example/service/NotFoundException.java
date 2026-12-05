package org.example.service;

/** Thrown when a requested resource does not exist. */
public class NotFoundException extends RuntimeException {
    /**
     * Creates the exception.
     *
     * @param message detail message
     */
    public NotFoundException(String message) {
        super(message);
    }
}
