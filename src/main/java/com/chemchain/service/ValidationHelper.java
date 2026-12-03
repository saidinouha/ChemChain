package com.chemchain.service;

import com.chemchain.service.exception.ValidationException;

/**
 * Shared input validation helpers for the service layer.
 */
final class ValidationHelper {

    private ValidationHelper() {
    }

    static String requireNonBlank(String value, String fieldName, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new ValidationException(fieldName + " is required and must not be blank");
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLength) {
            throw new ValidationException(fieldName + " must not exceed " + maxLength + " characters");
        }
        return trimmed;
    }

    static String trimToMaxLength(String value, String fieldName, int maxLength) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLength) {
            throw new ValidationException(fieldName + " must not exceed " + maxLength + " characters");
        }
        return trimmed.isEmpty() ? null : trimmed;
    }

    static <T> T requireNonNull(T value, String fieldName) {
        if (value == null) {
            throw new ValidationException(fieldName + " is required");
        }
        return value;
    }
}
