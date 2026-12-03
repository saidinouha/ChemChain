package com.chemchain.model.enums;

/**
 * Lifecycle state of a tracked chemical sample.
 */
public enum SampleStatus {
    REGISTERED,
    IN_STORAGE,
    IN_TRANSIT,
    QUARANTINED,
    COMPROMISED,
    DISPOSED
}
