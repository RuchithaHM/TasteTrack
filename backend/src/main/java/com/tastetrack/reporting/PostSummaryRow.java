package com.tastetrack.reporting;

import com.tastetrack.model.ComplaintStatus;
import com.tastetrack.model.MealType;
import java.time.LocalDate;

public record PostSummaryRow(
        String postId,
        LocalDate mealDate,
        MealType mealType,
        String title,
        int overallRating,
        int supportCount,
        ComplaintStatus status
) {
}
