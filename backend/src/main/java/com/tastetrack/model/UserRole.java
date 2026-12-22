package com.tastetrack.model;

/**
 * Role of an authenticated user.
 */
public enum UserRole {
    STUDENT("Student Resident"),
    ADMIN("Hostel Administrator");

    private final String displayLabel;

    UserRole(String displayLabel) {
        this.displayLabel = displayLabel;
    }

    public String getDisplayLabel() {
        return displayLabel;
    }
}
