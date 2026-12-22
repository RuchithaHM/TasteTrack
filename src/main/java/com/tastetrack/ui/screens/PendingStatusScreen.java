package com.tastetrack.ui.screens;

import com.tastetrack.model.AccountStatus;
import com.tastetrack.model.Student;
import com.tastetrack.ui.AppController;
import com.tastetrack.ui.Theme;
import com.tastetrack.ui.components.RoundedButton;
import com.tastetrack.ui.components.RoundedPanel;
import com.tastetrack.ui.components.StatusChip;
import com.tastetrack.ui.components.UiHelpers;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagLayout;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;

/**
 * Screen 3: Pending / Rejected / Suspended / Revoked Verification Status screen.
 * Students without APPROVED status see only this status screen and cannot enter the community.
 */
public class PendingStatusScreen extends BaseScreen {
    private final JPanel chipSlot = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
    private final JLabel headlineLabel = new JLabel();
    private final JLabel detailsLabel = new JLabel();
    private final JLabel reasonLabel = new JLabel();

    public PendingStatusScreen(AppController controller) {
        super(controller);

        JPanel center = new JPanel(new GridBagLayout());
        center.setOpaque(false);
        center.setBorder(new EmptyBorder(24, 24, 24, 24));

        RoundedPanel card = new RoundedPanel();
        card.setTopAccentColor(Theme.AMBER_ACCENT);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(30, 34, 30, 34));
        card.setPreferredSize(new Dimension(580, 390));

        chipSlot.setOpaque(false);
        chipSlot.setAlignmentX(Component.LEFT_ALIGNMENT);

        headlineLabel.setFont(Theme.FONT_H1);
        headlineLabel.setForeground(Theme.TEXT_PRIMARY);
        headlineLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        detailsLabel.setFont(Theme.FONT_BODY);
        detailsLabel.setForeground(Theme.TEXT_SECONDARY);
        detailsLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        RoundedPanel reasonBox = new RoundedPanel(new BorderLayout(), 8);
        reasonBox.setElevated(false);
        reasonBox.setBackground(Theme.CARD_SUBTLE_BG);
        reasonBox.setBorder(new EmptyBorder(14, 16, 14, 16));
        reasonBox.setAlignmentX(Component.LEFT_ALIGNMENT);
        reasonBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, 120));
        reasonLabel.setFont(Theme.FONT_BODY);
        reasonLabel.setForeground(Theme.TEXT_PRIMARY);
        reasonBox.add(reasonLabel, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        actions.setOpaque(false);
        actions.setAlignmentX(Component.LEFT_ALIGNMENT);

        RoundedButton refreshBtn = new RoundedButton("Refresh Status", RoundedButton.Variant.PRIMARY);
        refreshBtn.addActionListener(e -> onShow());

        RoundedButton signOutBtn = new RoundedButton("Sign Out", RoundedButton.Variant.SECONDARY);
        signOutBtn.addActionListener(e -> controller.logout());

        actions.add(refreshBtn);
        actions.add(signOutBtn);

        card.add(chipSlot);
        card.add(Box.createVerticalStrut(12));
        card.add(headlineLabel);
        card.add(Box.createVerticalStrut(6));
        card.add(detailsLabel);
        card.add(Box.createVerticalStrut(16));
        card.add(reasonBox);
        card.add(Box.createVerticalStrut(22));
        card.add(actions);

        center.add(card);
        add(center, BorderLayout.CENTER);
    }

    @Override
    public void onShow() {
        controller.runAsync(
                () -> controller.getServices().getAuthService().getLoggedInStudent(),
                student -> {
                    if (student.getStatus() == AccountStatus.APPROVED) {
                        controller.onLoginSuccess(controller.getServices().getAuthService().getCurrentSession());
                        return;
                    }
                    renderStudent(student);
                },
                err -> controller.logout()
        );
    }

    private void renderStudent(Student s) {
        chipSlot.removeAll();
        chipSlot.add(StatusChip.forAccountStatus(s.getStatus()));
        chipSlot.revalidate();
        chipSlot.repaint();

        String hostelName = controller.getHostelName(s.getHostelId());
        detailsLabel.setText("Student ID: " + s.getStudentId() + "  •  Hostel: " + hostelName + "  •  Room: " + s.getRoomNumber());

        switch (s.getStatus()) {
            case PENDING -> {
                headlineLabel.setText("Your Account Is Awaiting Verification");
                reasonLabel.setText("<html>Your hostel administrator must verify your registration against the resident register "
                        + "and confirm your student ID in person before you can post feedback, comment, or vote.</html>");
            }
            case REJECTED -> {
                headlineLabel.setText("Registration Request Rejected");
                reasonLabel.setText("<html><b>Reason:</b> " + UiHelpers.escapeHtml(s.getStatusReason()) + "</html>");
            }
            case SUSPENDED -> {
                headlineLabel.setText("Account Temporarily Suspended");
                reasonLabel.setText("<html><b>Reason:</b> " + UiHelpers.escapeHtml(s.getStatusReason())
                        + "<br>Community access is disabled while suspended.</html>");
            }
            case REVOKED -> {
                headlineLabel.setText("Hostel Access Revoked");
                reasonLabel.setText("<html><b>Reason:</b> " + UiHelpers.escapeHtml(s.getStatusReason())
                        + "<br>Your access was revoked because you are no longer an active resident.</html>");
            }
            default -> headlineLabel.setText("Account Status");
        }
    }
}
