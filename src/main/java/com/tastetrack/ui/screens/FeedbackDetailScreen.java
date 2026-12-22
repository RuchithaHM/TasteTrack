package com.tastetrack.ui.screens;

import com.tastetrack.model.AdminResponse;
import com.tastetrack.model.Comment;
import com.tastetrack.model.ComplaintStatus;
import com.tastetrack.model.FeedbackPost;
import com.tastetrack.model.Student;
import com.tastetrack.model.UserSession;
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
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.border.EmptyBorder;

/**
 * Screen 8: Feedback Detail with threaded comments, replies, support voting,
 * comment edit/delete/report, admin action history, and recurrence reporting.
 */
public class FeedbackDetailScreen extends BaseScreen {
    private final JPanel container = new JPanel();
    private final ToastBanner banner = new ToastBanner();
    private final JPanel contentPanel = new JPanel();

    public FeedbackDetailScreen(AppController controller) {
        super(controller);

        container.setLayout(new BoxLayout(container, BoxLayout.Y_AXIS));
        container.setBackground(Theme.CANVAS_BG);
        container.setBorder(new EmptyBorder(Theme.PADDING_PAGE, Theme.PADDING_PAGE, Theme.PADDING_PAGE, Theme.PADDING_PAGE));

        RoundedButton backBtn = new RoundedButton("Back to Community Feed", RoundedButton.Variant.SECONDARY);
        backBtn.addActionListener(e -> controller.navigate(ScreenId.COMMUNITY_FEED));

        banner.setAlignmentX(Component.LEFT_ALIGNMENT);
        banner.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));

        contentPanel.setOpaque(false);
        contentPanel.setLayout(new BoxLayout(contentPanel, BoxLayout.Y_AXIS));
        contentPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        container.add(UiHelpers.pageHeader("Feedback Discussion & Action History",
                "Review meal ratings, official administrative updates, and resident replies.", backBtn));
        container.add(Box.createVerticalStrut(10));
        container.add(banner);
        container.add(Box.createVerticalStrut(10));
        container.add(contentPanel);

        add(UiHelpers.verticalScroll(container), BorderLayout.CENTER);
    }

    @Override
    public void onShow() {
        banner.clear();
        String postId = controller.getSelectedPostId();
        if (postId == null || postId.isBlank()) {
            contentPanel.removeAll();
            contentPanel.add(new EmptyStatePanel("No Feedback Post Selected",
                    "Pick any feedback card from the Community Feed to view details and discussion.",
                    "Go to Community Feed",
                    () -> controller.navigate(ScreenId.COMMUNITY_FEED)));
            container.revalidate();
            container.repaint();
            return;
        }
        controller.runAsync(
                () -> controller.getServices().getFeedbackService().getPostDetail(postId),
                this::renderDetail,
                err -> banner.showMessage(ToastBanner.Kind.ERROR, err.getMessage())
        );
    }

    private void renderDetail(FeedbackService.PostDetail detail) {
        contentPanel.removeAll();
        FeedbackService.PostView pv = detail.postView();
        FeedbackPost p = pv.post();
        UserSession session = controller.getServices().getAuthService().getCurrentSession();
        boolean isStudent = session != null && session.isStudent();
        boolean isAdmin = session != null && session.isAdmin();

        // Main Post Card
        RoundedPanel postCard = new RoundedPanel();
        postCard.setLayout(new BoxLayout(postCard, BoxLayout.Y_AXIS));
        postCard.setBorder(new EmptyBorder(20, 22, 20, 22));
        postCard.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel chips = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        chips.setOpaque(false);
        chips.setAlignmentX(Component.LEFT_ALIGNMENT);
        chips.add(StatusChip.forComplaintStatus(p.getStatus()));
        chips.add(StatusChip.teal(p.getMealDate() + " • " + p.getMealType().getDisplayLabel()));
        if (p.getSelectedDish() != null && !p.getSelectedDish().isBlank()) {
            chips.add(StatusChip.neutral("Dish: " + p.getSelectedDish()));
        }
        if (p.isPositiveFeedback()) {
            chips.add(StatusChip.amber("Positive Feedback"));
        }

        JLabel title = new JLabel(p.getTitle());
        title.setFont(Theme.FONT_H1);
        title.setForeground(Theme.TEXT_PRIMARY);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel meta = new JLabel("Posted by " + p.getPublicAuthorLabel() + "  •  Created " + UiHelpers.formatInstant(p.getCreatedAt())
                + "  •  Last updated " + UiHelpers.formatInstant(p.getUpdatedAt()));
        meta.setFont(Theme.FONT_SMALL);
        meta.setForeground(Theme.TEXT_SECONDARY);
        meta.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel desc = new JLabel("<html><div style='width:720px;'>" + UiHelpers.escapeHtml(p.getDescription()) + "</div></html>");
        desc.setFont(Theme.FONT_BODY);
        desc.setForeground(Theme.TEXT_PRIMARY);
        desc.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel ratingsLine = new JLabel(String.format(
                "Ratings — Taste: %d/5  |  Quality: %d/5  |  Quantity: %d/5  |  Hygiene: %d/5  |  Overall: %d/5",
                p.getTasteRating(), p.getQualityRating(), p.getQuantityRating(), p.getHygieneRating(), p.getOverallRating()));
        ratingsLine.setFont(Theme.FONT_BODY_BOLD);
        ratingsLine.setForeground(Theme.TEAL_DARK);
        ratingsLine.setAlignmentX(Component.LEFT_ALIGNMENT);

        postCard.add(chips);
        postCard.add(Box.createVerticalStrut(10));
        postCard.add(title);
        postCard.add(Box.createVerticalStrut(4));
        postCard.add(meta);
        postCard.add(Box.createVerticalStrut(12));
        postCard.add(desc);
        postCard.add(Box.createVerticalStrut(12));
        postCard.add(ratingsLine);

        if (p.getRecurrenceNote() != null && !p.getRecurrenceNote().isBlank()) {
            postCard.add(Box.createVerticalStrut(8));
            JLabel recLbl = new JLabel("<html><b>Recurrence Reported:</b> " + UiHelpers.escapeHtml(p.getRecurrenceNote()) + "</html>");
            recLbl.setFont(Theme.FONT_SMALL_BOLD);
            recLbl.setForeground(Theme.DANGER_FG);
            recLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
            postCard.add(recLbl);
        }

        // Action row on post
        JPanel actionRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
        actionRow.setOpaque(false);
        actionRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel supportInfo = new JLabel("Shared concern supports: " + pv.supportCount()
                + " (supports do not alter food ratings)");
        supportInfo.setFont(Theme.FONT_SMALL_BOLD);
        supportInfo.setForeground(Theme.TEXT_SECONDARY);
        actionRow.add(supportInfo);

        if (isStudent && !pv.authoredByCurrentUser()) {
            RoundedButton supBtn = new RoundedButton(
                    pv.supportedByCurrentUser() ? "Remove Support" : "Support Concern",
                    pv.supportedByCurrentUser() ? RoundedButton.Variant.AMBER : RoundedButton.Variant.PRIMARY);
            supBtn.addActionListener(e -> controller.runAsync(
                    () -> controller.getServices().getFeedbackService().toggleSupport(p.getId()),
                    res -> onShow(),
                    err -> banner.showMessage(ToastBanner.Kind.ERROR, err.getMessage())
            ));
            actionRow.add(supBtn);
        }
        if (isStudent && pv.authoredByCurrentUser()) {
            RoundedButton editMyPostBtn = new RoundedButton("Edit My Feedback", RoundedButton.Variant.SECONDARY);
            editMyPostBtn.addActionListener(e -> controller.openFeedbackFormForMeal(p.getMealDate(), p.getMealType()));
            actionRow.add(editMyPostBtn);
        }
        if (isStudent && p.getStatus() == ComplaintStatus.RESOLVED) {
            RoundedButton recurBtn = new RoundedButton("Report Issue Recurred", RoundedButton.Variant.DANGER);
            recurBtn.addActionListener(e -> promptRecurrence(p.getId()));
            actionRow.add(recurBtn);
        }
        if (isAdmin) {
            RoundedButton moderateBtn = new RoundedButton("Respond / Update Status", RoundedButton.Variant.PRIMARY);
            moderateBtn.addActionListener(e -> controller.navigate(ScreenId.FEEDBACK_MODERATION));
            actionRow.add(moderateBtn);
        }

        postCard.add(Box.createVerticalStrut(10));
        postCard.add(actionRow);
        contentPanel.add(postCard);
        contentPanel.add(Box.createVerticalStrut(18));

        // Administrative Action History
        contentPanel.add(buildActionHistoryPanel(detail.adminResponses()));
        contentPanel.add(Box.createVerticalStrut(18));

        // Comments & Replies Section
        contentPanel.add(buildCommentsSection(p, detail.comments(), session));

        container.revalidate();
        container.repaint();
    }

    private JPanel buildActionHistoryPanel(List<AdminResponse> responses) {
        RoundedPanel card = new RoundedPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(16, 20, 16, 20));
        card.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel header = new JLabel("Official Administrative Action History (" + responses.size() + ")");
        header.setFont(Theme.FONT_H2);
        header.setForeground(Theme.TEXT_PRIMARY);
        header.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(header);
        card.add(Box.createVerticalStrut(8));

        if (responses.isEmpty()) {
            JLabel none = new JLabel("No official administrative action notes recorded yet.");
            none.setFont(Theme.FONT_BODY);
            none.setForeground(Theme.TEXT_SECONDARY);
            none.setAlignmentX(Component.LEFT_ALIGNMENT);
            card.add(none);
        } else {
            for (AdminResponse r : responses) {
                RoundedPanel item = new RoundedPanel(new BorderLayout(0, 4), 8);
                item.setElevated(false);
                item.setBackground(Theme.TEAL_SOFT);
                item.setBorderColor(Theme.TEAL_PRIMARY);
                item.setBorder(new EmptyBorder(10, 12, 10, 12));
                item.setAlignmentX(Component.LEFT_ALIGNMENT);

                JPanel top = new JPanel(new BorderLayout());
                top.setOpaque(false);
                JLabel who = new JLabel(r.getAdminName() + " (Hostel Admin) • " + UiHelpers.formatInstant(r.getCreatedAt()));
                who.setFont(Theme.FONT_SMALL_BOLD);
                who.setForeground(Theme.TEAL_DARK);
                top.add(who, BorderLayout.WEST);
                top.add(StatusChip.forComplaintStatus(r.getResultingStatus()), BorderLayout.EAST);

                JLabel msg = new JLabel("<html><div style='width:680px;'>" + UiHelpers.escapeHtml(r.getMessage()) + "</div></html>");
                msg.setFont(Theme.FONT_BODY);
                msg.setForeground(Theme.TEXT_PRIMARY);

                item.add(top, BorderLayout.NORTH);
                item.add(msg, BorderLayout.CENTER);
                card.add(item);
                card.add(Box.createVerticalStrut(8));
            }
        }
        return card;
    }

    private JPanel buildCommentsSection(FeedbackPost post, List<Comment> comments, UserSession session) {
        RoundedPanel card = new RoundedPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(16, 20, 16, 20));
        card.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel header = new JLabel("Resident Discussion Thread (" + comments.size() + ")");
        header.setFont(Theme.FONT_H2);
        header.setForeground(Theme.TEXT_PRIMARY);
        header.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(header);
        card.add(Box.createVerticalStrut(4));
        card.add(UiHelpers.helperText("Reminder: Do not include phone numbers, room numbers, or personal details in comments."));
        card.add(Box.createVerticalStrut(10));

        if (session != null && session.isStudent()) {
            JTextArea commentArea = UiHelpers.createTextArea(3, 30);
            JCheckBox hideNameCb = new JCheckBox("Post comment as \"Verified Resident\" (admins can still identify author)");
            hideNameCb.setOpaque(false);
            hideNameCb.setFont(Theme.FONT_SMALL);
            hideNameCb.setAlignmentX(Component.LEFT_ALIGNMENT);

            RoundedButton postCommentBtn = new RoundedButton("Post Comment", RoundedButton.Variant.PRIMARY);
            postCommentBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
            postCommentBtn.addActionListener(e -> controller.runAsync(
                    () -> controller.getServices().getFeedbackService()
                            .addComment(post.getId(), null, commentArea.getText(), hideNameCb.isSelected()),
                    saved -> onShow(),
                    err -> banner.showMessage(ToastBanner.Kind.ERROR, err.getMessage())
            ));

            card.add(UiHelpers.wrapTextArea(commentArea));
            card.add(Box.createVerticalStrut(6));
            card.add(hideNameCb);
            card.add(Box.createVerticalStrut(6));
            card.add(postCommentBtn);
            card.add(Box.createVerticalStrut(14));
        }

        // Group replies under top-level comments
        List<Comment> topLevel = new ArrayList<>();
        Map<String, List<Comment>> repliesMap = new LinkedHashMap<>();
        for (Comment c : comments) {
            if (c.getParentCommentId() == null) {
                topLevel.add(c);
            } else {
                repliesMap.computeIfAbsent(c.getParentCommentId(), k -> new ArrayList<>()).add(c);
            }
        }

        if (topLevel.isEmpty()) {
            JLabel none = new JLabel("No comments yet. Start a respectful discussion below.");
            none.setFont(Theme.FONT_BODY);
            none.setForeground(Theme.TEXT_SECONDARY);
            none.setAlignmentX(Component.LEFT_ALIGNMENT);
            card.add(none);
        } else {
            for (Comment c : topLevel) {
                card.add(buildCommentCard(post, c, false, session));
                card.add(Box.createVerticalStrut(8));
                List<Comment> replies = repliesMap.getOrDefault(c.getId(), List.of());
                for (Comment reply : replies) {
                    card.add(buildCommentCard(post, reply, true, session));
                    card.add(Box.createVerticalStrut(8));
                }
            }
        }
        return card;
    }

    private JPanel buildCommentCard(FeedbackPost post, Comment c, boolean isReply, UserSession session) {
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setOpaque(false);
        wrapper.setAlignmentX(Component.LEFT_ALIGNMENT);
        if (isReply) {
            wrapper.setBorder(new EmptyBorder(0, 28, 0, 0));
        }

        RoundedPanel item = new RoundedPanel();
        item.setElevated(false);
        item.setBackground(isReply ? Theme.CARD_SUBTLE_BG : ColorProvider.whiteOrTinted(c));
        item.setLayout(new BoxLayout(item, BoxLayout.Y_AXIS));
        item.setBorder(new EmptyBorder(10, 14, 10, 14));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel author = new JLabel((isReply ? "↳ Reply by " : "") + c.getPublicAuthorLabel()
                + "  •  " + UiHelpers.formatInstant(c.getCreatedAt()));
        author.setFont(Theme.FONT_SMALL_BOLD);
        author.setForeground(Theme.TEXT_PRIMARY);
        top.add(author, BorderLayout.WEST);

        if (c.isHiddenByModerator()) {
            top.add(new StatusChip("Hidden by Moderator", Theme.DANGER_BG, Theme.DANGER_FG), BorderLayout.EAST);
        } else if (c.isReported()) {
            top.add(new StatusChip("Reported for Review", Theme.WARNING_BG, Theme.WARNING_FG), BorderLayout.EAST);
        }

        String displayBody;
        if (c.isHiddenByModerator()) {
            displayBody = "[Content hidden by hostel moderator. Reason: " + c.getModerationReason() + "]";
        } else {
            displayBody = c.getBody();
        }

        JLabel bodyLbl = new JLabel("<html><div style='width:650px;'>"
                + UiHelpers.escapeHtml(displayBody) + "</div></html>");
        bodyLbl.setFont(Theme.FONT_BODY);
        bodyLbl.setForeground(c.isDeleted() || c.isHiddenByModerator() ? Theme.TEXT_SECONDARY : Theme.TEXT_PRIMARY);
        bodyLbl.setAlignmentX(Component.LEFT_ALIGNMENT);

        item.add(top);
        item.add(Box.createVerticalStrut(4));
        item.add(bodyLbl);

        if (session != null && session.isStudent() && !c.isDeleted() && !c.isHiddenByModerator()) {
            JPanel btns = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
            btns.setOpaque(false);
            btns.setAlignmentX(Component.LEFT_ALIGNMENT);

            if (!isReply) {
                RoundedButton replyBtn = new RoundedButton("Reply", RoundedButton.Variant.GHOST);
                replyBtn.addActionListener(e -> promptReply(post.getId(), c.getId()));
                btns.add(replyBtn);
            }

            boolean isAuthor = session.getUserRecordId().equals(c.getAuthorStudentRecordId());
            if (isAuthor) {
                RoundedButton editBtn = new RoundedButton("Edit", RoundedButton.Variant.GHOST);
                editBtn.addActionListener(e -> promptEditComment(c));
                RoundedButton delBtn = new RoundedButton("Delete", RoundedButton.Variant.GHOST);
                delBtn.addActionListener(e -> {
                    if (controller.confirm("Delete Comment", "Delete your comment permanently?")) {
                        controller.runAsync(
                                () -> {
                                    controller.getServices().getFeedbackService().deleteOwnComment(c.getId());
                                    return null;
                                },
                                res -> onShow(),
                                err -> banner.showMessage(ToastBanner.Kind.ERROR, err.getMessage())
                        );
                    }
                });
                btns.add(editBtn);
                btns.add(delBtn);
            } else {
                RoundedButton reportBtn = new RoundedButton("Report Abuse", RoundedButton.Variant.GHOST);
                reportBtn.addActionListener(e -> promptReportComment(c.getId()));
                btns.add(reportBtn);
            }
            item.add(btns);
        }

        wrapper.add(item, BorderLayout.CENTER);
        return wrapper;
    }

    private void promptReply(String postId, String parentCommentId) {
        String text = JOptionPane.showInputDialog(this, "Enter your reply:", "Reply to Comment", JOptionPane.PLAIN_MESSAGE);
        if (text == null) return;
        int anonChoice = JOptionPane.showConfirmDialog(this,
                "Hide your display name and post as \"Verified Resident\"?",
                "Display Option", JOptionPane.YES_NO_OPTION);
        boolean hide = anonChoice == JOptionPane.YES_OPTION;
        controller.runAsync(
                () -> controller.getServices().getFeedbackService().addComment(postId, parentCommentId, text, hide),
                res -> onShow(),
                err -> banner.showMessage(ToastBanner.Kind.ERROR, err.getMessage())
        );
    }

    private void promptEditComment(Comment c) {
        String updated = (String) JOptionPane.showInputDialog(this, "Edit your comment:", "Edit Comment",
                JOptionPane.PLAIN_MESSAGE, null, null, c.getBody());
        if (updated == null) return;
        controller.runAsync(
                () -> controller.getServices().getFeedbackService().editOwnComment(c.getId(), updated),
                res -> onShow(),
                err -> banner.showMessage(ToastBanner.Kind.ERROR, err.getMessage())
        );
    }

    private void promptReportComment(String commentId) {
        String reason = JOptionPane.showInputDialog(this,
                "Why are you reporting this comment? (e.g. abusive language, personal info)",
                "Report Comment", JOptionPane.WARNING_MESSAGE);
        if (reason == null) return;
        controller.runAsync(
                () -> {
                    controller.getServices().getFeedbackService().reportComment(commentId, reason);
                    return null;
                },
                res -> {
                    banner.showMessage(ToastBanner.Kind.SUCCESS, "Comment flagged for hostel administrator review.");
                    onShow();
                },
                err -> banner.showMessage(ToastBanner.Kind.ERROR, err.getMessage())
        );
    }

    private void promptRecurrence(String postId) {
        String note = JOptionPane.showInputDialog(this,
                "Describe how this resolved food issue has recurred:",
                "Report Issue Recurrence", JOptionPane.WARNING_MESSAGE);
        if (note == null) return;
        controller.runAsync(
                () -> controller.getServices().getFeedbackService().reportRecurrence(postId, note),
                res -> {
                    banner.showMessage(ToastBanner.Kind.WARNING, "Issue reopened and flagged to the hostel administrator.");
                    onShow();
                },
                err -> banner.showMessage(ToastBanner.Kind.ERROR, err.getMessage())
        );
    }

    private static final class ColorProvider {
        static java.awt.Color whiteOrTinted(Comment c) {
            if (c.isHiddenByModerator()) return Theme.DANGER_BG;
            return Theme.CARD_BG;
        }
    }
}
