package com.chemchain.integration.xml.model;

import jakarta.xml.bind.annotation.adapters.XmlAdapter;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * JAXB adapter converting {@link LocalDateTime} to and from ISO-8601 {@code xs:dateTime} strings.
 */
public class LocalDateTimeAdapter extends XmlAdapter<String, LocalDateTime> {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

    @Override
    public LocalDateTime unmarshal(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return LocalDateTime.parse(value.trim(), FORMATTER);
    }

    @Override
    public String marshal(LocalDateTime value) {
        return value == null ? null : value.withNano(0).format(FORMATTER);
    }
}
