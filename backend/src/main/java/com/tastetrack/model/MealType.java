package com.tastetrack.model;

/**
 * Daily hostel meal slots.
 */
public enum MealType {
    BREAKFAST("Breakfast"),
    LUNCH("Lunch"),
    SNACKS("Snacks"),
    DINNER("Dinner");

    private final String displayLabel;

    MealType(String displayLabel) {
        this.displayLabel = displayLabel;
    }

    public String getDisplayLabel() {
        return displayLabel;
    }
}
