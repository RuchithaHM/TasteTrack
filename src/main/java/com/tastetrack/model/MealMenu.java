package com.tastetrack.model;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Daily meal menu for a specific hostel, date, and meal slot.
 */
public class MealMenu {
    private String id;
    private String hostelId;
    private LocalDate date;
    private MealType mealType;
    private List<String> dishes = new ArrayList<>();
    private String notes;
    private String updatedByAdminId;
    private Instant updatedAt;

    public MealMenu() {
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

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    public MealType getMealType() {
        return mealType;
    }

    public void setMealType(MealType mealType) {
        this.mealType = mealType;
    }

    public List<String> getDishes() {
        return dishes;
    }

    public void setDishes(List<String> dishes) {
        this.dishes = dishes != null ? new ArrayList<>(dishes) : new ArrayList<>();
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public String getUpdatedByAdminId() {
        return updatedByAdminId;
    }

    public void setUpdatedByAdminId(String updatedByAdminId) {
        this.updatedByAdminId = updatedByAdminId;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}
