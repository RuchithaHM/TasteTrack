package com.tastetrack.model;

import java.time.Instant;

/**
 * Official hostel resident register entry used by admins to verify student registrations.
 */
public class ResidentRecord {
    private String id;
    private String studentId;
    private String fullName;
    private String hostelId;
    private String roomNumber;
    private boolean activeResident;
    private Instant updatedAt;

    public ResidentRecord() {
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

    public boolean isActiveResident() {
        return activeResident;
    }

    public void setActiveResident(boolean activeResident) {
        this.activeResident = activeResident;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}
