package com.chemchain.api.rest.resource;

import com.chemchain.service.exception.ValidationException;

import java.util.Arrays;

/**
 * Shared query parameter parsing helpers for REST resources.
 */
final class QueryParamParser {

    private QueryParamParser() {
    }

    static <E extends Enum<E>> E parseEnum(String raw, Class<E> enumType, String paramName) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String normalized = raw.trim().toUpperCase();
        try {
            return Enum.valueOf(enumType, normalized);
        } catch (IllegalArgumentException ex) {
            throw new ValidationException(
                    "Invalid value '" + raw + "' for query parameter '" + paramName
                            + "'. Allowed values: " + Arrays.toString(enumType.getEnumConstants()));
        }
    }

    static Boolean parseBoolean(String raw, String paramName) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String normalized = raw.trim().toLowerCase();
        if ("true".equals(normalized)) {
            return Boolean.TRUE;
        }
        if ("false".equals(normalized)) {
            return Boolean.FALSE;
        }
        throw new ValidationException(
                "Invalid value '" + raw + "' for query parameter '" + paramName + "'. Allowed values: true, false");
    }
}
