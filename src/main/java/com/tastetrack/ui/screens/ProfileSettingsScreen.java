package com.tastetrack.ui.screens;

import com.tastetrack.model.AppConfig;
import com.tastetrack.model.Student;
import com.tastetrack.model.UserSession;
import com.tastetrack.ui.AppController;
import com.tastetrack.ui.Theme;
import com.tastetrack.ui.components.RoundedButton;
import com.tastetrack.ui.components.RoundedPanel;
import com.tastetrack.ui.components.ToastBanner;
import com.tastetrack.ui.components.UiHelpers;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.nio.file.Path;
import java.util.List;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;

/**
 * Screen 15: Profile, Privacy Preferences, Password Change, and Admin Settings / Backup Recovery.
 */
public class ProfileSettingsScreen extends BaseScreen {
    private final JPanel container = new JPanel();
    private final ToastBanner banner = new ToastBanner();

    private final JLabel accountSummaryLabel = new JLabel();
    private final RoundedPanel privacyCard = new RoundedPanel();
    private final JCheckBox defaultHideNameCheck = new JCheckBox("Hide my display name by default (show \"Verified Resident\")");

    private final JPasswordField currentPwField = UiHelpers.createPasswordField(18);
    private final JPasswordField newPwField = UiHelpers.createPasswordField(18);
    private final JPasswordField confirmPwField = UiHelpers.createPasswordField(18);

    private final RoundedPanel adminSettingsCard = new RoundedPanel();
    private final JTextField thresholdField = UiHelpers.createTextField(6);
    private final JTextField minSampleField = UiHelpers.createTextField(6);
    private final JComboBox<Path> backupsCombo = new JComboBox<>();

    public ProfileSettingsScreen(AppController controller) {
        super(controller);
        UiHelpers.styleComboBox(backupsCombo);

        container.setLayout(new BoxLayout(container, BoxLayout.Y_AXIS));
        container.setBackground(Theme.CANVAS_BG);
        container.setBorder(new EmptyBorder(Theme.PADDING_PAGE, Theme.PADDING_PAGE, Theme.PADDING_PAGE, Theme.PADDING_PAGE));

        RoundedPanel profileCard = new RoundedPanel();
        profileCard.setLayout(new BoxLayout(profileCard, BoxLayout.Y_AXIS));
        profileCard.setBorder(new EmptyBorder(18, 20, 18, 20));
        profileCard.setAlignmentX(Component.LEFT_ALIGNMENT);
        accountSummaryLabel.setFont(Theme.FONT_BODY);
        profileCard.add(accountSummaryLabel);

        // Student Privacy Card
        privacyCard.setLayout(new BoxLayout(privacyCard, BoxLayout.Y_AXIS));
        privacyCard.setBorder(new EmptyBorder(18, 20, 18, 20));
        privacyCard.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel privTitle = new JLabel("Public Display & Privacy Settings");
        privTitle.setFont(Theme.FONT_H2);
        defaultHideNameCheck.setOpaque(false);
        defaultHideNameCheck.setFont(Theme.FONT_BODY_BOLD);
        RoundedButton savePrivBtn = new RoundedButton("Save Privacy Preference", RoundedButton.Variant.PRIMARY);
        savePrivBtn.addActionListener(e -> savePrivacy());
        privacyCard.add(privTitle);
        privacyCard.add(Box.createVerticalStrut(8));
        privacyCard.add(defaultHideNameCheck);
        privacyCard.add(Box.createVerticalStrut(6));
        privacyCard.add(UiHelpers.helperText(
                "Important: Choosing \"Verified Resident\" hides your name from other students in the public feed, "
                        + "but it is NOT complete anonymity — authorised hostel administrators can still view the author identity."));
        privacyCard.add(Box.createVerticalStrut(10));
        privacyCard.add(savePrivBtn);

        // Password Change Card
        RoundedPanel pwCard = new RoundedPanel();
        pwCard.setLayout(new BoxLayout(pwCard, BoxLayout.Y_AXIS));
        pwCard.setBorder(new EmptyBorder(18, 20, 18, 20));
        pwCard.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel pwTitle = new JLabel("Change Account Password");
        pwTitle.setFont(Theme.FONT_H2);
        currentPwField.setMaximumSize(new Dimension(320, 36));
        newPwField.setMaximumSize(new Dimension(320, 36));
        confirmPwField.setMaximumSize(new Dimension(320, 36));
        currentPwField.setAlignmentX(Component.LEFT_ALIGNMENT);
        newPwField.setAlignmentX(Component.LEFT_ALIGNMENT);
        confirmPwField.setAlignmentX(Component.LEFT_ALIGNMENT);
        RoundedButton changePwBtn = new RoundedButton("Update Password", RoundedButton.Variant.PRIMARY);
        changePwBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        changePwBtn.addActionListener(e -> changePassword());
        pwCard.add(pwTitle);
        pwCard.add(Box.createVerticalStrut(10));
        pwCard.add(UiHelpers.fieldLabel("Current Password"));
        pwCard.add(currentPwField);
        pwCard.add(Box.createVerticalStrut(8));
        pwCard.add(UiHelpers.fieldLabel("New Password (8+ chars, letters + numbers)"));
        pwCard.add(newPwField);
        pwCard.add(Box.createVerticalStrut(8));
        pwCard.add(UiHelpers.fieldLabel("Confirm New Password"));
        pwCard.add(confirmPwField);
        pwCard.add(Box.createVerticalStrut(12));
        pwCard.add(changePwBtn);

        // Admin Settings + Backup Recovery Card
        buildAdminSettingsCard();

        banner.setAlignmentX(Component.LEFT_ALIGNMENT);
        banner.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));

        container.add(UiHelpers.pageHeader("Profile, Privacy & System Settings",
                "Local single-computer file storage (plain UTF-8 length-prefixed files; no remote server).", null));
        container.add(Box.createVerticalStrut(10));
        container.add(banner);
        container.add(Box.createVerticalStrut(10));
        container.add(profileCard);
        container.add(Box.createVerticalStrut(14));
        container.add(privacyCard);
        container.add(Box.createVerticalStrut(14));
        container.add(pwCard);
        container.add(Box.createVerticalStrut(14));
        container.add(adminSettingsCard);

        add(UiHelpers.verticalScroll(container), BorderLayout.CENTER);
    }

    private void buildAdminSettingsCard() {
        adminSettingsCard.setLayout(new BoxLayout(adminSettingsCard, BoxLayout.Y_AXIS));
        adminSettingsCard.setBorder(new EmptyBorder(18, 20, 18, 20));
        adminSettingsCard.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel title = new JLabel("Administrator Threshold & Local Backup Recovery");
        title.setFont(Theme.FONT_H2);

        JPanel threshRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        threshRow.setOpaque(false);
        threshRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        RoundedButton saveThreshBtn = new RoundedButton("Save Threshold", RoundedButton.Variant.PRIMARY);
        saveThreshBtn.addActionListener(e -> saveThreshold());
        threshRow.add(UiHelpers.fieldLabel("Flag meals with Avg Rating <="));
        threshRow.add(thresholdField);
        threshRow.add(UiHelpers.fieldLabel("Min sample size (n):"));
        threshRow.add(minSampleField);
        threshRow.add(saveThreshBtn);

        JPanel backupRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        backupRow.setOpaque(false);
        backupRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        RoundedButton createBackupBtn = new RoundedButton("Create Backup Snapshot Now", RoundedButton.Variant.SECONDARY);
        createBackupBtn.addActionListener(e -> createBackup());
        RoundedButton restoreBtn = new RoundedButton("Restore Selected Backup", RoundedButton.Variant.DANGER);
        restoreBtn.addActionListener(e -> restoreBackup());
        backupRow.add(createBackupBtn);
        backupRow.add(backupsCombo);
        backupRow.add(restoreBtn);

        adminSettingsCard.add(title);
        adminSettingsCard.add(Box.createVerticalStrut(8));
        adminSettingsCard.add(threshRow);
        adminSettingsCard.add(Box.createVerticalStrut(10));
        adminSettingsCard.add(UiHelpers.helperText("Data directory: " + controller.getServices().getDataDir().toAbsolutePath()));
        adminSettingsCard.add(Box.createVerticalStrut(6));
        adminSettingsCard.add(backupRow);
    }

    private void savePrivacy() {
        banner.clear();
        controller.runAsync(
                () -> {
                    controller.getServices().getAuthService().updateStudentPrivacyPreference(defaultHideNameCheck.isSelected());
                    return null;
                },
                res -> banner.showMessage(ToastBanner.Kind.SUCCESS, "Privacy preference updated."),
                err -> banner.showMessage(ToastBanner.Kind.ERROR, err.getMessage())
        );
    }

    private void changePassword() {
        banner.clear();
        char[] cur = currentPwField.getPassword();
        char[] nw = newPwField.getPassword();
        char[] cnf = confirmPwField.getPassword();
        controller.runAsync(
                () -> {
                    controller.getServices().getAuthService().changePassword(cur, nw, cnf);
                    return null;
                },
                res -> {
                    java.util.Arrays.fill(cur, '\0');
                    java.util.Arrays.fill(nw, '\0');
                    java.util.Arrays.fill(cnf, '\0');
                    currentPwField.setText("");
                    newPwField.setText("");
                    confirmPwField.setText("");
                    banner.showMessage(ToastBanner.Kind.SUCCESS, "Password updated and stored using salted PBKDF2WithHmacSHA256.");
                },
                err -> {
                    java.util.Arrays.fill(cur, '\0');
                    java.util.Arrays.fill(nw, '\0');
                    java.util.Arrays.fill(cnf, '\0');
                    banner.showMessage(ToastBanner.Kind.ERROR, err.getMessage());
                }
        );
    }

    private void saveThreshold() {
        banner.clear();
        double thresh;
        int minN;
        try {
            thresh = Double.parseDouble(thresholdField.getText().trim());
            minN = Integer.parseInt(minSampleField.getText().trim());
        } catch (NumberFormatException ex) {
            banner.showMessage(ToastBanner.Kind.ERROR, "Enter valid numeric values for threshold (1.0-5.0) and sample size.");
            return;
        }
        controller.runAsync(
                () -> controller.getServices().getModerationService().updateLowRatingThreshold(thresh, minN),
                cfg -> banner.showMessage(ToastBanner.Kind.SUCCESS,
                        "Updated low-rating alert threshold to <= " + String.format("%.2f", cfg.getLowRatedMealThreshold())),
                err -> banner.showMessage(ToastBanner.Kind.ERROR, err.getMessage())
        );
    }

    private void createBackup() {
        controller.runAsync(
                () -> controller.getServices().getBackupManager().createBackup(),
                dir -> {
                    banner.showMessage(ToastBanner.Kind.SUCCESS, "Backup created at " + dir.getFileName());
                    refreshBackupsList();
                },
                err -> banner.showMessage(ToastBanner.Kind.ERROR, err.getMessage())
        );
    }

    private void restoreBackup() {
        Path selected = (Path) backupsCombo.getSelectedItem();
        if (selected == null) {
            banner.showMessage(ToastBanner.Kind.WARNING, "No backup snapshot selected.");
            return;
        }
        if (!controller.confirm("Restore Local Backup",
                "Restore data files from snapshot '" + selected.getFileName() + "'? A safety backup of the current state will be saved first.")) {
            return;
        }
        controller.runAsync(
                () -> {
                    controller.getServices().getBackupManager().restoreBackup(selected);
                    controller.getServices().reloadAllFromDisk();
                    return null;
                },
                res -> {
                    banner.showMessage(ToastBanner.Kind.SUCCESS, "Backup restored and reloaded cleanly.");
                    onShow();
                },
                err -> banner.showMessage(ToastBanner.Kind.ERROR, err.getMessage())
        );
    }

    private void refreshBackupsList() {
        List<Path> backups = controller.getServices().getBackupManager().listBackups();
        backupsCombo.removeAllItems();
        for (Path p : backups) {
            backupsCombo.addItem(p);
        }
    }

    @Override
    public void onShow() {
        banner.clear();
        UserSession session = controller.getServices().getAuthService().getCurrentSession();
        if (session == null) return;

        privacyCard.setVisible(session.isStudent());
        adminSettingsCard.setVisible(session.isAdmin());

        controller.runAsync(
                () -> {
                    Student st = session.isStudent() ? controller.getServices().getAuthService().getLoggedInStudent() : null;
                    AppConfig cfg = controller.getServices().getModerationService().getConfig();
                    List<Path> backups = controller.getServices().getBackupManager().listBackups();
                    return new SettingsState(session, st, cfg, backups);
                },
                state -> {
                    String hostelName = controller.getHostelName(state.session().getHostelId());
                    if (state.student() != null) {
                        Student s = state.student();
                        accountSummaryLabel.setText("<html><b>Name:</b> " + UiHelpers.escapeHtml(s.getFullName())
                                + " &nbsp;&nbsp;|&nbsp;&nbsp; <b>Student ID:</b> " + UiHelpers.escapeHtml(s.getStudentId())
                                + " &nbsp;&nbsp;|&nbsp;&nbsp; <b>Hostel:</b> " + UiHelpers.escapeHtml(hostelName)
                                + " &nbsp;&nbsp;|&nbsp;&nbsp; <b>Room:</b> " + UiHelpers.escapeHtml(s.getRoomNumber())
                                + "<br><b>Verified By:</b> " + UiHelpers.escapeHtml(s.getVerifiedByAdminName())
                                + " at " + UiHelpers.formatInstant(s.getVerifiedAt()) + "</html>");
                        defaultHideNameCheck.setSelected(s.isHideDisplayNameByDefault());
                    } else {
                        accountSummaryLabel.setText("<html><b>Administrator:</b> " + UiHelpers.escapeHtml(state.session().getDisplayName())
                                + " &nbsp;&nbsp;|&nbsp;&nbsp; <b>Username:</b> " + UiHelpers.escapeHtml(state.session().getLoginIdentifier())
                                + " &nbsp;&nbsp;|&nbsp;&nbsp; <b>Assigned Hostel:</b> " + UiHelpers.escapeHtml(hostelName) + "</html>");
                        thresholdField.setText(String.format("%.2f", state.config().getLowRatedMealThreshold()));
                        minSampleField.setText(String.valueOf(state.config().getMinSampleSizeForMealAlert()));
                        backupsCombo.removeAllItems();
                        state.backups().forEach(backupsCombo::addItem);
                    }
                },
                err -> banner.showMessage(ToastBanner.Kind.ERROR, err.getMessage())
        );
    }

    private record SettingsState(UserSession session, Student student, AppConfig config, List<Path> backups) {
    }
}
