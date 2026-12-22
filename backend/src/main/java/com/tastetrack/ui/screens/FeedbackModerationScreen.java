package com.tastetrack.ui.screens;

import com.tastetrack.model.AuditEntry;
import com.tastetrack.model.Comment;
import com.tastetrack.model.ComplaintStatus;
import com.tastetrack.model.ComplaintTag;
import com.tastetrack.model.FeedbackPost;
import com.tastetrack.model.MealType;
import com.tastetrack.model.Student;
import com.tastetrack.service.FeedbackService;
import com.tastetrack.ui.AppController;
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
import java.util.List;
import java.util.Optional;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;

/**
 * Screen 13: Feedback Moderation, Official Response, Reported Comments Queue, and Audit Log.
 */
public class FeedbackModerationScreen extends BaseScreen {
    private final ToastBanner banner = new ToastBanner();
    private final JComboBox<Object> mealFilter = new JComboBox<>();
    private final JComboBox<Object> statusFilter = new JComboBox<>();
    private final JComboBox<Object> tagFilter = new JComboBox<>();
    private final JComboBox<String> sortCombo = new JComboBox<>(new String[]{"Most Supported", "Lowest Rated", "Newest First"});
    private final JPanel postsPanel = new JPanel();
    private final JPanel commentsPanel = new JPanel();
    private final JPanel auditPanel = new JPanel();

    public FeedbackModerationScreen(AppController controller) {
        super(controller);

        mealFilter.addItem("All Meals");
        for (MealType m : MealType.values()) mealFilter.addItem(m);
        statusFilter.addItem("All Statuses");
        for (ComplaintStatus s : ComplaintStatus.values()) statusFilter.addItem(s);
        tagFilter.addItem("All Tags");
        for (ComplaintTag t : ComplaintTag.values()) tagFilter.addItem(t);
        UiHelpers.styleComboBox(mealFilter);
        UiHelpers.styleComboBox(statusFilter);
        UiHelpers.styleComboBox(tagFilter);
        UiHelpers.styleComboBox(sortCombo);

        JPanel root = new JPanel();
        root.setLayout(new BoxLayout(root, BoxLayout.Y_AXIS));
        root.setBackground(Theme.CANVAS_BG);
        root.setBorder(new EmptyBorder(Theme.PADDING_PAGE, Theme.PADDING_PAGE, Theme.PADDING_PAGE, Theme.PADDING_PAGE));

        banner.setAlignmentX(Component.LEFT_ALIGNMENT);
        banner.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(Theme.FONT_BODY_BOLD);
        tabs.setAlignmentX(Component.LEFT_ALIGNMENT);

        tabs.addTab("Feedback & Responses", buildFeedbackTab());
        tabs.addTab("Reported Comments Queue", UiHelpers.verticalScroll(commentsPanel));
        tabs.addTab("Audit Log", UiHelpers.verticalScroll(auditPanel));

        commentsPanel.setOpaque(false);
        commentsPanel.setLayout(new BoxLayout(commentsPanel, BoxLayout.Y_AXIS));
        commentsPanel.setBorder(new EmptyBorder(12, 12, 12, 12));

        auditPanel.setOpaque(false);
        auditPanel.setLayout(new BoxLayout(auditPanel, BoxLayout.Y_AXIS));
        auditPanel.setBorder(new EmptyBorder(12, 12, 12, 12));

        root.add(UiHelpers.pageHeader("Feedback Moderation & Action",
                "Respond officially to resident concerns, resolve issues with action notes, and moderate reported comments.", null));
        root.add(Box.createVerticalStrut(10));
        root.add(banner);
        root.add(Box.createVerticalStrut(10));
        root.add(tabs);

        add(root, BorderLayout.CENTER);
    }

    private JPanel buildFeedbackTab() {
        JPanel tab = new JPanel(new BorderLayout(0, 10));
        tab.setOpaque(false);
        tab.setBorder(new EmptyBorder(12, 6, 6, 6));

        JPanel filterBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        filterBar.setOpaque(false);
        RoundedButton applyBtn = new RoundedButton("Filter", RoundedButton.Variant.PRIMARY);
        applyBtn.addActionListener(e -> loadAll());
        filterBar.add(mealFilter);
        filterBar.add(statusFilter);
        filterBar.add(tagFilter);
        filterBar.add(sortCombo);
        filterBar.add(applyBtn);

        postsPanel.setOpaque(false);
        postsPanel.setLayout(new BoxLayout(postsPanel, BoxLayout.Y_AXIS));

        tab.add(filterBar, BorderLayout.NORTH);
        tab.add(UiHelpers.verticalScroll(postsPanel), BorderLayout.CENTER);
        return tab;
    }

    private void loadAll() {
        banner.clear();
        MealType meal = mealFilter.getSelectedItem() instanceof MealType m ? m : null;
        ComplaintStatus status = statusFilter.getSelectedItem() instanceof ComplaintStatus s ? s : null;
        ComplaintTag tag = tagFilter.getSelectedItem() instanceof ComplaintTag t ? t : null;
        String sortKey = switch (sortCombo.getSelectedIndex()) {
            case 1 -> "LOWEST_RATED";
            case 2 -> "NEWEST";
            default -> "MOST_SUPPORTED";
        };

        controller.runAsync(
                () -> new ModerationData(
                        controller.getServices().getFeedbackService().listHostelFeed("", meal, status, tag, null, sortKey),
                        controller.getServices().getModerationService().listReportedCommentsForAdmin(),
                        controller.getServices().getModerationService().listAuditLogForAdmin()
                ),
                this::render,
                err -> banner.showMessage(ToastBanner.Kind.ERROR, err.getMessage())
        );
    }

    private void render(ModerationData data) {
        postsPanel.removeAll();
        if (data.posts().isEmpty()) {
            postsPanel.add(new EmptyStatePanel("No Feedback Matches Filters",
                    "Adjust your meal, status, or tag filter to inspect posts.", null, null));
        } else {
            for (FeedbackService.PostView pv : data.posts()) {
                postsPanel.add(buildModerationPostCard(pv));
                postsPanel.add(Box.createVerticalStrut(10));
            }
        }

        commentsPanel.removeAll();
        if (data.reportedComments().isEmpty()) {
            commentsPanel.add(new EmptyStatePanel("No Reported Comments",
                    "No comments have been flagged for moderation in your hostel.", null, null));
        } else {
            for (Comment c : data.reportedComments()) {
                commentsPanel.add(buildReportedCommentCard(c));
                commentsPanel.add(Box.createVerticalStrut(10));
            }
        }

        auditPanel.removeAll();
        if (data.auditLog().isEmpty()) {
            auditPanel.add(new EmptyStatePanel("No Audit Entries",
                    "Administrative and security actions will appear here.", null, null));
        } else {
            for (AuditEntry a : data.auditLog()) {
                RoundedPanel row = new RoundedPanel(new BorderLayout(8, 2));
                row.setBorder(new EmptyBorder(10, 14, 10, 14));
                row.setAlignmentX(Component.LEFT_ALIGNMENT);
                row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 74));

                JLabel top = new JLabel(a.getActionType().getDisplayLabel() + "  •  " + a.getActorName()
                        + "  •  " + UiHelpers.formatInstant(a.getTimestamp()));
                top.setFont(Theme.FONT_SMALL_BOLD);
                top.setForeground(Theme.TEAL_DARK);

                JLabel desc = new JLabel(a.getDetails() == null ? "" : a.getDetails());
                desc.setFont(Theme.FONT_BODY);
                desc.setForeground(Theme.TEXT_PRIMARY);

                row.add(top, BorderLayout.NORTH);
                row.add(desc, BorderLayout.CENTER);
                auditPanel.add(row);
                auditPanel.add(Box.createVerticalStrut(6));
            }
        }

        revalidate();
        repaint();
    }

    private RoundedPanel buildModerationPostCard(FeedbackService.PostView pv) {
        FeedbackPost p = pv.post();
        RoundedPanel card = new RoundedPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(14, 16, 14, 16));
        card.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel title = new JLabel(p.getTitle() + "  (" + p.getMealDate() + " • " + p.getMealType().getDisplayLabel() + ")");
        title.setFont(Theme.FONT_H3);
        title.setForeground(Theme.TEXT_PRIMARY);
        top.add(title, BorderLayout.WEST);
        top.add(StatusChip.forComplaintStatus(p.getStatus()), BorderLayout.EAST);

        JLabel meta = new JLabel("Public label: " + p.getPublicAuthorLabel()
                + "  •  Overall: " + p.getOverallRating() + "/5"
                + "  •  Supports: " + pv.supportCount()
                + "  •  Comments: " + pv.commentCount());
        meta.setFont(Theme.FONT_SMALL);
        meta.setForeground(Theme.TEXT_SECONDARY);
        meta.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel desc = new JLabel("<html><div style='width:680px;'>" + UiHelpers.escapeHtml(p.getDescription()) + "</div></html>");
        desc.setFont(Theme.FONT_BODY);
        desc.setAlignmentX(Component.LEFT_ALIGNMENT);

        // Response & status action rows (2 clean rows so controls never clip)
        JPanel actionBox = new JPanel();
        actionBox.setOpaque(false);
        actionBox.setLayout(new BoxLayout(actionBox, BoxLayout.Y_AXIS));
        actionBox.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel row1 = new JPanel(new BorderLayout(10, 0));
        row1.setOpaque(false);
        row1.setAlignmentX(Component.LEFT_ALIGNMENT);

        JComboBox<ComplaintStatus> targetStatus = new JComboBox<>(new ComplaintStatus[]{
                ComplaintStatus.ACKNOWLEDGED, ComplaintStatus.IN_PROGRESS, ComplaintStatus.RESOLVED
        });
        UiHelpers.styleComboBox(targetStatus);
        if (p.getStatus() == ComplaintStatus.ACKNOWLEDGED || p.getStatus() == ComplaintStatus.IN_PROGRESS) {
            targetStatus.setSelectedItem(p.getStatus());
        }

        JTextField noteField = UiHelpers.createTextField(28);
        noteField.setToolTipText("Required action note (mandatory before marking Resolved)");

        JPanel statusWrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        statusWrap.setOpaque(false);
        statusWrap.add(UiHelpers.fieldLabel("Target Status:"));
        statusWrap.add(targetStatus);
        statusWrap.add(UiHelpers.fieldLabel("Action Note:"));
        row1.add(statusWrap, BorderLayout.WEST);
        row1.add(noteField, BorderLayout.CENTER);

        JPanel row2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        row2.setOpaque(false);
        row2.setAlignmentX(Component.LEFT_ALIGNMENT);

        RoundedButton postRespBtn = new RoundedButton("Post Response & Update", RoundedButton.Variant.PRIMARY);
        postRespBtn.addActionListener(e -> {
            ComplaintStatus chosen = (ComplaintStatus) targetStatus.getSelectedItem();
            controller.runAsync(
                    () -> controller.getServices().getModerationService()
                            .postResponseAndUpdateStatus(p.getId(), chosen, noteField.getText()),
                    rsp -> {
                        banner.showMessage(ToastBanner.Kind.SUCCESS,
                                "Posted official response and updated status to " + rsp.getResultingStatus().getDisplayLabel() + ".");
                        loadAll();
                    },
                    err -> banner.showMessage(ToastBanner.Kind.ERROR, err.getMessage())
            );
        });

        RoundedButton openBtn = new RoundedButton("Open Thread", RoundedButton.Variant.SECONDARY);
        openBtn.addActionListener(e -> controller.openPostDetail(p.getId()));

        RoundedButton inspectAuthorBtn = new RoundedButton("Inspect Author (Admin)", RoundedButton.Variant.GHOST);
        inspectAuthorBtn.addActionListener(e -> controller.runAsync(
                () -> controller.getServices().getModerationService().resolveAuthorForAdmin(p),
                (Optional<Student> sOpt) -> {
                    String msg = sOpt.map(s -> "Author Student ID: " + s.getStudentId()
                            + "\nName: " + s.getFullName()
                            + "\nRoom: " + s.getRoomNumber()
                            + "\nPublicly Hidden: " + (p.isHideDisplayName() ? "Yes (Verified Resident)" : "No"))
                            .orElse("Author record not found.");
                    JOptionPane.showMessageDialog(this, msg, "Authorized Author Lookup", JOptionPane.INFORMATION_MESSAGE);
                },
                err -> banner.showMessage(ToastBanner.Kind.ERROR, err.getMessage())
        ));

        row2.add(postRespBtn);
        row2.add(openBtn);
        row2.add(inspectAuthorBtn);

        actionBox.add(row1);
        actionBox.add(row2);

        card.setTopAccentColor(p.getStatus() == ComplaintStatus.RESOLVED ? Theme.SUCCESS_FG
                : p.getStatus() == ComplaintStatus.REOPENED ? Theme.DANGER_PRIMARY : Theme.TEAL_PRIMARY);
        card.add(top);
        card.add(Box.createVerticalStrut(4));
        card.add(meta);
        card.add(Box.createVerticalStrut(6));
        card.add(desc);
        card.add(Box.createVerticalStrut(10));
        card.add(actionBox);
        return card;
    }

    private RoundedPanel buildReportedCommentCard(Comment c) {
        RoundedPanel card = new RoundedPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(14, 16, 14, 16));
        card.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel meta = new JLabel("Author: " + c.getPublicAuthorLabel() + "  •  Report Reason: "
                + (c.getReportReason() == null ? "—" : c.getReportReason()));
        meta.setFont(Theme.FONT_SMALL_BOLD);
        meta.setForeground(Theme.TEXT_PRIMARY);
        top.add(meta, BorderLayout.WEST);
        top.add(c.isHiddenByModerator()
                ? new StatusChip("Hidden", Theme.DANGER_BG, Theme.DANGER_FG)
                : new StatusChip("Reported", Theme.WARNING_BG, Theme.WARNING_FG), BorderLayout.EAST);

        JLabel body = new JLabel("<html><div style='width:680px;'>" + UiHelpers.escapeHtml(c.getBody()) + "</div></html>");
        body.setFont(Theme.FONT_BODY);
        body.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        btns.setOpaque(false);
        btns.setAlignmentX(Component.LEFT_ALIGNMENT);

        if (!c.isHiddenByModerator()) {
            RoundedButton hideBtn = new RoundedButton("Hide Abusive Content", RoundedButton.Variant.DANGER);
            hideBtn.addActionListener(e -> {
                String reason = JOptionPane.showInputDialog(this, "Enter moderation reason:", "Hide Comment", JOptionPane.WARNING_MESSAGE);
                if (reason == null) return;
                controller.runAsync(
                        () -> controller.getServices().getModerationService().hideComment(c.getId(), reason),
                        res -> {
                            banner.showMessage(ToastBanner.Kind.WARNING, "Comment hidden with moderation reason.");
                            loadAll();
                        },
                        err -> banner.showMessage(ToastBanner.Kind.ERROR, err.getMessage())
                );
            });
            btns.add(hideBtn);
        }

        RoundedButton unhideBtn = new RoundedButton(
                c.isHiddenByModerator() ? "Restore Comment" : "Dismiss Report", RoundedButton.Variant.SECONDARY);
        unhideBtn.addActionListener(e -> controller.runAsync(
                () -> controller.getServices().getModerationService().unhideComment(c.getId(), "Reviewed by admin"),
                res -> {
                    banner.showMessage(ToastBanner.Kind.SUCCESS, "Comment report cleared / restored.");
                    loadAll();
                },
                err -> banner.showMessage(ToastBanner.Kind.ERROR, err.getMessage())
        ));
        btns.add(unhideBtn);

        card.add(top);
        card.add(Box.createVerticalStrut(6));
        card.add(body);
        card.add(Box.createVerticalStrut(8));
        card.add(btns);
        return card;
    }

    @Override
    public void onShow() {
        loadAll();
    }

    private record ModerationData(List<FeedbackService.PostView> posts, List<Comment> reportedComments, List<AuditEntry> auditLog) {
    }
}
