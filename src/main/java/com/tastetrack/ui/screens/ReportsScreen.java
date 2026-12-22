package com.tastetrack.ui.screens;

import com.tastetrack.model.MealType;
import com.tastetrack.reporting.PostSummaryRow;
import com.tastetrack.reporting.ReportFilter;
import com.tastetrack.reporting.ReportSummary;
import com.tastetrack.reporting.TagCount;
import com.tastetrack.ui.AppController;
import com.tastetrack.ui.Theme;
import com.tastetrack.ui.components.EmptyStatePanel;
import com.tastetrack.ui.components.RoundedButton;
import com.tastetrack.ui.components.RoundedPanel;
import com.tastetrack.ui.components.SimpleChartsPanel;
import com.tastetrack.ui.components.StatusChip;
import com.tastetrack.ui.components.ToastBanner;
import com.tastetrack.ui.components.UiHelpers;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.io.File;
import java.time.LocalDate;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;

/**
 * Screen 14: Reports Dashboard with Java2D charts, category averages (with sample sizes),
 * most-supported concerns, top complaint tags, daily/weekly trends, date/meal filters, and CSV export.
 */
public class ReportsScreen extends BaseScreen {
    private final JPanel container = new JPanel();
    private final ToastBanner banner = new ToastBanner();
    private final JTextField fromDateField = UiHelpers.createTextField(10);
    private final JTextField toDateField = UiHelpers.createTextField(10);
    private final JComboBox<Object> mealCombo = new JComboBox<>();
    private final JComboBox<String> trendModeCombo = new JComboBox<>(new String[]{"Daily Trend", "Weekly Trend"});

    private final JPanel metricsGrid = new JPanel(new GridLayout(1, 5, 12, 0));
    private final SimpleChartsPanel.CategoryBarChart categoryChart = new SimpleChartsPanel.CategoryBarChart();
    private final SimpleChartsPanel.TrendLineChart trendChart = new SimpleChartsPanel.TrendLineChart();
    private final JPanel tagsPanel = new JPanel();
    private final JPanel supportedPanel = new JPanel();

    private ReportSummary currentSummary;
    private ReportFilter currentFilter = ReportFilter.all();

    public ReportsScreen(AppController controller) {
        super(controller);

        mealCombo.addItem("All Meals");
        for (MealType m : MealType.values()) mealCombo.addItem(m);
        UiHelpers.styleComboBox(mealCombo);
        UiHelpers.styleComboBox(trendModeCombo);
        trendModeCombo.addActionListener(e -> updateTrendChart());

        container.setLayout(new BoxLayout(container, BoxLayout.Y_AXIS));
        container.setBackground(Theme.CANVAS_BG);
        container.setBorder(new EmptyBorder(Theme.PADDING_PAGE, Theme.PADDING_PAGE, Theme.PADDING_PAGE, Theme.PADDING_PAGE));

        RoundedButton exportBtn = new RoundedButton("Export Report CSV", RoundedButton.Variant.AMBER);
        exportBtn.addActionListener(e -> exportCsv());

        JPanel filterBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        filterBar.setOpaque(false);
        filterBar.setAlignmentX(Component.LEFT_ALIGNMENT);
        filterBar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        RoundedButton applyBtn = new RoundedButton("Apply Filters", RoundedButton.Variant.PRIMARY);
        applyBtn.addActionListener(e -> loadReport());
        RoundedButton clearBtn = new RoundedButton("Clear", RoundedButton.Variant.SECONDARY);
        clearBtn.addActionListener(e -> {
            fromDateField.setText("");
            toDateField.setText("");
            mealCombo.setSelectedIndex(0);
            loadReport();
        });
        filterBar.add(UiHelpers.fieldLabel("From (YYYY-MM-DD):"));
        filterBar.add(fromDateField);
        filterBar.add(UiHelpers.fieldLabel("To:"));
        filterBar.add(toDateField);
        filterBar.add(UiHelpers.fieldLabel("Meal:"));
        filterBar.add(mealCombo);
        filterBar.add(applyBtn);
        filterBar.add(clearBtn);

        metricsGrid.setOpaque(false);
        metricsGrid.setAlignmentX(Component.LEFT_ALIGNMENT);
        metricsGrid.setMaximumSize(new Dimension(Integer.MAX_VALUE, 120));

        JPanel chartsRow = new JPanel(new GridLayout(1, 2, 16, 0));
        chartsRow.setOpaque(false);
        chartsRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        chartsRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 290));

        RoundedPanel catCard = new RoundedPanel(new BorderLayout(0, 8));
        catCard.setBorder(new EmptyBorder(14, 16, 14, 16));
        JLabel catTitle = new JLabel("Category-Wise Rating Averages (Original Feedback Only)");
        catTitle.setFont(Theme.FONT_H3);
        catCard.add(catTitle, BorderLayout.NORTH);
        catCard.add(categoryChart, BorderLayout.CENTER);

        RoundedPanel trendCard = new RoundedPanel(new BorderLayout(0, 8));
        trendCard.setBorder(new EmptyBorder(14, 16, 14, 16));
        JPanel trendHead = new JPanel(new BorderLayout());
        trendHead.setOpaque(false);
        JLabel trTitle = new JLabel("Overall Rating Trend");
        trTitle.setFont(Theme.FONT_H3);
        trendHead.add(trTitle, BorderLayout.WEST);
        trendHead.add(trendModeCombo, BorderLayout.EAST);
        trendCard.add(trendHead, BorderLayout.NORTH);
        trendCard.add(trendChart, BorderLayout.CENTER);

        chartsRow.add(catCard);
        chartsRow.add(trendCard);

        JPanel bottomRow = new JPanel(new GridLayout(1, 2, 16, 0));
        bottomRow.setOpaque(false);
        bottomRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        tagsPanel.setOpaque(false);
        tagsPanel.setLayout(new BoxLayout(tagsPanel, BoxLayout.Y_AXIS));
        supportedPanel.setOpaque(false);
        supportedPanel.setLayout(new BoxLayout(supportedPanel, BoxLayout.Y_AXIS));

        RoundedPanel tagsCard = new RoundedPanel(new BorderLayout(0, 10));
        tagsCard.setBorder(new EmptyBorder(16, 18, 16, 18));
        JLabel tagsTitle = new JLabel("Most Frequent Complaint Tags");
        tagsTitle.setFont(Theme.FONT_H3);
        tagsCard.add(tagsTitle, BorderLayout.NORTH);
        tagsCard.add(tagsPanel, BorderLayout.CENTER);

        RoundedPanel supCard = new RoundedPanel(new BorderLayout(0, 10));
        supCard.setBorder(new EmptyBorder(16, 18, 16, 18));
        JLabel supTitle = new JLabel("Most-Supported Concerns");
        supTitle.setFont(Theme.FONT_H3);
        supCard.add(supTitle, BorderLayout.NORTH);
        supCard.add(supportedPanel, BorderLayout.CENTER);

        bottomRow.add(tagsCard);
        bottomRow.add(supCard);

        banner.setAlignmentX(Component.LEFT_ALIGNMENT);
        banner.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));

        container.add(UiHelpers.pageHeader("Hostel Food Quality Reports",
                "Averages are computed strictly from original feedback posts (comments and supports never inflate or skew ratings).", exportBtn));
        container.add(Box.createVerticalStrut(10));
        container.add(banner);
        container.add(Box.createVerticalStrut(8));
        container.add(filterBar);
        container.add(Box.createVerticalStrut(14));
        container.add(metricsGrid);
        container.add(Box.createVerticalStrut(16));
        container.add(chartsRow);
        container.add(Box.createVerticalStrut(16));
        container.add(bottomRow);

        add(UiHelpers.verticalScroll(container), BorderLayout.CENTER);
    }

    private void loadReport() {
        banner.clear();
        LocalDate from = null;
        LocalDate to = null;
        try {
            if (!fromDateField.getText().trim().isEmpty()) from = LocalDate.parse(fromDateField.getText().trim());
            if (!toDateField.getText().trim().isEmpty()) to = LocalDate.parse(toDateField.getText().trim());
        } catch (Exception ex) {
            banner.showMessage(ToastBanner.Kind.ERROR, "Dates must use YYYY-MM-DD format.");
            return;
        }
        MealType meal = mealCombo.getSelectedItem() instanceof MealType m ? m : null;
        ReportFilter filter = new ReportFilter(from, to, meal);
        this.currentFilter = filter;

        controller.runAsync(
                () -> controller.getServices().getReportService().buildHostelReport(filter),
                this::renderReport,
                err -> banner.showMessage(ToastBanner.Kind.ERROR, err.getMessage())
        );
    }

    private void renderReport(ReportSummary summary) {
        this.currentSummary = summary;
        metricsGrid.removeAll();

        int n = summary.totalFeedbackPosts();
        String avgStr = n == 0 ? "—" : String.format("%.2f / 5", summary.overallAverageRating());

        metricsGrid.add(UiHelpers.metricCard("Approved Students", String.valueOf(summary.approvedStudentsCount()),
                "Verified residents", Theme.SUCCESS_FG));
        metricsGrid.add(UiHelpers.metricCard("Pending Requests", String.valueOf(summary.pendingVerificationCount()),
                "Awaiting admin check", Theme.AMBER_ACCENT));
        metricsGrid.add(UiHelpers.metricCard("Feedback Posts", String.valueOf(n),
                "Sample size n = " + n, Theme.NAVY_SIDEBAR));
        metricsGrid.add(UiHelpers.metricCard("Overall Rating", avgStr,
                "n = " + n + "  •  " + summary.adminResponseCount() + " admin responses", Theme.TEAL_DARK));
        metricsGrid.add(UiHelpers.metricCard("Complaints", summary.openComplaintCount() + " Open",
                summary.resolvedComplaintCount() + " Resolved", Theme.DANGER_PRIMARY));

        categoryChart.setAverages(summary.categoryAverages());
        updateTrendChart();

        tagsPanel.removeAll();
        if (summary.topComplaintTags().isEmpty()) {
            tagsPanel.add(new EmptyStatePanel("No Complaint Tags Recorded",
                    "Complaint tag counts will appear here once posts with tags are submitted.", null, null));
        } else {
            for (TagCount tc : summary.topComplaintTags()) {
                JPanel row = new JPanel(new BorderLayout());
                row.setOpaque(false);
                row.setBorder(new EmptyBorder(4, 0, 4, 0));
                row.add(StatusChip.neutral(tc.tag().getDisplayLabel()), BorderLayout.WEST);
                JLabel countLbl = new JLabel(tc.count() + " post(s)");
                countLbl.setFont(Theme.FONT_BODY_BOLD);
                row.add(countLbl, BorderLayout.EAST);
                tagsPanel.add(row);
            }
        }

        supportedPanel.removeAll();
        if (summary.mostSupportedConcerns().isEmpty()) {
            supportedPanel.add(new EmptyStatePanel("No Feedback Posts Yet",
                    "Most-supported concerns will appear here.", null, null));
        } else {
            for (PostSummaryRow r : summary.mostSupportedConcerns()) {
                JPanel row = new JPanel(new BorderLayout(8, 2));
                row.setOpaque(false);
                row.setBorder(new EmptyBorder(6, 0, 6, 0));

                JLabel titleLbl = new JLabel("<html><b>" + UiHelpers.escapeHtml(r.title()) + "</b><br>"
                        + r.mealDate() + " • " + r.mealType().getDisplayLabel()
                        + " • Rating " + r.overallRating() + "/5 • " + r.status().getDisplayLabel() + "</html>");
                titleLbl.setFont(Theme.FONT_SMALL);

                JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
                right.setOpaque(false);
                right.add(StatusChip.amber(r.supportCount() + " supports"));
                RoundedButton viewBtn = new RoundedButton("Open", RoundedButton.Variant.GHOST);
                viewBtn.addActionListener(e -> controller.openPostDetail(r.postId()));
                right.add(viewBtn);

                row.add(titleLbl, BorderLayout.CENTER);
                row.add(right, BorderLayout.EAST);
                supportedPanel.add(row);
            }
        }

        container.revalidate();
        container.repaint();
    }

    private void updateTrendChart() {
        if (currentSummary == null) return;
        boolean weekly = trendModeCombo.getSelectedIndex() == 1;
        trendChart.setPoints(weekly ? currentSummary.weeklyTrends() : currentSummary.dailyTrends());
    }

    private void exportCsv() {
        if (currentSummary == null) {
            banner.showMessage(ToastBanner.Kind.WARNING, "Load a report first before exporting.");
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("tastetrack-report.csv"));
        chooser.setFileFilter(new FileNameExtensionFilter("CSV Files (*.csv)", "csv"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File file = chooser.getSelectedFile();
        controller.runAsync(
                () -> {
                    controller.getServices().getReportService().exportReportCsv(file.toPath(), currentSummary, currentFilter);
                    return file.getAbsolutePath();
                },
                path -> banner.showMessage(ToastBanner.Kind.SUCCESS, "Report exported cleanly to " + path),
                err -> banner.showMessage(ToastBanner.Kind.ERROR, err.getMessage())
        );
    }

    @Override
    public void onShow() {
        loadReport();
    }
}
