package com.tastetrack.model;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Student feedback submission tied to a hostel, date, and meal slot.
 */
public class FeedbackPost {
    private String id;
    private String hostelId;
    private String authorStudentRecordId;
    private boolean hideDisplayName;
    private String publicAuthorLabel;
    private LocalDate mealDate;
    private MealType mealType;
    private String selectedDish;
    private int tasteRating;
    private int qualityRating;
    private int quantityRating;
    private int hygieneRating;
    private int overallRating;
    private boolean positiveFeedback;
    private String title;
    private String description;
    private List<ComplaintTag> tags = new ArrayList<>();
    private ComplaintStatus status;
    private String recurrenceNote;
    private Instant createdAt;
    private Instant updatedAt;

    public FeedbackPost() {
    }

    public double getCompositeAverage() {
        return (tasteRating + qualityRating + quantityRating + hygieneRating + overallRating) / 5.0;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getHostelId() {
        return hostelId;
    }

    public void setHostelId(String hostelId) {
        this.hostelId = hostelId;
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

    public LocalDate getMealDate() {
        return mealDate;
    }

    public void setMealDate(LocalDate mealDate) {
        this.mealDate = mealDate;
    }

    public MealType getMealType() {
        return mealType;
    }

    public void setMealType(MealType mealType) {
        this.mealType = mealType;
    }

    public String getSelectedDish() {
        return selectedDish;
    }

    public void setSelectedDish(String selectedDish) {
        this.selectedDish = selectedDish;
    }

    public int getTasteRating() {
        return tasteRating;
    }

    public void setTasteRating(int tasteRating) {
        this.tasteRating = tasteRating;
    }

    public int getQualityRating() {
        return qualityRating;
    }

    public void setQualityRating(int qualityRating) {
        this.qualityRating = qualityRating;
    }

    public int getQuantityRating() {
        return quantityRating;
    }

    public void setQuantityRating(int quantityRating) {
        this.quantityRating = quantityRating;
    }

    public int getHygieneRating() {
        return hygieneRating;
    }

    public void setHygieneRating(int hygieneRating) {
        this.hygieneRating = hygieneRating;
    }

    public int getOverallRating() {
        return overallRating;
    }

    public void setOverallRating(int overallRating) {
        this.overallRating = overallRating;
    }

    public boolean isPositiveFeedback() {
        return positiveFeedback;
    }

    public void setPositiveFeedback(boolean positiveFeedback) {
        this.positiveFeedback = positiveFeedback;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public List<ComplaintTag> getTags() {
        return tags;
    }

    public void setTags(List<ComplaintTag> tags) {
        this.tags = tags != null ? new ArrayList<>(tags) : new ArrayList<>();
    }

    public ComplaintStatus getStatus() {
        return status;
    }

    public void setStatus(ComplaintStatus status) {
        this.status = status;
    }

    public String getRecurrenceNote() {
        return recurrenceNote;
    }

    public void setRecurrenceNote(String recurrenceNote) {
        this.recurrenceNote = recurrenceNote;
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
