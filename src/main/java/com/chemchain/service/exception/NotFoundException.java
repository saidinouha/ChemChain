package com.chemchain.service.exception;

/**
 * Thrown when a requested domain entity (facility, sample, or alert) does not exist.
 */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }

    public NotFoundException(String message, Throwable cause) {
        super(message, cause);
    }
}
