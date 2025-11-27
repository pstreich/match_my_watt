package com.wthack.wthack.model;

public enum SharingGroupStatus {
    PROPOSED,   // One user proposed, waiting for acceptance
    MATCHED,    // Both users accepted, connection established
    REJECTED    // Partner rejected the proposal
}
