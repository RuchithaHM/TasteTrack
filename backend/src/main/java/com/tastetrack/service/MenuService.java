package com.tastetrack.service;

import com.tastetrack.model.Admin;
import com.tastetrack.model.AuditActionType;
import com.tastetrack.model.AuditEntry;
import com.tastetrack.model.MealMenu;
import com.tastetrack.model.MealType;
import com.tastetrack.model.UserRole;
import com.tastetrack.model.UserSession;
import com.tastetrack.repository.AuditEntryRepository;
import com.tastetrack.repository.MealMenuRepository;
import com.tastetrack.util.AppException;
import com.tastetrack.util.IdGenerator;
import com.tastetrack.util.ValidationUtil;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Manages daily hostel menus by date and meal slot.
 */
public class MenuService {
    private final AuthService authService;
    private final MealMenuRepository menuRepo;
    private final AuditEntryRepository auditRepo;

    public MenuService(AuthService authService, MealMenuRepository menuRepo, AuditEntryRepository auditRepo) {
        this.authService = authService;
        this.menuRepo = menuRepo;
        this.auditRepo = auditRepo;
    }

    public List<MealMenu> getMenusForDate(LocalDate date) {
        UserSession session = authService.requireSession();
        if (session.isStudent()) {
            authService.requireApprovedStudent(session.getHostelId());
        } else {
            authService.requireAdminForHostel(session.getHostelId());
        }
        return menuRepo.findByHostelAndDate(session.getHostelId(), date).stream()
                .sorted(Comparator.comparing(MealMenu::getMealType))
                .toList();
    }

    public Optional<MealMenu> getMenuForDateAndMeal(LocalDate date, MealType mealType) {
        UserSession session = authService.requireSession();
        if (session.isStudent()) {
            authService.requireApprovedStudent(session.getHostelId());
        } else {
            authService.requireAdminForHostel(session.getHostelId());
        }
        return menuRepo.findByHostelDateMeal(session.getHostelId(), date, mealType);
    }

    public synchronized MealMenu saveMenu(LocalDate date, MealType mealType, List<String> rawDishes, String notes) {
        Admin admin = authService.requireAdminForHostel(null);
        if (date == null || mealType == null) {
            throw new AppException("Date and meal type are required.");
        }
        List<String> cleanedDishes = new ArrayList<>();
        if (rawDishes != null) {
            for (String d : rawDishes) {
                if (d != null && !d.trim().isEmpty()) {
                    cleanedDishes.add(ValidationUtil.validateLength(d, "Dish name", 2, 80));
                }
            }
        }
        if (cleanedDishes.isEmpty()) {
            throw new AppException("Please include at least one dish for the menu.");
        }
        String validNotes = ValidationUtil.validateOptionalLength(notes, "Menu notes", 250);

        MealMenu menu = menuRepo.findByHostelDateMeal(admin.getHostelId(), date, mealType)
                .orElseGet(MealMenu::new);
        if (menu.getId() == null) {
            menu.setId(IdGenerator.nextId("mnu"));
            menu.setHostelId(admin.getHostelId());
            menu.setDate(date);
            menu.setMealType(mealType);
        }
        menu.setDishes(cleanedDishes);
        menu.setNotes(validNotes);
        menu.setUpdatedByAdminId(admin.getId());
        menu.setUpdatedAt(Instant.now());
        menuRepo.save(menu);

        AuditEntry entry = new AuditEntry();
        entry.setId(IdGenerator.nextId("aud"));
        entry.setHostelId(admin.getHostelId());
        entry.setActionType(AuditActionType.MENU_SAVED);
        entry.setActorRole(UserRole.ADMIN);
        entry.setActorId(admin.getId());
        entry.setActorName(admin.getFullName());
        entry.setTargetEntityType("MealMenu");
        entry.setTargetEntityId(menu.getId());
        entry.setDetails("Saved " + mealType.getDisplayLabel() + " menu for " + date
                + " (" + cleanedDishes.size() + " dishes).");
        entry.setTimestamp(Instant.now());
        auditRepo.save(entry);
        return menu;
    }
}
