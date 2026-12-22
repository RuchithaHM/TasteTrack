package com.tastetrack.model;

import java.time.Instant;

/**
 * Official administrative response and status transition record on a feedback post.
 */
public class AdminResponse {
    private String id;
    private String postId;
    private String hostelId;
    private String adminId;
    private String adminName;
    private ComplaintStatus resultingStatus;
    private String message;
    private Instant createdAt;

    public AdminResponse() {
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

    public String getAdminId() {
        return adminId;
    }

    public void setAdminId(String adminId) {
        this.adminId = adminId;
    }

    public String getAdminName() {
        return adminName;
    }

    public void setAdminName(String adminName) {
        this.adminName = adminName;
    }

    public ComplaintStatus getResultingStatus() {
        return resultingStatus;
    }

    public void setResultingStatus(ComplaintStatus resultingStatus) {
        this.resultingStatus = resultingStatus;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
