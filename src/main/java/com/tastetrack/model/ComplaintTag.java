package com.tastetrack.model;

/**
 * Standard complaint tags (optional for positive feedback).
 */
public enum ComplaintTag {
    LESS_QUANTITY("Less Quantity"),
    TOO_SPICY("Too Spicy"),
    NOT_FRESH("Not Fresh"),
    HYGIENE_CONCERN("Hygiene Concern"),
    LATE_SERVING("Late Serving"),
    REPETITIVE_MENU("Repetitive Menu"),
    OTHER("Other");

    private final String displayLabel;

    ComplaintTag(String displayLabel) {
        this.displayLabel = displayLabel;
    }

    public String getDisplayLabel() {
        return displayLabel;
    }
}
