package com.tastetrack.repository.file;

import com.tastetrack.model.ComplaintStatus;
import com.tastetrack.model.ComplaintTag;
import com.tastetrack.model.FeedbackPost;
import com.tastetrack.model.MealType;
import com.tastetrack.repository.FeedbackPostRepository;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class FileFeedbackPostRepository extends FileRepositoryBase<FeedbackPost> implements FeedbackPostRepository {
    public FileFeedbackPostRepository(Path dataDir) {
        super(dataDir.resolve("feedback_posts.dat"));
    }

    @Override
    protected String getId(FeedbackPost entity) {
        return entity.getId();
    }

    @Override
    protected List<String> serialize(FeedbackPost p) {
        List<String> fields = new ArrayList<>();
        fields.add(str(p.getId()));
        fields.add(str(p.getHostelId()));
        fields.add(str(p.getAuthorStudentRecordId()));
        fields.add(Boolean.toString(p.isHideDisplayName()));
        fields.add(str(p.getPublicAuthorLabel()));
        fields.add(dateStr(p.getMealDate()));
        fields.add(p.getMealType().name());
        fields.add(str(p.getSelectedDish()));
        fields.add(Integer.toString(p.getTasteRating()));
        fields.add(Integer.toString(p.getQualityRating()));
        fields.add(Integer.toString(p.getQuantityRating()));
        fields.add(Integer.toString(p.getHygieneRating()));
        fields.add(Integer.toString(p.getOverallRating()));
        fields.add(Boolean.toString(p.isPositiveFeedback()));
        fields.add(str(p.getTitle()));
        fields.add(str(p.getDescription()));
        fields.add(p.getStatus().name());
        fields.add(str(p.getRecurrenceNote()));
        fields.add(instantStr(p.getCreatedAt()));
        fields.add(instantStr(p.getUpdatedAt()));
        fields.add(Integer.toString(p.getTags().size()));
        for (ComplaintTag tag : p.getTags()) {
            fields.add(tag.name());
        }
        return fields;
    }

    @Override
    protected FeedbackPost deserialize(List<String> f) {
        FeedbackPost p = new FeedbackPost();
        p.setId(f.get(0));
        p.setHostelId(f.get(1));
        p.setAuthorStudentRecordId(f.get(2));
        p.setHideDisplayName(Boolean.parseBoolean(f.get(3)));
        p.setPublicAuthorLabel(f.get(4));
        p.setMealDate(parseDate(f.get(5)));
        p.setMealType(MealType.valueOf(f.get(6)));
        p.setSelectedDish(emptyToNull(f.get(7)));
        p.setTasteRating(Integer.parseInt(f.get(8)));
        p.setQualityRating(Integer.parseInt(f.get(9)));
        p.setQuantityRating(Integer.parseInt(f.get(10)));
        p.setHygieneRating(Integer.parseInt(f.get(11)));
        p.setOverallRating(Integer.parseInt(f.get(12)));
        p.setPositiveFeedback(Boolean.parseBoolean(f.get(13)));
        p.setTitle(f.get(14));
        p.setDescription(f.get(15));
        p.setStatus(ComplaintStatus.valueOf(f.get(16)));
        p.setRecurrenceNote(emptyToNull(f.get(17)));
        p.setCreatedAt(parseInstant(f.get(18)));
        p.setUpdatedAt(parseInstant(f.get(19)));
        int tagCount = Integer.parseInt(f.get(20));
        List<ComplaintTag> tags = new ArrayList<>(tagCount);
        for (int i = 0; i < tagCount; i++) {
            tags.add(ComplaintTag.valueOf(f.get(21 + i)));
        }
        p.setTags(tags);
        return p;
    }

    @Override
    public List<FeedbackPost> findByHostelId(String hostelId) {
        return findAll().stream()
                .filter(p -> hostelId.equals(p.getHostelId()))
                .toList();
    }

    @Override
    public List<FeedbackPost> findByAuthorStudentRecordId(String studentRecordId) {
        return findAll().stream()
                .filter(p -> studentRecordId.equals(p.getAuthorStudentRecordId()))
                .toList();
    }

    @Override
    public Optional<FeedbackPost> findByAuthorDateAndMeal(String studentRecordId, LocalDate date, MealType mealType) {
        return findAll().stream()
                .filter(p -> studentRecordId.equals(p.getAuthorStudentRecordId())
                        && date.equals(p.getMealDate())
                        && mealType == p.getMealType())
                .findFirst();
    }
}
