package com.tastetrack.model;

import java.time.Instant;

/**
 * Represents a single student's shared-concern support vote on a feedback post.
 */
public class SupportVote {
    private String id;
    private String postId;
    private String hostelId;
    private String studentRecordId;
    private Instant createdAt;

    public SupportVote() {
    }

    public SupportVote(String id, String postId, String hostelId, String studentRecordId, Instant createdAt) {
        this.id = id;
        this.postId = postId;
        this.hostelId = hostelId;
        this.studentRecordId = studentRecordId;
        this.createdAt = createdAt;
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

    public String getStudentRecordId() {
        return studentRecordId;
    }

    public void setStudentRecordId(String studentRecordId) {
        this.studentRecordId = studentRecordId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
