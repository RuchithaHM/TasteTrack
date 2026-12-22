package com.tastetrack.model;

import java.time.Instant;

/**
 * Authenticated session context for the currently signed-in student or admin.
 */
public class UserSession {
    private final String userRecordId;
    private final String loginIdentifier;
    private final String displayName;
    private final UserRole role;
    private final String hostelId;
    private final Instant loggedInAt;

    public UserSession(String userRecordId, String loginIdentifier, String displayName,
                       UserRole role, String hostelId, Instant loggedInAt) {
        this.userRecordId = userRecordId;
        this.loginIdentifier = loginIdentifier;
        this.displayName = displayName;
        this.role = role;
        this.hostelId = hostelId;
        this.loggedInAt = loggedInAt;
    }

    public String getUserRecordId() {
        return userRecordId;
    }

    public String getLoginIdentifier() {
        return loginIdentifier;
    }

    public String getDisplayName() {
        return displayName;
    }

    public UserRole getRole() {
        return role;
    }

    public String getHostelId() {
        return hostelId;
    }

    public Instant getLoggedInAt() {
        return loggedInAt;
    }

    public boolean isAdmin() {
        return role == UserRole.ADMIN;
    }

    public boolean isStudent() {
        return role == UserRole.STUDENT;
    }
}
