package com.tastetrack.ui.screens;

import com.tastetrack.model.UserRole;
import com.tastetrack.ui.AppController;
import com.tastetrack.ui.IconFactory;
import com.tastetrack.ui.ScreenId;
import com.tastetrack.ui.Theme;
import com.tastetrack.ui.components.RoundedButton;
import com.tastetrack.ui.components.RoundedPanel;
import com.tastetrack.ui.components.StatusChip;
import com.tastetrack.ui.components.ToastBanner;
import com.tastetrack.ui.components.UiHelpers;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.border.EmptyBorder;

/**
 * Screen 1: Redesigned Welcome / Login screen + First-Run Administrator Setup.
 */
public class WelcomeLoginScreen extends BaseScreen {
    private final CardLayout modeLayout = new CardLayout();
    private final JPanel modeContainer = new JPanel(modeLayout);
    private final ToastBanner banner = new ToastBanner();

    // Segmented Role Toggle
    private final JToggleButton studentRoleBtn = new JToggleButton("Student Resident", true);
    private final JToggleButton adminRoleBtn = new JToggleButton("Hostel Admin");
    private final JLabel idLabel = UiHelpers.fieldLabel("Student ID");
    private final JTextField identifierField = UiHelpers.createTextField(22);
    private final JPasswordField passwordField = UiHelpers.createPasswordField(22);
    private final RoundedButton loginBtn = new RoundedButton("Sign In to TasteTrack", RoundedButton.Variant.PRIMARY);

    // First-run setup controls
    private final JTextField setupUsernameField = UiHelpers.createTextField(16);
    private final JTextField setupNameField = UiHelpers.createTextField(16);
    private final JTextField setupHostelCodeField = UiHelpers.createTextField(10);
    private final JTextField setupHostelNameField = UiHelpers.createTextField(16);
    private final JTextField setupHostelLocField = UiHelpers.createTextField(16);
    private final JPasswordField setupPassField = UiHelpers.createPasswordField(16);
    private final JPasswordField setupConfirmField = UiHelpers.createPasswordField(16);

    public WelcomeLoginScreen(AppController controller) {
        super(controller);
        setBackground(Theme.CANVAS_BG);

        JPanel outer = new JPanel(new GridBagLayout());
        outer.setBackground(Theme.CANVAS_BG);
        outer.setBorder(new EmptyBorder(24, 24, 24, 24));

        JPanel split = new JPanel(new GridLayout(1, 2, 26, 0));
        split.setOpaque(false);
        split.setPreferredSize(new Dimension(1020, 620));

        split.add(buildBrandHeroCard());
        split.add(buildRightAuthCard());

        GridBagConstraints gbc = new GridBagConstraints();
        outer.add(split, gbc);
        add(outer, BorderLayout.CENTER);
    }

    private JPanel buildBrandHeroCard() {
        RoundedPanel hero = new RoundedPanel();
        hero.setBackground(Theme.NAVY_SIDEBAR);
        hero.setBorderColor(Theme.NAVY_DEEP);
        hero.setTopAccentColor(Theme.AMBER_ACCENT);
        hero.setLayout(new BoxLayout(hero, BoxLayout.Y_AXIS));
        hero.setBorder(new EmptyBorder(34, 34, 30, 34));

        JLabel badge = new JLabel("  Verified Campus Dining Platform");
        badge.setIcon(IconFactory.of(IconFactory.Kind.SHIELD_CHECK, 20, Theme.AMBER_ACCENT));
        badge.setFont(Theme.FONT_SMALL_BOLD);
        badge.setForeground(Theme.AMBER_SOFT);
        badge.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel title = new JLabel("TasteTrack");
        title.setFont(new Font(Theme.FONT_FAMILY, Font.BOLD, 36));
        title.setForeground(Color.WHITE);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel desc = new JLabel("<html><div style='width:390px;line-height:1.45;'>"
                + "Report meal quality, share verified feedback, and track hostel dining improvements "
                + "from complaint submission to documented resolution.</div></html>");
        desc.setFont(Theme.FONT_BODY);
        desc.setForeground(Theme.TEXT_ON_DARK);
        desc.setAlignmentX(Component.LEFT_ALIGNMENT);

        hero.add(badge);
        hero.add(Box.createVerticalStrut(18));
        hero.add(title);
        hero.add(Box.createVerticalStrut(10));
        hero.add(desc);
        hero.add(Box.createVerticalStrut(28));

        hero.add(featureTile("Resident-Verified Access",
                "Accounts stay pending until checked in person against the hostel register."));
        hero.add(Box.createVerticalStrut(12));
        hero.add(featureTile("Clean Rating Integrity",
                "Support votes show shared concern without distorting food rating averages."));
        hero.add(Box.createVerticalStrut(12));
        hero.add(featureTile("Single-Computer Local Storage",
                "Persisted locally with atomic saves, backups, and salted PBKDF2 passwords."));

        hero.add(Box.createVerticalGlue());

        RoundedPanel demoBox = new RoundedPanel(new BorderLayout(), 10);
        demoBox.setElevated(false);
        demoBox.setBackground(Theme.NAVY_DEEP);
        demoBox.setBorderColor(Theme.NAVY_SIDEBAR_HOVER);
        demoBox.setBorder(new EmptyBorder(12, 14, 12, 14));
        demoBox.setAlignmentX(Component.LEFT_ALIGNMENT);
        demoBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, 96));

        JLabel demoNote = new JLabel("<html><div style='width:380px;'>"
                + "<b>Demo Accounts (after seeding demo data):</b><br>"
                + "Hostel Admin: <code>warden.cedar</code> / <code>CedarAdmin123</code><br>"
                + "Approved Student: <code>DEMO-CS-101</code> / <code>Student123</code> &nbsp;•&nbsp; Pending: <code>DEMO-CS-103</code>"
                + "</div></html>");
        demoNote.setFont(Theme.FONT_CAPTION);
        demoNote.setForeground(Theme.TEXT_MUTED_DARK);
        demoBox.add(demoNote, BorderLayout.CENTER);
        hero.add(demoBox);
        return hero;
    }

    private JPanel featureTile(String heading, String body) {
        RoundedPanel p = new RoundedPanel();
        p.setElevated(false);
        p.setBackground(Theme.NAVY_SIDEBAR_HOVER);
        p.setBorderColor(new Color(55, 65, 81));
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBorder(new EmptyBorder(10, 14, 10, 14));
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 68));

        JLabel h = new JLabel(heading);
        h.setFont(Theme.FONT_BODY_BOLD);
        h.setForeground(Color.WHITE);

        JLabel b = new JLabel("<html><div style='width:360px;'>" + body + "</div></html>");
        b.setFont(Theme.FONT_SMALL);
        b.setForeground(Theme.TEXT_MUTED_DARK);

        p.add(h);
        p.add(Box.createVerticalStrut(2));
        p.add(b);
        return p;
    }

    private JPanel buildRightAuthCard() {
        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 12));
        card.setTopAccentColor(Theme.TEAL_PRIMARY);
        card.setBorder(new EmptyBorder(28, 32, 26, 32));

        modeContainer.setOpaque(false);
        modeContainer.add(buildLoginPanel(), "LOGIN");
        modeContainer.add(buildFirstRunPanel(), "SETUP");

        card.add(banner, BorderLayout.NORTH);
        card.add(modeContainer, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildLoginPanel() {
        JPanel panel = new JPanel();
        panel.setOpaque(false);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));

        JPanel chipRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        chipRow.setOpaque(false);
        chipRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        chipRow.add(StatusChip.teal("Sign In Portal"));

        JLabel h1 = new JLabel("Welcome back");
        h1.setFont(Theme.FONT_HERO);
        h1.setForeground(Theme.TEXT_PRIMARY);
        h1.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel sub = new JLabel("Select your role and enter your credentials.");
        sub.setFont(Theme.FONT_BODY);
        sub.setForeground(Theme.TEXT_SECONDARY);
        sub.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel roleSegmented = new JPanel(new GridLayout(1, 2, 8, 0));
        roleSegmented.setOpaque(false);
        roleSegmented.setAlignmentX(Component.LEFT_ALIGNMENT);
        roleSegmented.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));

        ButtonGroup bg = new ButtonGroup();
        bg.add(studentRoleBtn);
        bg.add(adminRoleBtn);
        styleRoleToggle(studentRoleBtn, true);
        styleRoleToggle(adminRoleBtn, false);

        studentRoleBtn.addActionListener(e -> {
            idLabel.setText("Student ID");
            styleRoleToggle(studentRoleBtn, true);
            styleRoleToggle(adminRoleBtn, false);
        });
        adminRoleBtn.addActionListener(e -> {
            idLabel.setText("Admin Username");
            styleRoleToggle(studentRoleBtn, false);
            styleRoleToggle(adminRoleBtn, true);
        });

        roleSegmented.add(studentRoleBtn);
        roleSegmented.add(adminRoleBtn);

        identifierField.setAlignmentX(Component.LEFT_ALIGNMENT);
        identifierField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        passwordField.setAlignmentX(Component.LEFT_ALIGNMENT);
        passwordField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));

        loginBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        loginBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        loginBtn.addActionListener(e -> performLogin());
        passwordField.addActionListener(e -> performLogin());

        RoundedButton registerBtn = new RoundedButton("New Student? Register Account", RoundedButton.Variant.SECONDARY);
        registerBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        registerBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        registerBtn.addActionListener(e -> controller.navigate(ScreenId.STUDENT_REGISTER));

        panel.add(chipRow);
        panel.add(Box.createVerticalStrut(10));
        panel.add(h1);
        panel.add(Box.createVerticalStrut(4));
        panel.add(sub);
        panel.add(Box.createVerticalStrut(20));
        panel.add(UiHelpers.fieldLabel("Account Role"));
        panel.add(Box.createVerticalStrut(6));
        panel.add(roleSegmented);
        panel.add(Box.createVerticalStrut(16));
        panel.add(idLabel);
        panel.add(Box.createVerticalStrut(5));
        panel.add(identifierField);
        panel.add(Box.createVerticalStrut(14));
        panel.add(UiHelpers.fieldLabel("Password"));
        panel.add(Box.createVerticalStrut(5));
        panel.add(passwordField);
        panel.add(Box.createVerticalStrut(22));
        panel.add(loginBtn);
        panel.add(Box.createVerticalStrut(10));
        panel.add(registerBtn);
        panel.add(Box.createVerticalGlue());

        panel.add(UiHelpers.helperText(
                "Administrator accounts cannot be publicly self-registered. "
                        + "Repeated invalid attempts trigger a temporary lockout."));
        return panel;
    }

    private void styleRoleToggle(JToggleButton btn, boolean selected) {
        btn.setFont(Theme.FONT_BODY_BOLD);
        btn.setFocusPainted(false);
        btn.setOpaque(true);
        btn.setBackground(selected ? Theme.TEAL_SOFT : Theme.CARD_SUBTLE_BG);
        btn.setForeground(selected ? Theme.TEAL_DARK : Theme.TEXT_SECONDARY);
        btn.setBorder(javax.swing.BorderFactory.createLineBorder(
                selected ? Theme.TEAL_PRIMARY : Theme.BORDER_LIGHT, selected ? 2 : 1, true));
    }

    private JPanel buildFirstRunPanel() {
        JPanel panel = new JPanel();
        panel.setOpaque(false);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));

        JLabel h1 = new JLabel("First-Run Administrator Setup");
        h1.setFont(Theme.FONT_H1);
        h1.setForeground(Theme.TEXT_PRIMARY);
        h1.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel sub = UiHelpers.helperText("Create the initial Hostel Administrator, or seed the labelled fictional demo dataset.");
        panel.add(h1);
        panel.add(Box.createVerticalStrut(4));
        panel.add(sub);
        panel.add(Box.createVerticalStrut(12));

        JPanel form = new JPanel(new GridLayout(0, 2, 12, 10));
        form.setOpaque(false);
        form.setAlignmentX(Component.LEFT_ALIGNMENT);

        form.add(labeled("Admin Username", setupUsernameField));
        form.add(labeled("Admin Full Name", setupNameField));
        form.add(labeled("Hostel Code (e.g. CEDAR)", setupHostelCodeField));
        form.add(labeled("Hostel Name", setupHostelNameField));
        form.add(labeled("Hostel Location", setupHostelLocField));
        form.add(new JPanel() {{ setOpaque(false); }});
        form.add(labeled("Password (8+ chars, A-z + 0-9)", setupPassField));
        form.add(labeled("Confirm Password", setupConfirmField));

        panel.add(form);
        panel.add(Box.createVerticalStrut(16));

        RoundedButton createBtn = new RoundedButton("Create Initial Administrator", RoundedButton.Variant.PRIMARY);
        createBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        createBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        createBtn.addActionListener(e -> performFirstRunSetup());

        RoundedButton seedDemoBtn = new RoundedButton("Load Fictional Demo Data Instead", RoundedButton.Variant.AMBER);
        seedDemoBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        seedDemoBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        seedDemoBtn.addActionListener(e -> performSeedDemo());

        panel.add(createBtn);
        panel.add(Box.createVerticalStrut(10));
        panel.add(seedDemoBtn);
        return panel;
    }

    private JPanel labeled(String title, Component field) {
        JPanel p = new JPanel(new BorderLayout(0, 4));
        p.setOpaque(false);
        p.add(UiHelpers.fieldLabel(title), BorderLayout.NORTH);
        p.add(field, BorderLayout.CENTER);
        return p;
    }

    private void performLogin() {
        banner.clear();
        String identifier = identifierField.getText();
        char[] pw = passwordField.getPassword();
        UserRole role = adminRoleBtn.isSelected() ? UserRole.ADMIN : UserRole.STUDENT;
        loginBtn.setEnabled(false);

        controller.runAsync(
                () -> controller.getServices().getAuthService().login(identifier, pw, role),
                session -> {
                    java.util.Arrays.fill(pw, '\0');
                    passwordField.setText("");
                    loginBtn.setEnabled(true);
                    controller.onLoginSuccess(session);
                },
                err -> {
                    java.util.Arrays.fill(pw, '\0');
                    passwordField.setText("");
                    loginBtn.setEnabled(true);
                    banner.showMessage(ToastBanner.Kind.ERROR, err.getMessage());
                }
        );
    }

    private void performFirstRunSetup() {
        banner.clear();
        char[] pw = setupPassField.getPassword();
        char[] confirm = setupConfirmField.getPassword();
        controller.runAsync(
                () -> controller.getServices().getAuthService().createInitialAdmin(
                        setupUsernameField.getText(),
                        setupNameField.getText(),
                        setupHostelCodeField.getText(),
                        setupHostelNameField.getText(),
                        setupHostelLocField.getText(),
                        pw,
                        confirm
                ),
                admin -> {
                    java.util.Arrays.fill(pw, '\0');
                    java.util.Arrays.fill(confirm, '\0');
                    setupPassField.setText("");
                    setupConfirmField.setText("");
                    adminRoleBtn.setSelected(true);
                    styleRoleToggle(studentRoleBtn, false);
                    styleRoleToggle(adminRoleBtn, true);
                    idLabel.setText("Admin Username");
                    identifierField.setText(admin.getUsername());
                    modeLayout.show(modeContainer, "LOGIN");
                    banner.showMessage(ToastBanner.Kind.SUCCESS,
                            "Administrator account created for " + admin.getFullName() + ". You can now sign in.");
                },
                err -> {
                    java.util.Arrays.fill(pw, '\0');
                    java.util.Arrays.fill(confirm, '\0');
                    banner.showMessage(ToastBanner.Kind.ERROR, err.getMessage());
                }
        );
    }

    private void performSeedDemo() {
        if (!controller.confirm("Load Fictional Demo Data",
                "This populates the workspace with clearly labelled fictional hostels, residents, menus, "
                        + "feedback, and accounts for prototype demonstration. Continue?")) {
            return;
        }
        banner.clear();
        controller.runAsync(
                () -> {
                    controller.getServices().getDemoDataSeeder().seedFictionalDemoData();
                    return null;
                },
                ignored -> {
                    modeLayout.show(modeContainer, "LOGIN");
                    banner.showMessage(ToastBanner.Kind.SUCCESS,
                            "Fictional demo dataset loaded! Try Student 'DEMO-CS-101' / 'Student123' "
                                    + "or Admin 'warden.cedar' / 'CedarAdmin123'.");
                },
                err -> banner.showMessage(ToastBanner.Kind.ERROR, err.getMessage())
        );
    }

    @Override
    public void onShow() {
        banner.clear();
        passwordField.setText("");
        controller.runAsync(
                () -> controller.getServices().getAuthService().needsFirstRunSetup(),
                needsSetup -> modeLayout.show(modeContainer, needsSetup ? "SETUP" : "LOGIN"),
                err -> banner.showMessage(ToastBanner.Kind.ERROR, err.getMessage())
        );
    }
}
