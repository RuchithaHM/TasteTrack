package com.tastetrack.model;

/**
 * Administrative resolution workflow for feedback posts.
 */
public enum ComplaintStatus {
    OPEN("Open"),
    ACKNOWLEDGED("Acknowledged"),
    IN_PROGRESS("In Progress"),
    RESOLVED("Resolved"),
    REOPENED("Reopened (Recurred)");

    private final String displayLabel;

    ComplaintStatus(String displayLabel) {
        this.displayLabel = displayLabel;
    }

    public String getDisplayLabel() {
        return displayLabel;
    }

    public boolean isResolved() {
        return this == RESOLVED;
    }
}
