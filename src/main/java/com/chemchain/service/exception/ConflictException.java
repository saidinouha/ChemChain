package com.chemchain.service.exception;

/**
 * Thrown when an operation conflicts with existing state, uniqueness rules, or audit constraints.
 */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }

    public ConflictException(String message, Throwable cause) {
        super(message, cause);
    }
}
