package com.tastetrack.ui.screens;

import com.tastetrack.model.AccountStatus;
import com.tastetrack.model.ResidentRecord;
import com.tastetrack.model.Student;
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
import java.awt.GridLayout;
import java.util.List;
import java.util.Optional;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;

/**
 * Screen 11: Student Verification screen.
 * Displays student registration details side-by-side with the official hostel resident register,
 * enforces explicit in-person verification confirmation, and supports approve/reject/suspend/revoke.
 */
public class StudentVerificationScreen extends BaseScreen {
    private final JPanel container = new JPanel();
    private final ToastBanner banner = new ToastBanner();
    private final JComboBox<Object> statusFilterCombo = new JComboBox<>();
    private final JPanel listPanel = new JPanel();

    public StudentVerificationScreen(AppController controller) {
        super(controller);

        statusFilterCombo.addItem("All Accounts");
        for (AccountStatus s : AccountStatus.values()) statusFilterCombo.addItem(s);
        statusFilterCombo.setSelectedItem(AccountStatus.PENDING);
        UiHelpers.styleComboBox(statusFilterCombo);
        statusFilterCombo.addActionListener(e -> loadStudents());

        container.setLayout(new BoxLayout(container, BoxLayout.Y_AXIS));
        container.setBackground(Theme.CANVAS_BG);
        container.setBorder(new EmptyBorder(Theme.PADDING_PAGE, Theme.PADDING_PAGE, Theme.PADDING_PAGE, Theme.PADDING_PAGE));

        JPanel filterRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        filterRow.setOpaque(false);
        filterRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        filterRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        filterRow.add(UiHelpers.fieldLabel("Filter by Account Status:"));
        filterRow.add(statusFilterCombo);
        RoundedButton refreshBtn = new RoundedButton("Refresh", RoundedButton.Variant.SECONDARY);
        refreshBtn.addActionListener(e -> loadStudents());
        filterRow.add(refreshBtn);

        listPanel.setOpaque(false);
        listPanel.setLayout(new BoxLayout(listPanel, BoxLayout.Y_AXIS));
        listPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        banner.setAlignmentX(Component.LEFT_ALIGNMENT);
        banner.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));

        container.add(UiHelpers.pageHeader("Student Verification & Access Control",
                "Compare registrations side-by-side with the resident register and confirm in-person ID verification.", null));
        container.add(Box.createVerticalStrut(10));
        container.add(banner);
        container.add(Box.createVerticalStrut(8));
        container.add(filterRow);
        container.add(Box.createVerticalStrut(14));
        container.add(listPanel);

        add(UiHelpers.verticalScroll(container), BorderLayout.CENTER);
    }

    private void loadStudents() {
        banner.clear();
        AccountStatus filter = statusFilterCombo.getSelectedItem() instanceof AccountStatus s ? s : null;
        controller.runAsync(
                () -> {
                    List<Student> students = controller.getServices().getVerificationService().listStudentsForAdminHostel(filter);
                    return students.stream()
                            .map(s -> new StudentWithRegister(
                                    s,
                                    controller.getServices().getVerificationService().findMatchingResidentRecord(s.getStudentId())
                            ))
                            .toList();
                },
                this::renderList,
                err -> banner.showMessage(ToastBanner.Kind.ERROR, err.getMessage())
        );
    }

    private void renderList(List<StudentWithRegister> rows) {
        listPanel.removeAll();
        if (rows.isEmpty()) {
            listPanel.add(new EmptyStatePanel("No Student Accounts Match Filter",
                    "Try switching the status filter above to All Accounts or Pending Verification.",
                    null, null));
        } else {
            for (StudentWithRegister row : rows) {
                listPanel.add(buildVerificationCard(row));
                listPanel.add(Box.createVerticalStrut(12));
            }
        }
        container.revalidate();
        container.repaint();
    }

    private RoundedPanel buildVerificationCard(StudentWithRegister row) {
        Student s = row.student();
        Optional<ResidentRecord> regOpt = row.resident();

        RoundedPanel card = new RoundedPanel();
        card.setTopAccentColor(s.getStatus() == AccountStatus.APPROVED ? Theme.SUCCESS_FG
                : s.getStatus() == AccountStatus.PENDING ? Theme.AMBER_ACCENT : Theme.DANGER_PRIMARY);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(18, 20, 18, 20));
        card.setAlignmentX(Component.LEFT_ALIGNMENT);

        // Top row
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel title = new JLabel(s.getFullName() + "  (" + s.getStudentId() + ")");
        title.setFont(Theme.FONT_H2);
        title.setForeground(Theme.TEXT_PRIMARY);
        top.add(title, BorderLayout.WEST);
        top.add(StatusChip.forAccountStatus(s.getStatus()), BorderLayout.EAST);

        // Side-by-side comparison grid
        JPanel compareGrid = new JPanel(new GridLayout(1, 2, 16, 0));
        compareGrid.setOpaque(false);
        compareGrid.setAlignmentX(Component.LEFT_ALIGNMENT);

        RoundedPanel leftBox = new RoundedPanel(new BorderLayout(0, 4), 8);
        leftBox.setElevated(false);
        leftBox.setBackground(Theme.CARD_SUBTLE_BG);
        leftBox.setBorder(new EmptyBorder(10, 12, 10, 12));
        leftBox.add(new JLabel("<html><b>Submitted Registration Details</b><br>"
                + "Student ID: " + UiHelpers.escapeHtml(s.getStudentId()) + "<br>"
                + "Name: " + UiHelpers.escapeHtml(s.getFullName()) + "<br>"
                + "Room: " + UiHelpers.escapeHtml(s.getRoomNumber()) + "<br>"
                + "Registered: " + UiHelpers.formatInstant(s.getCreatedAt())
                + "</html>"), BorderLayout.CENTER);

        RoundedPanel rightBox = new RoundedPanel(new BorderLayout(0, 4), 8);
        rightBox.setElevated(false);
        rightBox.setBackground(regOpt.isPresent() && regOpt.get().isActiveResident() ? Theme.TEAL_SOFT : Theme.WARNING_BG);
        rightBox.setBorder(new EmptyBorder(10, 12, 10, 12));
        if (regOpt.isPresent()) {
            ResidentRecord r = regOpt.get();
            rightBox.add(new JLabel("<html><b>Hostel Resident Register Match</b><br>"
                    + "Register ID: " + UiHelpers.escapeHtml(r.getStudentId()) + "<br>"
                    + "Name: " + UiHelpers.escapeHtml(r.getFullName()) + "<br>"
                    + "Room: " + UiHelpers.escapeHtml(r.getRoomNumber()) + "<br>"
                    + "Residency: <b>" + (r.isActiveResident() ? "ACTIVE RESIDENT" : "INACTIVE / VACATED") + "</b>"
                    + "</html>"), BorderLayout.CENTER);
        } else {
            rightBox.add(new JLabel("<html><b>Hostel Resident Register Match</b><br>"
                    + "<span style='color:#991B1B;'>No matching record found in this hostel's register.</span><br>"
                    + "Add the resident in Resident Register Management before approving.</html>"), BorderLayout.CENTER);
        }

        compareGrid.add(leftBox);
        compareGrid.add(rightBox);

        // Verification audit info
        JLabel meta = new JLabel();
        meta.setFont(Theme.FONT_SMALL);
        meta.setForeground(Theme.TEXT_SECONDARY);
        meta.setAlignmentX(Component.LEFT_ALIGNMENT);
        if (s.getVerifiedByAdminName() != null) {
            meta.setText("Last reviewed by " + s.getVerifiedByAdminName() + " at "
                    + UiHelpers.formatInstant(s.getVerifiedAt())
                    + "  •  In-person confirmed: " + (s.isInPersonVerified() ? "Yes" : "No")
                    + "  •  Note: " + (s.getStatusReason() == null ? "—" : s.getStatusReason()));
        } else {
            meta.setText("Status note: " + (s.getStatusReason() == null ? "Pending review" : s.getStatusReason()));
        }

        // Controls row
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        controls.setOpaque(false);
        controls.setAlignmentX(Component.LEFT_ALIGNMENT);

        JCheckBox inPersonCheck = new JCheckBox("In-person student ID & room verification completed");
        inPersonCheck.setOpaque(false);
        inPersonCheck.setFont(Theme.FONT_SMALL_BOLD);
        inPersonCheck.setSelected(s.isInPersonVerified());

        JTextField noteField = UiHelpers.createTextField(16);
        noteField.setToolTipText("Optional approval note");

        RoundedButton approveBtn = new RoundedButton("Approve Access", RoundedButton.Variant.PRIMARY);
        approveBtn.addActionListener(e -> controller.runAsync(
                () -> controller.getServices().getVerificationService()
                        .approveStudent(s.getId(), inPersonCheck.isSelected(), noteField.getText()),
                updated -> {
                    banner.showMessage(ToastBanner.Kind.SUCCESS, "Approved " + updated.getStudentId() + ".");
                    loadStudents();
                },
                err -> banner.showMessage(ToastBanner.Kind.ERROR, err.getMessage())
        ));

        RoundedButton rejectBtn = new RoundedButton("Reject", RoundedButton.Variant.SECONDARY);
        rejectBtn.addActionListener(e -> {
            String reason = JOptionPane.showInputDialog(this, "Enter rejection reason:", "Reject Student", JOptionPane.WARNING_MESSAGE);
            if (reason == null) return;
            controller.runAsync(
                    () -> controller.getServices().getVerificationService().rejectStudent(s.getId(), reason),
                    updated -> {
                        banner.showMessage(ToastBanner.Kind.WARNING, "Rejected " + updated.getStudentId() + ".");
                        loadStudents();
                    },
                    err -> banner.showMessage(ToastBanner.Kind.ERROR, err.getMessage())
            );
        });

        RoundedButton suspendBtn = new RoundedButton("Suspend", RoundedButton.Variant.AMBER);
        suspendBtn.addActionListener(e -> {
            String reason = JOptionPane.showInputDialog(this, "Enter suspension reason:", "Suspend Student", JOptionPane.WARNING_MESSAGE);
            if (reason == null) return;
            controller.runAsync(
                    () -> controller.getServices().getVerificationService().suspendStudent(s.getId(), reason),
                    updated -> {
                        banner.showMessage(ToastBanner.Kind.WARNING, "Suspended " + updated.getStudentId() + ".");
                        loadStudents();
                    },
                    err -> banner.showMessage(ToastBanner.Kind.ERROR, err.getMessage())
            );
        });

        RoundedButton revokeBtn = new RoundedButton("Revoke (Left Hostel)", RoundedButton.Variant.DANGER);
        revokeBtn.addActionListener(e -> {
            if (!controller.confirm("Revoke Resident Access",
                    "Revoke access for " + s.getStudentId() + " and mark them inactive in the resident register?")) {
                return;
            }
            String reason = JOptionPane.showInputDialog(this, "Enter revocation reason (e.g. Left hostel):",
                    "Revoke Access", JOptionPane.WARNING_MESSAGE);
            if (reason == null) return;
            controller.runAsync(
                    () -> controller.getServices().getVerificationService().revokeStudentAccess(s.getId(), reason),
                    updated -> {
                        banner.showMessage(ToastBanner.Kind.WARNING, "Revoked access for " + updated.getStudentId() + ".");
                        loadStudents();
                    },
                    err -> banner.showMessage(ToastBanner.Kind.ERROR, err.getMessage())
            );
        });

        if (s.getStatus() != AccountStatus.APPROVED) {
            controls.add(inPersonCheck);
            controls.add(noteField);
            controls.add(approveBtn);
        }
        if (s.getStatus() == AccountStatus.PENDING) {
            controls.add(rejectBtn);
        }
        if (s.getStatus() == AccountStatus.APPROVED) {
            controls.add(suspendBtn);
            controls.add(revokeBtn);
        } else if (s.getStatus() == AccountStatus.SUSPENDED) {
            controls.add(revokeBtn);
        }

        card.add(top);
        card.add(Box.createVerticalStrut(10));
        card.add(compareGrid);
        card.add(Box.createVerticalStrut(8));
        card.add(meta);
        card.add(Box.createVerticalStrut(8));
        card.add(controls);
        return card;
    }

    @Override
    public void onShow() {
        loadStudents();
    }

    private record StudentWithRegister(Student student, Optional<ResidentRecord> resident) {
    }
}
