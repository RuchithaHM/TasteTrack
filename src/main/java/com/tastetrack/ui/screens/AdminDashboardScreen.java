package com.tastetrack.ui.screens;

import com.tastetrack.model.Admin;
import com.tastetrack.model.Comment;
import com.tastetrack.reporting.ReportFilter;
import com.tastetrack.reporting.ReportSummary;
import com.tastetrack.service.ModerationService;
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
import java.util.List;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;

/**
 * Screen 10: Hostel Administrator Dashboard with low-rated meal alerts & quick moderation metrics.
 */
public class AdminDashboardScreen extends BaseScreen {
    private final JPanel container = new JPanel();
    private final ToastBanner banner = new ToastBanner();
    private final JLabel subtitleLabel = new JLabel();
    private final JPanel metricsRow = new JPanel(new GridLayout(1, 4, 14, 0));
    private final JPanel alertsPanel = new JPanel();

    public AdminDashboardScreen(AppController controller) {
        super(controller);

        container.setLayout(new BoxLayout(container, BoxLayout.Y_AXIS));
        container.setBackground(Theme.CANVAS_BG);
        container.setBorder(new EmptyBorder(Theme.PADDING_PAGE, Theme.PADDING_PAGE, Theme.PADDING_PAGE, Theme.PADDING_PAGE));

        RoundedButton verifyShortcut = new RoundedButton("Verify Pending Students", RoundedButton.Variant.PRIMARY);
        verifyShortcut.addActionListener(e -> controller.navigate(ScreenId.STUDENT_VERIFICATION));

        JPanel header = new JPanel(new BorderLayout(12, 4));
        header.setOpaque(false);
        header.setAlignmentX(Component.LEFT_ALIGNMENT);
        header.setMaximumSize(new Dimension(Integer.MAX_VALUE, 68));

        JPanel titleCol = new JPanel();
        titleCol.setOpaque(false);
        titleCol.setLayout(new BoxLayout(titleCol, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Hostel Administrator Dashboard");
        title.setFont(Theme.FONT_HERO);
        title.setForeground(Theme.TEXT_PRIMARY);
        subtitleLabel.setFont(Theme.FONT_BODY);
        subtitleLabel.setForeground(Theme.TEXT_SECONDARY);
        titleCol.add(title);
        titleCol.add(Box.createVerticalStrut(3));
        titleCol.add(subtitleLabel);
        header.add(titleCol, BorderLayout.CENTER);
        header.add(verifyShortcut, BorderLayout.EAST);

        metricsRow.setOpaque(false);
        metricsRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        metricsRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 120));

        alertsPanel.setOpaque(false);
        alertsPanel.setLayout(new BoxLayout(alertsPanel, BoxLayout.Y_AXIS));
        alertsPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        banner.setAlignmentX(Component.LEFT_ALIGNMENT);
        banner.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));

        container.add(header);
        container.add(Box.createVerticalStrut(10));
        container.add(banner);
        container.add(Box.createVerticalStrut(10));
        container.add(metricsRow);
        container.add(Box.createVerticalStrut(22));
        container.add(buildQuickLinksRow());
        container.add(Box.createVerticalStrut(22));

        JLabel alertsHeading = new JLabel("Low-Rated Meal Alerts (Configurable Threshold)");
        alertsHeading.setFont(Theme.FONT_H2);
        alertsHeading.setForeground(Theme.TEXT_PRIMARY);
        alertsHeading.setAlignmentX(Component.LEFT_ALIGNMENT);
        container.add(alertsHeading);
        container.add(Box.createVerticalStrut(10));
        container.add(alertsPanel);

        add(UiHelpers.verticalScroll(container), BorderLayout.CENTER);
    }

    private JPanel buildQuickLinksRow() {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        row.setOpaque(false);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);

        RoundedButton b1 = new RoundedButton("Manage Resident Register", RoundedButton.Variant.SECONDARY);
        b1.addActionListener(e -> controller.navigate(ScreenId.RESIDENT_REGISTER));
        RoundedButton b2 = new RoundedButton("Update Daily Menu", RoundedButton.Variant.SECONDARY);
        b2.addActionListener(e -> controller.navigate(ScreenId.DAILY_MENU));
        RoundedButton b3 = new RoundedButton("Respond & Moderate", RoundedButton.Variant.SECONDARY);
        b3.addActionListener(e -> controller.navigate(ScreenId.FEEDBACK_MODERATION));
        RoundedButton b4 = new RoundedButton("View Full Reports", RoundedButton.Variant.SECONDARY);
        b4.addActionListener(e -> controller.navigate(ScreenId.REPORTS));

        row.add(b1);
        row.add(b2);
        row.add(b3);
        row.add(b4);
        return row;
    }

    @Override
    public void onShow() {
        banner.clear();
        controller.runAsync(
                () -> new AdminDashData(
                        controller.getServices().getAuthService().getLoggedInAdmin(),
                        controller.getServices().getReportService().buildHostelReport(ReportFilter.all()),
                        controller.getServices().getModerationService().getLowRatedMealAlerts(),
                        controller.getServices().getModerationService().listReportedCommentsForAdmin(),
                        controller.getServices().getModerationService().getConfig().getLowRatedMealThreshold()
                ),
                this::render,
                err -> banner.showMessage(ToastBanner.Kind.ERROR, err.getMessage())
        );
    }

    private void render(AdminDashData data) {
        String hostelName = controller.getHostelName(data.admin().getHostelId());
        subtitleLabel.setText("Signed in as " + data.admin().getFullName()
                + "  •  Assigned Hostel: " + hostelName + "  •  Low-rating alert threshold ≤ "
                + String.format("%.2f", data.threshold()));

        metricsRow.removeAll();
        metricsRow.add(UiHelpers.metricCard("Pending Verifications",
                String.valueOf(data.report().pendingVerificationCount()),
                "In-person check required", Theme.AMBER_ACCENT));
        metricsRow.add(UiHelpers.metricCard("Approved Residents",
                String.valueOf(data.report().approvedStudentsCount()),
                hostelName, Theme.SUCCESS_FG));
        metricsRow.add(UiHelpers.metricCard("Open Complaints",
                String.valueOf(data.report().openComplaintCount()),
                data.report().resolvedComplaintCount() + " resolved", Theme.DANGER_PRIMARY));
        long unresolvedReports = data.reportedComments().stream().filter(c -> c.isReported() && !c.isHiddenByModerator()).count();
        metricsRow.add(UiHelpers.metricCard("Flagged Comments",
                String.valueOf(unresolvedReports),
                "Awaiting moderation", Theme.NAVY_SIDEBAR));

        alertsPanel.removeAll();
        if (data.alerts().isEmpty()) {
            alertsPanel.add(new EmptyStatePanel("No Low-Rated Meals Flagged",
                    "No meal slot currently falls at or below your threshold (" + String.format("%.2f", data.threshold()) + ").",
                    "Adjust Threshold in Settings",
                    () -> controller.navigate(ScreenId.PROFILE_SETTINGS)));
        } else {
            for (ModerationService.LowRatedMealAlert alert : data.alerts()) {
                RoundedPanel card = new RoundedPanel(new BorderLayout(10, 0));
                card.setBorder(new EmptyBorder(12, 16, 12, 16));
                card.setAlignmentX(Component.LEFT_ALIGNMENT);
                card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 70));

                JLabel lbl = new JLabel(alert.date() + " • " + alert.mealType().getDisplayLabel()
                        + "  —  Average Overall Rating: " + String.format("%.2f / 5", alert.averageOverall())
                        + "  (n = " + alert.sampleSize() + ")");
                lbl.setFont(Theme.FONT_BODY_BOLD);
                lbl.setForeground(Theme.TEXT_PRIMARY);

                JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
                right.setOpaque(false);
                right.add(new StatusChip("Low Rating Alert", Theme.DANGER_BG, Theme.DANGER_FG));
                RoundedButton inspectBtn = new RoundedButton("Inspect & Respond", RoundedButton.Variant.PRIMARY);
                inspectBtn.addActionListener(e -> controller.navigate(ScreenId.FEEDBACK_MODERATION));
                right.add(inspectBtn);

                card.add(lbl, BorderLayout.CENTER);
                card.add(right, BorderLayout.EAST);
                alertsPanel.add(card);
                alertsPanel.add(Box.createVerticalStrut(8));
            }
        }

        container.revalidate();
        container.repaint();
    }

    private record AdminDashData(
            Admin admin,
            ReportSummary report,
            List<ModerationService.LowRatedMealAlert> alerts,
            List<Comment> reportedComments,
            double threshold
    ) {
    }
}
