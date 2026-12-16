package com.airtribe.library.model;

public enum CopyStatus {
    AVAILABLE,
    BORROWED,
    /** Returned, and kept aside for the next patron in the reservation queue. */
    ON_HOLD
}
