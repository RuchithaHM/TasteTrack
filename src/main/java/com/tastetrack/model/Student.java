package com.tastetrack.model;

import java.time.Instant;

/**
 * Registered student account tied to a hostel and verification lifecycle.
 */
public class Student {
    private String id;
    private String studentId;
    private String fullName;
    private String hostelId;
    private String roomNumber;
    private String passwordSalt;
    private String passwordHash;
    private AccountStatus status;
    private String statusReason;
    private String verifiedByAdminId;
    private String verifiedByAdminName;
    private Instant verifiedAt;
    private boolean inPersonVerified;
    private boolean hideDisplayNameByDefault;
    private Instant createdAt;
    private Instant updatedAt;

    public Student() {
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getStudentId() {
        return studentId;
    }

    public void setStudentId(String studentId) {
        this.studentId = studentId;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getHostelId() {
        return hostelId;
    }

    public void setHostelId(String hostelId) {
        this.hostelId = hostelId;
    }

    public String getRoomNumber() {
        return roomNumber;
    }

    public void setRoomNumber(String roomNumber) {
        this.roomNumber = roomNumber;
    }

    public String getPasswordSalt() {
        return passwordSalt;
    }

    public void setPasswordSalt(String passwordSalt) {
        this.passwordSalt = passwordSalt;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public AccountStatus getStatus() {
        return status;
    }

    public void setStatus(AccountStatus status) {
        this.status = status;
    }

    public String getStatusReason() {
        return statusReason;
    }

    public void setStatusReason(String statusReason) {
        this.statusReason = statusReason;
    }

    public String getVerifiedByAdminId() {
        return verifiedByAdminId;
    }

    public void setVerifiedByAdminId(String verifiedByAdminId) {
        this.verifiedByAdminId = verifiedByAdminId;
    }

    public String getVerifiedByAdminName() {
        return verifiedByAdminName;
    }

    public void setVerifiedByAdminName(String verifiedByAdminName) {
        this.verifiedByAdminName = verifiedByAdminName;
    }

    public Instant getVerifiedAt() {
        return verifiedAt;
    }

    public void setVerifiedAt(Instant verifiedAt) {
        this.verifiedAt = verifiedAt;
    }

    public boolean isInPersonVerified() {
        return inPersonVerified;
    }

    public void setInPersonVerified(boolean inPersonVerified) {
        this.inPersonVerified = inPersonVerified;
    }

    public boolean isHideDisplayNameByDefault() {
        return hideDisplayNameByDefault;
    }

    public void setHideDisplayNameByDefault(boolean hideDisplayNameByDefault) {
        this.hideDisplayNameByDefault = hideDisplayNameByDefault;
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
