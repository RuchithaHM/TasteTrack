package com.tastetrack.ui.screens;

import com.tastetrack.model.Comment;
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
import java.util.List;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;

/**
 * Screen 9: My Feedback and Activity.
 */
public class MyActivityScreen extends BaseScreen {
    private final JPanel container = new JPanel();
    private final ToastBanner banner = new ToastBanner();
    private final JPanel postsPanel = new JPanel();
    private final JPanel commentsPanel = new JPanel();

    public MyActivityScreen(AppController controller) {
        super(controller);

        container.setLayout(new BoxLayout(container, BoxLayout.Y_AXIS));
        container.setBackground(Theme.CANVAS_BG);
        container.setBorder(new EmptyBorder(Theme.PADDING_PAGE, Theme.PADDING_PAGE, Theme.PADDING_PAGE, Theme.PADDING_PAGE));

        postsPanel.setOpaque(false);
        postsPanel.setLayout(new BoxLayout(postsPanel, BoxLayout.Y_AXIS));
        postsPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        commentsPanel.setOpaque(false);
        commentsPanel.setLayout(new BoxLayout(commentsPanel, BoxLayout.Y_AXIS));
        commentsPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        banner.setAlignmentX(Component.LEFT_ALIGNMENT);
        banner.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));

        RoundedButton newBtn = new RoundedButton("Submit New Feedback", RoundedButton.Variant.PRIMARY);
        newBtn.addActionListener(e -> controller.navigate(ScreenId.FEEDBACK_FORM));

        container.add(UiHelpers.pageHeader("My Feedback & Activity",
                "Review your meal submissions, complaint progress, and comment history.", newBtn));
        container.add(Box.createVerticalStrut(10));
        container.add(banner);
        container.add(Box.createVerticalStrut(10));

        JLabel postsHeading = new JLabel("My Submitted Feedback Posts");
        postsHeading.setFont(Theme.FONT_H2);
        postsHeading.setForeground(Theme.TEXT_PRIMARY);
        postsHeading.setAlignmentX(Component.LEFT_ALIGNMENT);
        container.add(postsHeading);
        container.add(Box.createVerticalStrut(10));
        container.add(postsPanel);
        container.add(Box.createVerticalStrut(22));

        JLabel cmtsHeading = new JLabel("My Comments & Replies");
        cmtsHeading.setFont(Theme.FONT_H2);
        cmtsHeading.setForeground(Theme.TEXT_PRIMARY);
        cmtsHeading.setAlignmentX(Component.LEFT_ALIGNMENT);
        container.add(cmtsHeading);
        container.add(Box.createVerticalStrut(10));
        container.add(commentsPanel);

        add(UiHelpers.verticalScroll(container), BorderLayout.CENTER);
    }

    @Override
    public void onShow() {
        banner.clear();
        controller.runAsync(
                () -> new ActivityData(
                        controller.getServices().getFeedbackService().listMyFeedback(),
                        controller.getServices().getFeedbackService().listMyComments()
                ),
                this::render,
                err -> banner.showMessage(ToastBanner.Kind.ERROR, err.getMessage())
        );
    }

    private void render(ActivityData data) {
        postsPanel.removeAll();
        if (data.posts().isEmpty()) {
            postsPanel.add(new EmptyStatePanel("You Haven't Submitted Feedback Yet",
                    "Share ratings for Breakfast, Lunch, Snacks, or Dinner to help improve your hostel mess.",
                    "Rate a Meal",
                    () -> controller.navigate(ScreenId.FEEDBACK_FORM)));
        } else {
            for (FeedbackService.PostView pv : data.posts()) {
                postsPanel.add(CommunityFeedScreen.buildCompactFeedCard(pv, controller));
                postsPanel.add(Box.createVerticalStrut(10));
            }
        }

        commentsPanel.removeAll();
        if (data.comments().isEmpty()) {
            JLabel none = new JLabel("You have not posted any comments yet.");
            none.setFont(Theme.FONT_BODY);
            none.setForeground(Theme.TEXT_SECONDARY);
            none.setAlignmentX(Component.LEFT_ALIGNMENT);
            commentsPanel.add(none);
        } else {
            for (Comment c : data.comments()) {
                RoundedPanel card = new RoundedPanel(new BorderLayout(8, 4));
                card.setBorder(new EmptyBorder(12, 16, 12, 16));
                card.setAlignmentX(Component.LEFT_ALIGNMENT);
                card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 110));

                JPanel top = new JPanel(new BorderLayout());
                top.setOpaque(false);
                JLabel meta = new JLabel("Posted as " + c.getPublicAuthorLabel() + " • " + UiHelpers.formatInstant(c.getCreatedAt()));
                meta.setFont(Theme.FONT_SMALL_BOLD);
                meta.setForeground(Theme.TEXT_SECONDARY);
                top.add(meta, BorderLayout.WEST);
                if (c.isHiddenByModerator()) {
                    top.add(new StatusChip("Hidden by Moderator", Theme.DANGER_BG, Theme.DANGER_FG), BorderLayout.EAST);
                }

                JLabel body = new JLabel("<html>" + UiHelpers.escapeHtml(c.getBody()) + "</html>");
                body.setFont(Theme.FONT_BODY);
                body.setForeground(Theme.TEXT_PRIMARY);

                RoundedButton openBtn = new RoundedButton("View Thread", RoundedButton.Variant.SECONDARY);
                openBtn.addActionListener(e -> controller.openPostDetail(c.getPostId()));

                card.add(top, BorderLayout.NORTH);
                card.add(body, BorderLayout.CENTER);
                card.add(openBtn, BorderLayout.EAST);
                commentsPanel.add(card);
                commentsPanel.add(Box.createVerticalStrut(8));
            }
        }

        container.revalidate();
        container.repaint();
    }

    private record ActivityData(List<FeedbackService.PostView> posts, List<Comment> comments) {
    }
}
