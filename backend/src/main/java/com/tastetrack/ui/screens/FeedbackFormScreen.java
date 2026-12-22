package com.tastetrack.ui.screens;

import com.tastetrack.model.ComplaintTag;
import com.tastetrack.model.FeedbackPost;
import com.tastetrack.model.MealMenu;
import com.tastetrack.model.MealType;
import com.tastetrack.model.Student;
import com.tastetrack.ui.AppController;
import com.tastetrack.ui.ScreenId;
import com.tastetrack.ui.Theme;
import com.tastetrack.ui.components.RatingStarsPanel;
import com.tastetrack.ui.components.RoundedButton;
import com.tastetrack.ui.components.RoundedPanel;
import com.tastetrack.ui.components.ToastBanner;
import com.tastetrack.ui.components.UiHelpers;
import com.tastetrack.util.ValidationUtil;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;

/**
 * Screen 6: Food Feedback Form.
 * Enforces 1 original feedback post per student per (date, meal) and loads any existing submission for editing.
 */
public class FeedbackFormScreen extends BaseScreen {
    private final JPanel container = new JPanel();
    private final ToastBanner banner = new ToastBanner();
    private final ToastBanner editNoticeBanner = new ToastBanner();

    private final JTextField dateField = UiHelpers.createTextField(12);
    private final JComboBox<MealType> mealCombo = new JComboBox<>(MealType.values());
    private final JComboBox<String> dishCombo = new JComboBox<>();

    private final RatingStarsPanel tasteStars = new RatingStarsPanel(3, true);
    private final RatingStarsPanel qualityStars = new RatingStarsPanel(3, true);
    private final RatingStarsPanel quantityStars = new RatingStarsPanel(3, true);
    private final RatingStarsPanel hygieneStars = new RatingStarsPanel(3, true);
    private final RatingStarsPanel overallStars = new RatingStarsPanel(3, true);

    private final JCheckBox positiveCheck = new JCheckBox("This is positive appreciation feedback (not a complaint)");
    private final JTextField titleField = UiHelpers.createTextField(32);
    private final JTextArea descArea = UiHelpers.createTextArea(5, 32);
    private final Map<ComplaintTag, JCheckBox> tagChecks = new EnumMap<>(ComplaintTag.class);
    private final JCheckBox hideNameCheck = new JCheckBox("Hide my display name (post publicly as \"Verified Resident\")");
    private final RoundedButton submitBtn = new RoundedButton("Submit Feedback", RoundedButton.Variant.PRIMARY);

    public FeedbackFormScreen(AppController controller) {
        super(controller);
        dateField.setText(LocalDate.now().toString());
        UiHelpers.styleComboBox(mealCombo);
        UiHelpers.styleComboBox(dishCombo);
        dishCombo.setEditable(true);

        container.setLayout(new BoxLayout(container, BoxLayout.Y_AXIS));
        container.setBackground(Theme.CANVAS_BG);
        container.setBorder(new EmptyBorder(Theme.PADDING_PAGE, Theme.PADDING_PAGE, Theme.PADDING_PAGE, Theme.PADDING_PAGE));

        RoundedPanel card = new RoundedPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(22, 24, 22, 24));
        card.setAlignmentX(Component.LEFT_ALIGNMENT);

        // Meal selector row
        JPanel mealRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        mealRow.setOpaque(false);
        mealRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        RoundedButton checkExistingBtn = new RoundedButton("Load Menu & Existing Feedback", RoundedButton.Variant.SECONDARY);
        checkExistingBtn.addActionListener(e -> loadContextForMeal());
        mealRow.add(UiHelpers.fieldLabel("Meal Date (YYYY-MM-DD):"));
        mealRow.add(dateField);
        mealRow.add(UiHelpers.fieldLabel("Meal:"));
        mealRow.add(mealCombo);
        mealRow.add(checkExistingBtn);
        mealCombo.addActionListener(e -> loadContextForMeal());

        // Dish row
        JPanel dishRow = new JPanel(new BorderLayout(0, 4));
        dishRow.setOpaque(false);
        dishRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        dishRow.setMaximumSize(new Dimension(460, 58));
        dishRow.add(UiHelpers.fieldLabel("Selected Dish (optional — pick from menu or type custom)"), BorderLayout.NORTH);
        dishRow.add(dishCombo, BorderLayout.CENTER);

        // Ratings Grid
        JPanel ratingsGrid = new JPanel(new GridLayout(0, 2, 16, 8));
        ratingsGrid.setOpaque(false);
        ratingsGrid.setAlignmentX(Component.LEFT_ALIGNMENT);
        ratingsGrid.add(ratingRow("Taste", tasteStars));
        ratingsGrid.add(ratingRow("Quality / Freshness", qualityStars));
        ratingsGrid.add(ratingRow("Quantity", quantityStars));
        ratingsGrid.add(ratingRow("Hygiene", hygieneStars));
        ratingsGrid.add(ratingRow("Overall Satisfaction", overallStars));

        // Tags Grid
        JPanel tagsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        tagsPanel.setOpaque(false);
        tagsPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        for (ComplaintTag tag : ComplaintTag.values()) {
            JCheckBox cb = new JCheckBox(tag.getDisplayLabel());
            cb.setOpaque(false);
            cb.setFont(Theme.FONT_SMALL);
            tagChecks.put(tag, cb);
            tagsPanel.add(cb);
        }

        positiveCheck.setOpaque(false);
        positiveCheck.setFont(Theme.FONT_BODY_BOLD);
        hideNameCheck.setOpaque(false);
        hideNameCheck.setFont(Theme.FONT_BODY_BOLD);

        titleField.setAlignmentX(Component.LEFT_ALIGNMENT);
        titleField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));

        JLabel privacyWarning = UiHelpers.helperText(
                "Privacy & Safety Notice: Hiding your display name displays \"Verified Resident\" in the public feed, "
                        + "but it is NOT complete anonymity — authorised hostel administrators can still identify the author. "
                        + "Please do NOT include phone numbers, room numbers, or student IDs inside your description.");

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        actions.setOpaque(false);
        actions.setAlignmentX(Component.LEFT_ALIGNMENT);
        submitBtn.addActionListener(e -> submitForm());
        RoundedButton cancelBtn = new RoundedButton("View Community Feed", RoundedButton.Variant.SECONDARY);
        cancelBtn.addActionListener(e -> controller.navigate(ScreenId.COMMUNITY_FEED));
        actions.add(submitBtn);
        actions.add(cancelBtn);

        card.add(mealRow);
        card.add(Box.createVerticalStrut(10));
        card.add(editNoticeBanner);
        card.add(Box.createVerticalStrut(10));
        card.add(dishRow);
        card.add(Box.createVerticalStrut(14));
        card.add(UiHelpers.fieldLabel("Meal Ratings (1 = Poor, 5 = Excellent)"));
        card.add(Box.createVerticalStrut(6));
        card.add(ratingsGrid);
        card.add(Box.createVerticalStrut(12));
        card.add(positiveCheck);
        card.add(Box.createVerticalStrut(10));
        card.add(UiHelpers.fieldLabel("Complaint Tags (select any that apply)"));
        card.add(tagsPanel);
        card.add(Box.createVerticalStrut(12));
        card.add(UiHelpers.fieldLabel("Feedback Title (4-100 chars)"));
        card.add(Box.createVerticalStrut(4));
        card.add(titleField);
        card.add(Box.createVerticalStrut(10));
        card.add(UiHelpers.fieldLabel("Written Description (10-1500 chars)"));
        card.add(Box.createVerticalStrut(4));
        card.add(UiHelpers.wrapTextArea(descArea));
        card.add(Box.createVerticalStrut(12));
        card.add(hideNameCheck);
        card.add(Box.createVerticalStrut(6));
        card.add(privacyWarning);
        card.add(Box.createVerticalStrut(16));
        card.add(actions);

        banner.setAlignmentX(Component.LEFT_ALIGNMENT);
        banner.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));

        container.add(UiHelpers.pageHeader("Meal Feedback Form",
                "One original feedback submission is allowed per student per date and meal (editing updates your existing post).", null));
        container.add(Box.createVerticalStrut(10));
        container.add(banner);
        container.add(Box.createVerticalStrut(10));
        container.add(card);

        add(UiHelpers.verticalScroll(container), BorderLayout.CENTER);
    }

    private JPanel ratingRow(String label, RatingStarsPanel stars) {
        JPanel p = new JPanel(new BorderLayout(8, 0));
        p.setOpaque(false);
        JLabel lbl = new JLabel(label);
        lbl.setFont(Theme.FONT_BODY_BOLD);
        lbl.setForeground(Theme.TEXT_PRIMARY);
        p.add(lbl, BorderLayout.WEST);
        p.add(stars, BorderLayout.EAST);
        return p;
    }

    private void loadContextForMeal() {
        banner.clear();
        editNoticeBanner.clear();
        LocalDate date;
        try {
            date = ValidationUtil.parseDate(dateField.getText(), "Meal date");
        } catch (Exception ex) {
            return;
        }
        MealType meal = (MealType) mealCombo.getSelectedItem();
        if (meal == null) return;

        controller.runAsync(
                () -> {
                    Student student = controller.getServices().getAuthService().requireApprovedStudent(null);
                    Optional<MealMenu> menuOpt = controller.getServices().getMenuService().getMenuForDateAndMeal(date, meal);
                    Optional<FeedbackPost> postOpt = controller.getServices().getFeedbackService().findMyFeedbackForMeal(date, meal);
                    return new MealFormContext(student, menuOpt, postOpt);
                },
                ctx -> {
                    dishCombo.removeAllItems();
                    dishCombo.addItem("");
                    ctx.menuOpt().ifPresent(m -> m.getDishes().forEach(dishCombo::addItem));

                    if (ctx.existingPost().isPresent()) {
                        FeedbackPost p = ctx.existingPost().get();
                        editNoticeBanner.showMessage(ToastBanner.Kind.INFO,
                                "You already submitted feedback for " + date + " " + meal.getDisplayLabel()
                                        + ". Updating this form will edit your existing submission rather than creating a duplicate.");
                        submitBtn.setText("Update Existing Feedback");
                        dishCombo.setSelectedItem(p.getSelectedDish() == null ? "" : p.getSelectedDish());
                        tasteStars.setRating(p.getTasteRating());
                        qualityStars.setRating(p.getQualityRating());
                        quantityStars.setRating(p.getQuantityRating());
                        hygieneStars.setRating(p.getHygieneRating());
                        overallStars.setRating(p.getOverallRating());
                        positiveCheck.setSelected(p.isPositiveFeedback());
                        titleField.setText(p.getTitle());
                        descArea.setText(p.getDescription());
                        hideNameCheck.setSelected(p.isHideDisplayName());
                        for (Map.Entry<ComplaintTag, JCheckBox> e : tagChecks.entrySet()) {
                            e.getValue().setSelected(p.getTags().contains(e.getKey()));
                        }
                    } else {
                        submitBtn.setText("Submit Feedback");
                        titleField.setText("");
                        descArea.setText("");
                        positiveCheck.setSelected(false);
                        tasteStars.setRating(3);
                        qualityStars.setRating(3);
                        quantityStars.setRating(3);
                        hygieneStars.setRating(3);
                        overallStars.setRating(3);
                        tagChecks.values().forEach(cb -> cb.setSelected(false));
                        hideNameCheck.setSelected(ctx.student().isHideDisplayNameByDefault());
                    }
                },
                err -> banner.showMessage(ToastBanner.Kind.ERROR, err.getMessage())
        );
    }

    private void submitForm() {
        banner.clear();
        LocalDate date;
        try {
            date = ValidationUtil.parseDate(dateField.getText(), "Meal date");
        } catch (Exception ex) {
            banner.showMessage(ToastBanner.Kind.ERROR, ex.getMessage());
            return;
        }
        MealType meal = (MealType) mealCombo.getSelectedItem();
        Object dishObj = dishCombo.getEditor().getItem();
        String dish = dishObj == null ? "" : dishObj.toString().trim();

        List<ComplaintTag> selectedTags = new ArrayList<>();
        tagChecks.forEach((tag, cb) -> {
            if (cb.isSelected()) selectedTags.add(tag);
        });

        controller.runAsync(
                () -> controller.getServices().getFeedbackService().submitOrEditFeedback(
                        date, meal, dish,
                        tasteStars.getRating(),
                        qualityStars.getRating(),
                        quantityStars.getRating(),
                        hygieneStars.getRating(),
                        overallStars.getRating(),
                        positiveCheck.isSelected(),
                        titleField.getText(),
                        descArea.getText(),
                        selectedTags,
                        hideNameCheck.isSelected()
                ),
                saved -> {
                    banner.showMessage(ToastBanner.Kind.SUCCESS,
                            "Feedback saved for " + saved.getMealDate() + " " + saved.getMealType().getDisplayLabel()
                                    + "! Opening post details...");
                    controller.openPostDetail(saved.getId());
                },
                err -> banner.showMessage(ToastBanner.Kind.ERROR, err.getMessage())
        );
    }

    @Override
    public void onShow() {
        if (controller.getPrefillFeedbackDate() != null) {
            dateField.setText(controller.getPrefillFeedbackDate().toString());
        }
        if (controller.getPrefillFeedbackMeal() != null) {
            mealCombo.setSelectedItem(controller.getPrefillFeedbackMeal());
        }
        controller.clearPrefillFeedback();
        loadContextForMeal();
    }

    private record MealFormContext(Student student, Optional<MealMenu> menuOpt, Optional<FeedbackPost> existingPost) {
    }
}
