package com.tastetrack.repository;

import com.tastetrack.model.FeedbackPost;
import com.tastetrack.model.MealType;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface FeedbackPostRepository extends Repository<FeedbackPost> {
    List<FeedbackPost> findByHostelId(String hostelId);

    List<FeedbackPost> findByAuthorStudentRecordId(String studentRecordId);

    Optional<FeedbackPost> findByAuthorDateAndMeal(String studentRecordId, LocalDate date, MealType mealType);
}
