package com.tastetrack.model;

/**
 * Lifecycle status of a student account in TasteTrack.
 */
public enum AccountStatus {
    PENDING("Pending Verification"),
    APPROVED("Approved"),
    REJECTED("Rejected"),
    SUSPENDED("Suspended"),
    REVOKED("Access Revoked");

    private final String displayLabel;

    AccountStatus(String displayLabel) {
        this.displayLabel = displayLabel;
    }

    public String getDisplayLabel() {
        return displayLabel;
    }

    public boolean canAccessCommunity() {
        return this == APPROVED;
    }
}
