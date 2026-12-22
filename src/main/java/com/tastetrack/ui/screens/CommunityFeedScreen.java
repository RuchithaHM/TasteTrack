package com.tastetrack.ui.screens;

import com.tastetrack.model.ComplaintStatus;
import com.tastetrack.model.ComplaintTag;
import com.tastetrack.model.FeedbackPost;
import com.tastetrack.model.MealType;
import com.tastetrack.model.UserSession;
import com.tastetrack.service.FeedbackService;
import com.tastetrack.ui.AppController;
import com.tastetrack.ui.IconFactory;
import com.tastetrack.ui.ScreenId;
import com.tastetrack.ui.Theme;
import com.tastetrack.ui.components.EmptyStatePanel;
import com.tastetrack.ui.components.RoundedButton;
import com.tastetrack.ui.components.RoundedPanel;
import com.tastetrack.ui.components.StatusChip;
import com.tastetrack.ui.components.ToastBanner;
import com.tastetrack.ui.components.UiHelpers;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.time.LocalDate;
import java.util.List;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;

/**
 * Screen 7: Community Feedback Feed with search, filtering, sorting, and polished feedback cards.
 */
public class CommunityFeedScreen extends BaseScreen {
    private final JPanel container = new JPanel();
    private final ToastBanner banner = new ToastBanner();
    private final JTextField searchField = UiHelpers.createTextField(16);
    private final JComboBox<Object> mealFilterCombo = new JComboBox<>();
    private final JComboBox<Object> statusFilterCombo = new JComboBox<>();
    private final JComboBox<Object> tagFilterCombo = new JComboBox<>();
    private final JTextField dateFilterField = UiHelpers.createTextField(10);
    private final JComboBox<String> sortCombo = new JComboBox<>(new String[]{
            "Newest First", "Most Supported", "Lowest Rated", "Highest Rated"
    });
    private final JPanel feedListPanel = new JPanel();

    public CommunityFeedScreen(AppController controller) {
        super(controller);

        mealFilterCombo.addItem("All Meals");
        for (MealType m : MealType.values()) mealFilterCombo.addItem(m);
        statusFilterCombo.addItem("All Statuses");
        for (ComplaintStatus s : ComplaintStatus.values()) statusFilterCombo.addItem(s);
        tagFilterCombo.addItem("All Tags");
        for (ComplaintTag t : ComplaintTag.values()) tagFilterCombo.addItem(t);

        UiHelpers.styleComboBox(mealFilterCombo);
        UiHelpers.styleComboBox(statusFilterCombo);
        UiHelpers.styleComboBox(tagFilterCombo);
        UiHelpers.styleComboBox(sortCombo);

        container.setLayout(new BoxLayout(container, BoxLayout.Y_AXIS));
        container.setBackground(Theme.CANVAS_BG);
        container.setBorder(new EmptyBorder(Theme.PADDING_PAGE, Theme.PADDING_PAGE, Theme.PADDING_PAGE, Theme.PADDING_PAGE));

        RoundedPanel filterCard = new RoundedPanel();
        filterCard.setLayout(new BoxLayout(filterCard, BoxLayout.Y_AXIS));
        filterCard.setBorder(new EmptyBorder(12, 14, 12, 14));
        filterCard.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel row1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        row1.setOpaque(false);
        row1.add(UiHelpers.fieldLabel("Search:"));
        row1.add(searchField);
        row1.add(UiHelpers.fieldLabel("Meal:"));
        row1.add(mealFilterCombo);
        row1.add(UiHelpers.fieldLabel("Status:"));
        row1.add(statusFilterCombo);

        JPanel row2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        row2.setOpaque(false);
        row2.add(UiHelpers.fieldLabel("Tag:"));
        row2.add(tagFilterCombo);
        row2.add(UiHelpers.fieldLabel("Date (YYYY-MM-DD):"));
        row2.add(dateFilterField);
        row2.add(UiHelpers.fieldLabel("Sort:"));
        row2.add(sortCombo);

        RoundedButton applyBtn = new RoundedButton("Apply Filters", RoundedButton.Variant.PRIMARY);
        applyBtn.addActionListener(e -> loadFeed());
        RoundedButton resetBtn = new RoundedButton("Reset", RoundedButton.Variant.SECONDARY);
        resetBtn.addActionListener(e -> {
            searchField.setText("");
            mealFilterCombo.setSelectedIndex(0);
            statusFilterCombo.setSelectedIndex(0);
            tagFilterCombo.setSelectedIndex(0);
            dateFilterField.setText("");
            sortCombo.setSelectedIndex(0);
            loadFeed();
        });
        row2.add(applyBtn);
        row2.add(resetBtn);

        filterCard.add(row1);
        filterCard.add(row2);

        JLabel disclaimer = UiHelpers.helperText(
                "Community Integrity Notice: Student IDs and room numbers are never shown publicly. "
                        + "Support votes indicate shared concern among verified hostel residents — not proof that an allegation is true.");

        feedListPanel.setOpaque(false);
        feedListPanel.setLayout(new BoxLayout(feedListPanel, BoxLayout.Y_AXIS));
        feedListPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        banner.setAlignmentX(Component.LEFT_ALIGNMENT);
        banner.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));

        container.add(UiHelpers.pageHeader("Hostel Community Feed",
                "Verified resident feedback for your hostel only.", null));
        container.add(Box.createVerticalStrut(8));
        container.add(disclaimer);
        container.add(Box.createVerticalStrut(10));
        container.add(banner);
        container.add(Box.createVerticalStrut(8));
        container.add(filterCard);
        container.add(Box.createVerticalStrut(16));
        container.add(feedListPanel);

        add(UiHelpers.verticalScroll(container), BorderLayout.CENTER);
    }

    private void loadFeed() {
        banner.clear();
        MealType meal = mealFilterCombo.getSelectedItem() instanceof MealType m ? m : null;
        ComplaintStatus status = statusFilterCombo.getSelectedItem() instanceof ComplaintStatus s ? s : null;
        ComplaintTag tag = tagFilterCombo.getSelectedItem() instanceof ComplaintTag t ? t : null;

        LocalDate dateFilter = null;
        String dateRaw = dateFilterField.getText().trim();
        if (!dateRaw.isEmpty()) {
            try {
                dateFilter = LocalDate.parse(dateRaw);
            } catch (Exception ex) {
                banner.showMessage(ToastBanner.Kind.ERROR, "Date filter must use YYYY-MM-DD format.");
                return;
            }
        }
        String sortKey = switch (sortCombo.getSelectedIndex()) {
            case 1 -> "MOST_SUPPORTED";
            case 2 -> "LOWEST_RATED";
            case 3 -> "HIGHEST_RATED";
            default -> "NEWEST";
        };
        final LocalDate finalDate = dateFilter;

        controller.runAsync(
                () -> controller.getServices().getFeedbackService()
                        .listHostelFeed(searchField.getText(), meal, status, tag, finalDate, sortKey),
                this::renderFeed,
                err -> banner.showMessage(ToastBanner.Kind.ERROR, err.getMessage())
        );
    }

    private void renderFeed(List<FeedbackService.PostView> posts) {
        feedListPanel.removeAll();
        UserSession session = controller.getServices().getAuthService().getCurrentSession();
        boolean isStudent = session != null && session.isStudent();

        if (posts.isEmpty()) {
            feedListPanel.add(new EmptyStatePanel("No Matching Feedback Posts",
                    "Try clearing your filters, or submit new meal feedback for today's menu.",
                    isStudent ? "Submit Feedback" : null,
                    isStudent ? () -> controller.navigate(ScreenId.FEEDBACK_FORM) : null));
        } else {
            for (FeedbackService.PostView pv : posts) {
                feedListPanel.add(buildFeedCard(pv, controller, isStudent, this::loadFeed));
                feedListPanel.add(Box.createVerticalStrut(12));
            }
        }
        container.revalidate();
        container.repaint();
    }

    public static RoundedPanel buildCompactFeedCard(FeedbackService.PostView pv, AppController controller) {
        return buildFeedCard(pv, controller, false, null);
    }

    public static RoundedPanel buildFeedCard(FeedbackService.PostView pv,
                                             AppController controller,
                                             boolean showSupportButton,
                                             Runnable onSupportChanged) {
        FeedbackPost p = pv.post();
        RoundedPanel card = new RoundedPanel();
        card.setTopAccentColor(p.isPositiveFeedback() ? Theme.SUCCESS_FG
                : p.getStatus() == ComplaintStatus.RESOLVED ? Theme.TEAL_PRIMARY : Theme.AMBER_ACCENT);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(18, 20, 18, 20));
        card.setAlignmentX(Component.LEFT_ALIGNMENT);

        // Top meta row: chips + date/meal
        JPanel topRow = new JPanel(new BorderLayout(8, 0));
        topRow.setOpaque(false);
        topRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel leftChips = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        leftChips.setOpaque(false);
        leftChips.add(StatusChip.forComplaintStatus(p.getStatus()));
        leftChips.add(StatusChip.teal(p.getMealDate() + " • " + p.getMealType().getDisplayLabel()));
        if (p.getSelectedDish() != null && !p.getSelectedDish().isBlank()) {
            leftChips.add(StatusChip.neutral("Dish: " + p.getSelectedDish()));
        }
        if (p.isPositiveFeedback()) {
            leftChips.add(StatusChip.amber("Positive Feedback"));
        }
        if (pv.hasAdminResponse()) {
            leftChips.add(new StatusChip("Admin Responded", Theme.INFO_BG, Theme.INFO_FG));
        }
        topRow.add(leftChips, BorderLayout.CENTER);

        JLabel ratingBadge = new JLabel("Overall: " + p.getOverallRating() + "/5");
        ratingBadge.setIcon(IconFactory.of(IconFactory.Kind.STAR_FILLED, 14, Theme.AMBER_ACCENT));
        ratingBadge.setFont(Theme.FONT_BODY_BOLD);
        ratingBadge.setForeground(Theme.TEXT_PRIMARY);
        topRow.add(ratingBadge, BorderLayout.EAST);

        // Title & text
        JLabel titleLbl = new JLabel(p.getTitle());
        titleLbl.setFont(Theme.FONT_H2);
        titleLbl.setForeground(Theme.TEXT_PRIMARY);
        titleLbl.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel descLbl = new JLabel("<html><div style='width:680px;'>"
                + UiHelpers.escapeHtml(p.getDescription()) + "</div></html>");
        descLbl.setFont(Theme.FONT_BODY);
        descLbl.setForeground(Theme.TEXT_SECONDARY);
        descLbl.setAlignmentX(Component.LEFT_ALIGNMENT);

        // Rating breakdown + tags
        JPanel metricsAndTags = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
        metricsAndTags.setOpaque(false);
        metricsAndTags.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel subRatings = new JLabel(String.format(
                "Taste %d/5  •  Quality %d/5  •  Quantity %d/5  •  Hygiene %d/5",
                p.getTasteRating(), p.getQualityRating(), p.getQuantityRating(), p.getHygieneRating()));
        subRatings.setFont(Theme.FONT_SMALL);
        subRatings.setForeground(Theme.TEXT_SECONDARY);
        metricsAndTags.add(subRatings);
        for (ComplaintTag tag : p.getTags()) {
            metricsAndTags.add(StatusChip.neutral(tag.getDisplayLabel()));
        }

        // Footer row: author label + counts + actions
        JPanel footer = new JPanel(new BorderLayout(8, 0));
        footer.setOpaque(false);
        footer.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel authorLbl = new JLabel("Posted by " + p.getPublicAuthorLabel()
                + "  •  " + UiHelpers.formatInstant(p.getCreatedAt()));
        authorLbl.setFont(Theme.FONT_CAPTION);
        authorLbl.setForeground(Theme.TEXT_SECONDARY);

        JPanel countsAndBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        countsAndBtns.setOpaque(false);

        JLabel supportLbl = new JLabel(pv.supportCount() + " supports");
        supportLbl.setIcon(IconFactory.of(IconFactory.Kind.SUPPORT_UP, 14, Theme.TEAL_DARK));
        supportLbl.setFont(Theme.FONT_SMALL_BOLD);
        supportLbl.setForeground(Theme.TEXT_PRIMARY);

        JLabel commentLbl = new JLabel(pv.commentCount() + " comments");
        commentLbl.setIcon(IconFactory.of(IconFactory.Kind.COMMENT, 14, Theme.TEXT_SECONDARY));
        commentLbl.setFont(Theme.FONT_SMALL_BOLD);
        commentLbl.setForeground(Theme.TEXT_SECONDARY);

        countsAndBtns.add(supportLbl);
        countsAndBtns.add(commentLbl);

        if (showSupportButton && !pv.authoredByCurrentUser()) {
            RoundedButton supBtn = new RoundedButton(
                    pv.supportedByCurrentUser() ? "Remove Support" : "Support Concern",
                    pv.supportedByCurrentUser() ? RoundedButton.Variant.AMBER : RoundedButton.Variant.SECONDARY);
            supBtn.addActionListener(e -> controller.runAsync(
                    () -> controller.getServices().getFeedbackService().toggleSupport(p.getId()),
                    res -> {
                        if (onSupportChanged != null) onSupportChanged.run();
                    },
                    err -> controller.showErrorDialog("Support Vote", err.getMessage())
            ));
            countsAndBtns.add(supBtn);
        }

        RoundedButton openBtn = new RoundedButton("Open Discussion", RoundedButton.Variant.PRIMARY);
        openBtn.addActionListener(e -> controller.openPostDetail(p.getId()));
        countsAndBtns.add(openBtn);

        footer.add(authorLbl, BorderLayout.WEST);
        footer.add(countsAndBtns, BorderLayout.EAST);

        card.add(topRow);
        card.add(Box.createVerticalStrut(8));
        card.add(titleLbl);
        card.add(Box.createVerticalStrut(4));
        card.add(descLbl);
        card.add(Box.createVerticalStrut(8));
        card.add(metricsAndTags);
        card.add(Box.createVerticalStrut(10));
        card.add(footer);
        return card;
    }

    @Override
    public void onShow() {
        loadFeed();
    }
}
