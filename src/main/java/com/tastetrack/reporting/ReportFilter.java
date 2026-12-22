package com.tastetrack.reporting;

import com.tastetrack.model.MealType;
import java.time.LocalDate;

public record ReportFilter(LocalDate fromDate, LocalDate toDate, MealType mealType) {
    public static ReportFilter all() {
        return new ReportFilter(null, null, null);
    }
}
