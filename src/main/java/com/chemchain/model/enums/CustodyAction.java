package com.chemchain.model.enums;

/**
 * Action recorded at each step of a sample's chain of custody.
 */
public enum CustodyAction {
    REGISTERED,
    DISPATCHED,
    RECEIVED,
    TRANSFERRED,
    INSPECTED,
    QUARANTINED,
    DISPOSED
}
