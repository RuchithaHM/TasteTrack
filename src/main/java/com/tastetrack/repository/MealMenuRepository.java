package com.tastetrack.repository;

import com.tastetrack.model.MealMenu;
import com.tastetrack.model.MealType;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface MealMenuRepository extends Repository<MealMenu> {
    Optional<MealMenu> findByHostelDateMeal(String hostelId, LocalDate date, MealType mealType);

    List<MealMenu> findByHostelAndDate(String hostelId, LocalDate date);

    List<MealMenu> findByHostel(String hostelId);
}
