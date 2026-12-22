package com.tastetrack.repository.file;

import com.tastetrack.model.MealMenu;
import com.tastetrack.model.MealType;
import com.tastetrack.repository.MealMenuRepository;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class FileMealMenuRepository extends FileRepositoryBase<MealMenu> implements MealMenuRepository {
    public FileMealMenuRepository(Path dataDir) {
        super(dataDir.resolve("menus.dat"));
    }

    @Override
    protected String getId(MealMenu entity) {
        return entity.getId();
    }

    @Override
    protected List<String> serialize(MealMenu m) {
        List<String> fields = new ArrayList<>();
        fields.add(str(m.getId()));
        fields.add(str(m.getHostelId()));
        fields.add(dateStr(m.getDate()));
        fields.add(m.getMealType().name());
        fields.add(str(m.getNotes()));
        fields.add(str(m.getUpdatedByAdminId()));
        fields.add(instantStr(m.getUpdatedAt()));
        fields.add(Integer.toString(m.getDishes().size()));
        fields.addAll(m.getDishes());
        return fields;
    }

    @Override
    protected MealMenu deserialize(List<String> f) {
        MealMenu m = new MealMenu();
        m.setId(f.get(0));
        m.setHostelId(f.get(1));
        m.setDate(parseDate(f.get(2)));
        m.setMealType(MealType.valueOf(f.get(3)));
        m.setNotes(emptyToNull(f.get(4)));
        m.setUpdatedByAdminId(emptyToNull(f.get(5)));
        m.setUpdatedAt(parseInstant(f.get(6)));
        int dishCount = Integer.parseInt(f.get(7));
        List<String> dishes = new ArrayList<>(dishCount);
        for (int i = 0; i < dishCount; i++) {
            dishes.add(f.get(8 + i));
        }
        m.setDishes(dishes);
        return m;
    }

    @Override
    public Optional<MealMenu> findByHostelDateMeal(String hostelId, LocalDate date, MealType mealType) {
        return findAll().stream()
                .filter(m -> hostelId.equals(m.getHostelId())
                        && date.equals(m.getDate())
                        && mealType == m.getMealType())
                .findFirst();
    }

    @Override
    public List<MealMenu> findByHostelAndDate(String hostelId, LocalDate date) {
        return findAll().stream()
                .filter(m -> hostelId.equals(m.getHostelId()) && date.equals(m.getDate()))
                .toList();
    }

    @Override
    public List<MealMenu> findByHostel(String hostelId) {
        return findAll().stream()
                .filter(m -> hostelId.equals(m.getHostelId()))
                .toList();
    }
}
