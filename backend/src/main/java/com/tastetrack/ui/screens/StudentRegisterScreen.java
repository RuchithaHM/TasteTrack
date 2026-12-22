package com.tastetrack.ui.screens;

import com.tastetrack.model.Hostel;
import com.tastetrack.ui.AppController;
import com.tastetrack.ui.ScreenId;
import com.tastetrack.ui.Theme;
import com.tastetrack.ui.components.RoundedButton;
import com.tastetrack.ui.components.RoundedPanel;
import com.tastetrack.ui.components.StatusChip;
import com.tastetrack.ui.components.ToastBanner;
import com.tastetrack.ui.components.UiHelpers;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.util.List;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;

/**
 * Screen 2: Redesigned 2-column Student Registration screen.
 */
public class StudentRegisterScreen extends BaseScreen {
    private final ToastBanner banner = new ToastBanner();
    private final JTextField studentIdField = UiHelpers.createTextField(16);
    private final JTextField fullNameField = UiHelpers.createTextField(16);
    private final JComboBox<Hostel> hostelCombo = new JComboBox<>();
    private final JTextField roomField = UiHelpers.createTextField(12);
    private final JPasswordField passwordField = UiHelpers.createPasswordField(16);
    private final JPasswordField confirmField = UiHelpers.createPasswordField(16);

    public StudentRegisterScreen(AppController controller) {
        super(controller);
        UiHelpers.styleComboBox(hostelCombo);

        JPanel wrapper = new JPanel(new GridBagLayout());
        wrapper.setBackground(Theme.CANVAS_BG);
        wrapper.setBorder(new EmptyBorder(24, 24, 24, 24));

        RoundedPanel card = new RoundedPanel();
        card.setTopAccentColor(Theme.TEAL_PRIMARY);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(28, 34, 28, 34));
        card.setPreferredSize(new Dimension(660, 520));

        JPanel chipRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        chipRow.setOpaque(false);
        chipRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        chipRow.add(StatusChip.amber("Resident Registration"));

        JLabel title = new JLabel("Create Your Student Account");
        title.setFont(Theme.FONT_HERO);
        title.setForeground(Theme.TEXT_PRIMARY);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel sub = UiHelpers.helperText("Accounts start with PENDING status until your Hostel Administrator "
                + "confirms your Student ID against the hostel register and in-person check.");

        banner.setAlignmentX(Component.LEFT_ALIGNMENT);
        banner.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));

        JPanel grid = new JPanel(new GridLayout(0, 2, 16, 12));
        grid.setOpaque(false);
        grid.setAlignmentX(Component.LEFT_ALIGNMENT);
        grid.add(labeled("Student ID (3-24 chars)", studentIdField));
        grid.add(labeled("Full Name", fullNameField));
        grid.add(labeled("Assigned Hostel", hostelCombo));
        grid.add(labeled("Room Number", roomField));
        formFieldHeight(studentIdField);
        formFieldHeight(fullNameField);
        formFieldHeight(roomField);
        grid.add(labeled("Password (8+ chars, letters + numbers)", passwordField));
        grid.add(labeled("Confirm Password", confirmField));
        formFieldHeight(passwordField);
        formFieldHeight(confirmField);

        JPanel actions = new JPanel(new GridLayout(1, 2, 12, 0));
        actions.setOpaque(false);
        actions.setAlignmentX(Component.LEFT_ALIGNMENT);
        actions.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));

        RoundedButton backBtn = new RoundedButton("Back to Sign In", RoundedButton.Variant.SECONDARY);
        backBtn.addActionListener(e -> controller.navigate(ScreenId.WELCOME_LOGIN));

        RoundedButton submitBtn = new RoundedButton("Submit Registration", RoundedButton.Variant.PRIMARY);
        submitBtn.addActionListener(e -> submitRegistration());

        actions.add(backBtn);
        actions.add(submitBtn);

        card.add(chipRow);
        card.add(Box.createVerticalStrut(10));
        card.add(title);
        card.add(Box.createVerticalStrut(4));
        card.add(sub);
        card.add(Box.createVerticalStrut(14));
        card.add(banner);
        card.add(Box.createVerticalStrut(12));
        card.add(grid);
        card.add(Box.createVerticalStrut(24));
        card.add(actions);

        wrapper.add(card);
        add(wrapper, BorderLayout.CENTER);
    }

    private void formFieldHeight(javax.swing.JComponent comp) {
        comp.setPreferredSize(new Dimension(260, 38));
    }

    private JPanel labeled(String title, Component field) {
        JPanel p = new JPanel(new BorderLayout(0, 5));
        p.setOpaque(false);
        p.add(UiHelpers.fieldLabel(title), BorderLayout.NORTH);
        p.add(field, BorderLayout.CENTER);
        return p;
    }

    private void submitRegistration() {
        banner.clear();
        Hostel selectedHostel = (Hostel) hostelCombo.getSelectedItem();
        if (selectedHostel == null) {
            banner.showMessage(ToastBanner.Kind.ERROR, "No hostels are configured yet. Ask your administrator to complete first-run setup.");
            return;
        }
        char[] pw = passwordField.getPassword();
        char[] confirm = confirmField.getPassword();

        controller.runAsync(
                () -> controller.getServices().getAuthService().registerStudent(
                        studentIdField.getText(),
                        fullNameField.getText(),
                        selectedHostel.getId(),
                        roomField.getText(),
                        pw,
                        confirm
                ),
                student -> {
                    java.util.Arrays.fill(pw, '\0');
                    java.util.Arrays.fill(confirm, '\0');
                    studentIdField.setText("");
                    fullNameField.setText("");
                    roomField.setText("");
                    passwordField.setText("");
                    confirmField.setText("");
                    banner.showMessage(ToastBanner.Kind.SUCCESS,
                            "Registration submitted for " + student.getStudentId()
                                    + "! Status is PENDING until your Hostel Admin verifies you in person.");
                },
                err -> {
                    java.util.Arrays.fill(pw, '\0');
                    java.util.Arrays.fill(confirm, '\0');
                    banner.showMessage(ToastBanner.Kind.ERROR, err.getMessage());
                }
        );
    }

    @Override
    public void onShow() {
        banner.clear();
        controller.runAsync(
                () -> controller.getServices().getAuthService().listHostels(),
                (List<Hostel> hostels) -> {
                    hostelCombo.removeAllItems();
                    for (Hostel h : hostels) {
                        hostelCombo.addItem(h);
                    }
                    if (hostels.isEmpty()) {
                        banner.showMessage(ToastBanner.Kind.WARNING,
                                "No hostels found. Complete First-Run Administrator Setup first.");
                    }
                },
                err -> banner.showMessage(ToastBanner.Kind.ERROR, err.getMessage())
        );
    }
}
