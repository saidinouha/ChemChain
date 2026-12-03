package com.chemchain.model.enums;

/**
 * Category of integrity violation detected for a chemical sample.
 */
public enum AlertType {
    TEMPERATURE_EXCURSION,
    HUMIDITY_EXCURSION,
    SEAL_TAMPERED,
    CUSTODY_DISCREPANCY
}
