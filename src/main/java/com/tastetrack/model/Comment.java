package com.tastetrack.model;

import java.time.Instant;

/**
 * Threaded discussion comment or reply on a feedback post.
 */
public class Comment {
    private String id;
    private String postId;
    private String hostelId;
    private String parentCommentId;
    private String authorStudentRecordId;
    private boolean hideDisplayName;
    private String publicAuthorLabel;
    private String body;
    private boolean deleted;
    private boolean reported;
    private String reportReason;
    private String reportedByStudentRecordId;
    private boolean hiddenByModerator;
    private String moderationReason;
    private Instant createdAt;
    private Instant updatedAt;

    public Comment() {
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getPostId() {
        return postId;
    }

    public void setPostId(String postId) {
        this.postId = postId;
    }

    public String getHostelId() {
        return hostelId;
    }

    public void setHostelId(String hostelId) {
        this.hostelId = hostelId;
    }

    public String getParentCommentId() {
        return parentCommentId;
    }

    public void setParentCommentId(String parentCommentId) {
        this.parentCommentId = parentCommentId;
    }

    public String getAuthorStudentRecordId() {
        return authorStudentRecordId;
    }

    public void setAuthorStudentRecordId(String authorStudentRecordId) {
        this.authorStudentRecordId = authorStudentRecordId;
    }

    public boolean isHideDisplayName() {
        return hideDisplayName;
    }

    public void setHideDisplayName(boolean hideDisplayName) {
        this.hideDisplayName = hideDisplayName;
    }

    public String getPublicAuthorLabel() {
        return publicAuthorLabel;
    }

    public void setPublicAuthorLabel(String publicAuthorLabel) {
        this.publicAuthorLabel = publicAuthorLabel;
    }

    public String getBody() {
        return body;
    }

    public void setBody(String body) {
        this.body = body;
    }

    public boolean isDeleted() {
        return deleted;
    }

    public void setDeleted(boolean deleted) {
        this.deleted = deleted;
    }

    public boolean isReported() {
        return reported;
    }

    public void setReported(boolean reported) {
        this.reported = reported;
    }

    public String getReportReason() {
        return reportReason;
    }

    public void setReportReason(String reportReason) {
        this.reportReason = reportReason;
    }

    public String getReportedByStudentRecordId() {
        return reportedByStudentRecordId;
    }

    public void setReportedByStudentRecordId(String reportedByStudentRecordId) {
        this.reportedByStudentRecordId = reportedByStudentRecordId;
    }

    public boolean isHiddenByModerator() {
        return hiddenByModerator;
    }

    public void setHiddenByModerator(boolean hiddenByModerator) {
        this.hiddenByModerator = hiddenByModerator;
    }

    public String getModerationReason() {
        return moderationReason;
    }

    public void setModerationReason(String moderationReason) {
        this.moderationReason = moderationReason;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}
