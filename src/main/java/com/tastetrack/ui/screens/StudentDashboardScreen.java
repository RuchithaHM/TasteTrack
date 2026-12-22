package com.tastetrack.ui.screens;

import com.tastetrack.model.MealMenu;
import com.tastetrack.model.Student;
import com.tastetrack.reporting.ReportFilter;
import com.tastetrack.reporting.ReportSummary;
import com.tastetrack.service.FeedbackService;
import com.tastetrack.ui.AppController;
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
import java.awt.GridLayout;
import java.time.LocalDate;
import java.util.List;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;

/**
 * Screen 4: Student Dashboard.
 */
public class StudentDashboardScreen extends BaseScreen {
    private final JPanel container = new JPanel();
    private final ToastBanner banner = new ToastBanner();
    private final JLabel welcomeTitle = new JLabel("Welcome back");
    private final JLabel welcomeSubtitle = new JLabel();
    private final JPanel metricsRow = new JPanel(new GridLayout(1, 4, 14, 0));
    private final JPanel menuCardsRow = new JPanel(new GridLayout(0, 2, 14, 14));
    private final JPanel recentPostsPanel = new JPanel();

    public StudentDashboardScreen(AppController controller) {
        super(controller);

        container.setLayout(new BoxLayout(container, BoxLayout.Y_AXIS));
        container.setBackground(Theme.CANVAS_BG);
        container.setBorder(new EmptyBorder(Theme.PADDING_PAGE, Theme.PADDING_PAGE, Theme.PADDING_PAGE, Theme.PADDING_PAGE));

        RoundedButton rateMealBtn = new RoundedButton("Rate Today's Meal", RoundedButton.Variant.PRIMARY);
        rateMealBtn.addActionListener(e -> controller.navigate(ScreenId.FEEDBACK_FORM));

        JPanel header = new JPanel(new BorderLayout(12, 4));
        header.setOpaque(false);
        header.setAlignmentX(Component.LEFT_ALIGNMENT);
        header.setMaximumSize(new Dimension(Integer.MAX_VALUE, 68));
        JPanel titleCol = new JPanel();
        titleCol.setOpaque(false);
        titleCol.setLayout(new BoxLayout(titleCol, BoxLayout.Y_AXIS));
        welcomeTitle.setFont(Theme.FONT_HERO);
        welcomeTitle.setForeground(Theme.TEXT_PRIMARY);
        welcomeSubtitle.setFont(Theme.FONT_BODY);
        welcomeSubtitle.setForeground(Theme.TEXT_SECONDARY);
        titleCol.add(welcomeTitle);
        titleCol.add(Box.createVerticalStrut(3));
        titleCol.add(welcomeSubtitle);
        header.add(titleCol, BorderLayout.CENTER);
        header.add(rateMealBtn, BorderLayout.EAST);

        metricsRow.setOpaque(false);
        metricsRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        metricsRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 120));

        menuCardsRow.setOpaque(false);
        menuCardsRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        recentPostsPanel.setOpaque(false);
        recentPostsPanel.setLayout(new BoxLayout(recentPostsPanel, BoxLayout.Y_AXIS));
        recentPostsPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        banner.setAlignmentX(Component.LEFT_ALIGNMENT);
        banner.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));

        container.add(header);
        container.add(Box.createVerticalStrut(12));
        container.add(banner);
        container.add(Box.createVerticalStrut(10));
        container.add(metricsRow);
        container.add(Box.createVerticalStrut(22));
        container.add(sectionTitle("Today's Hostel Menu", "Quickly jump to rate any meal served today."));
        container.add(Box.createVerticalStrut(10));
        container.add(menuCardsRow);
        container.add(Box.createVerticalStrut(22));
        container.add(sectionTitle("Recent Hostel Community Feedback", "Open a thread to comment, reply, or show shared concern."));
        container.add(Box.createVerticalStrut(10));
        container.add(recentPostsPanel);

        add(UiHelpers.verticalScroll(container), BorderLayout.CENTER);
    }

    private JPanel sectionTitle(String title, String sub) {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel t = new JLabel(title);
        t.setFont(Theme.FONT_H2);
        t.setForeground(Theme.TEXT_PRIMARY);
        JLabel s = new JLabel(sub);
        s.setFont(Theme.FONT_SMALL);
        s.setForeground(Theme.TEXT_SECONDARY);
        p.add(t);
        p.add(s);
        return p;
    }

    @Override
    public void onShow() {
        banner.clear();
        controller.runAsync(
                () -> {
                    Student student = controller.getServices().getAuthService().requireApprovedStudent(null);
                    List<MealMenu> todayMenus = controller.getServices().getMenuService().getMenusForDate(LocalDate.now());
                    ReportSummary report = controller.getServices().getReportService().buildHostelReport(ReportFilter.all());
                    List<FeedbackService.PostView> feed = controller.getServices().getFeedbackService()
                            .listHostelFeed("", null, null, null, null, "NEWEST");
                    List<FeedbackService.PostView> myPosts = controller.getServices().getFeedbackService().listMyFeedback();
                    return new DashboardData(student, todayMenus, report, feed, myPosts);
                },
                this::render,
                err -> banner.showMessage(ToastBanner.Kind.ERROR, err.getMessage())
        );
    }

    private void render(DashboardData data) {
        String hostelName = controller.getHostelName(data.student().getHostelId());
        welcomeTitle.setText("Welcome, " + data.student().getFullName());
        welcomeSubtitle.setText("Verified Resident • " + hostelName + " • Local single-computer prototype");

        metricsRow.removeAll();
        String avgStr = data.report().totalFeedbackPosts() == 0
                ? "—"
                : String.format("%.2f / 5", data.report().overallAverageRating());
        metricsRow.add(UiHelpers.metricCard("Hostel Avg Rating", avgStr,
                "Sample size n = " + data.report().totalFeedbackPosts(), Theme.TEAL_DARK));
        metricsRow.add(UiHelpers.metricCard("Open Concerns", String.valueOf(data.report().openComplaintCount()),
                data.report().resolvedComplaintCount() + " resolved", Theme.AMBER_ACCENT));
        metricsRow.add(UiHelpers.metricCard("My Submissions", String.valueOf(data.myPosts().size()),
                "1 per meal slot", Theme.NAVY_SIDEBAR));
        metricsRow.add(UiHelpers.metricCard("Verified Residents", String.valueOf(data.report().approvedStudentsCount()),
                hostelName, Theme.SUCCESS_FG));

        menuCardsRow.removeAll();
        if (data.todayMenus().isEmpty()) {
            menuCardsRow.add(new EmptyStatePanel("No Menu Posted for Today",
                    "Your hostel administrator has not published today's menu yet. You can still submit feedback for today's meals.",
                    "Submit Meal Feedback",
                    () -> controller.navigate(ScreenId.FEEDBACK_FORM)));
        } else {
            for (MealMenu menu : data.todayMenus()) {
                RoundedPanel card = new RoundedPanel(new BorderLayout(0, 8));
                card.setBorder(new EmptyBorder(14, 16, 14, 16));

                JPanel top = new JPanel(new BorderLayout());
                top.setOpaque(false);
                JLabel mealLbl = new JLabel(menu.getMealType().getDisplayLabel());
                mealLbl.setFont(Theme.FONT_H3);
                mealLbl.setForeground(Theme.TEXT_PRIMARY);
                top.add(mealLbl, BorderLayout.WEST);
                top.add(StatusChip.teal(menu.getDate().toString()), BorderLayout.EAST);

                JLabel dishesLbl = new JLabel("<html>" + UiHelpers.escapeHtml(String.join(", ", menu.getDishes())) + "</html>");
                dishesLbl.setFont(Theme.FONT_BODY);
                dishesLbl.setForeground(Theme.TEXT_SECONDARY);

                RoundedButton rateBtn = new RoundedButton("Rate This Meal", RoundedButton.Variant.SECONDARY);
                rateBtn.addActionListener(e -> controller.openFeedbackFormForMeal(menu.getDate(), menu.getMealType()));

                card.add(top, BorderLayout.NORTH);
                card.add(dishesLbl, BorderLayout.CENTER);
                JPanel btnWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
                btnWrap.setOpaque(false);
                btnWrap.add(rateBtn);
                card.add(btnWrap, BorderLayout.SOUTH);
                menuCardsRow.add(card);
            }
        }

        recentPostsPanel.removeAll();
        if (data.feed().isEmpty()) {
            recentPostsPanel.add(new EmptyStatePanel("No Community Feedback Yet",
                    "Be the first verified resident in your hostel to share constructive meal feedback.",
                    "Write First Feedback",
                    () -> controller.navigate(ScreenId.FEEDBACK_FORM)));
        } else {
            int limit = Math.min(4, data.feed().size());
            for (int i = 0; i < limit; i++) {
                FeedbackService.PostView pv = data.feed().get(i);
                recentPostsPanel.add(CommunityFeedScreen.buildCompactFeedCard(pv, controller));
                recentPostsPanel.add(Box.createVerticalStrut(10));
            }
            RoundedButton viewAllBtn = new RoundedButton("Open Full Community Feed", RoundedButton.Variant.GHOST);
            viewAllBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
            viewAllBtn.addActionListener(e -> controller.navigate(ScreenId.COMMUNITY_FEED));
            recentPostsPanel.add(viewAllBtn);
        }

        container.revalidate();
        container.repaint();
    }

    private record DashboardData(
            Student student,
            List<MealMenu> todayMenus,
            ReportSummary report,
            List<FeedbackService.PostView> feed,
            List<FeedbackService.PostView> myPosts
    ) {
    }
}
