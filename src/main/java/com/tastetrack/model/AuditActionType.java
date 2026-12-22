package com.tastetrack.model;

/**
 * Audited events recorded for accountability and administrative traceability.
 */
public enum AuditActionType {
    FIRST_RUN_ADMIN_CREATED("Initial Admin Created"),
    STUDENT_REGISTERED("Student Registered"),
    STUDENT_APPROVED("Student Approved"),
    STUDENT_REJECTED("Student Rejected"),
    STUDENT_SUSPENDED("Student Suspended"),
    STUDENT_REVOKED("Student Access Revoked"),
    RESIDENT_ADDED("Resident Record Added"),
    RESIDENT_UPDATED("Resident Record Updated"),
    RESIDENT_IMPORTED("Resident Register Imported"),
    MENU_SAVED("Daily Menu Saved"),
    FEEDBACK_CREATED("Feedback Submitted"),
    FEEDBACK_EDITED("Feedback Edited"),
    COMMENT_ADDED("Comment Posted"),
    COMMENT_EDITED("Comment Edited"),
    COMMENT_DELETED("Comment Deleted"),
    COMMENT_REPORTED("Comment Reported"),
    COMMENT_HIDDEN("Comment Hidden by Moderator"),
    COMMENT_UNHIDDEN("Comment Restored by Moderator"),
    SUPPORT_ADDED("Support Vote Added"),
    SUPPORT_REMOVED("Support Vote Removed"),
    ADMIN_RESPONSE_POSTED("Admin Response Posted"),
    STATUS_CHANGED("Complaint Status Changed"),
    ISSUE_REOPENED("Resolved Issue Reopened"),
    CONFIG_UPDATED("Settings Updated"),
    BACKUP_CREATED("Backup Created"),
    DATA_RESTORED("Backup Restored");

    private final String displayLabel;

    AuditActionType(String displayLabel) {
        this.displayLabel = displayLabel;
    }

    public String getDisplayLabel() {
        return displayLabel;
    }
}
