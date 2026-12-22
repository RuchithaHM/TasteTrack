package com.tastetrack.ui;

import com.tastetrack.model.UserSession;
import com.tastetrack.ui.components.SidebarNav;
import com.tastetrack.ui.components.StatusChip;
import com.tastetrack.ui.screens.AdminDashboardScreen;
import com.tastetrack.ui.screens.BaseScreen;
import com.tastetrack.ui.screens.CommunityFeedScreen;
import com.tastetrack.ui.screens.DailyMenuScreen;
import com.tastetrack.ui.screens.FeedbackDetailScreen;
import com.tastetrack.ui.screens.FeedbackFormScreen;
import com.tastetrack.ui.screens.FeedbackModerationScreen;
import com.tastetrack.ui.screens.MyActivityScreen;
import com.tastetrack.ui.screens.PendingStatusScreen;
import com.tastetrack.ui.screens.ProfileSettingsScreen;
import com.tastetrack.ui.screens.ReportsScreen;
import com.tastetrack.ui.screens.ResidentRegisterScreen;
import com.tastetrack.ui.screens.StudentDashboardScreen;
import com.tastetrack.ui.screens.StudentRegisterScreen;
import com.tastetrack.ui.screens.StudentVerificationScreen;
import com.tastetrack.ui.screens.WelcomeLoginScreen;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.util.EnumMap;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;

/**
 * Top-level TasteTrack Swing window managing CardLayout screens,
 * the Midnight Slate sidebar, and the top workspace header bar.
 */
public class MainFrame extends JFrame {
    private final AppController controller;
    private final SidebarNav sidebar;
    private final JPanel topBar = new JPanel(new BorderLayout());
    private final JLabel topTitleLabel = new JLabel("TasteTrack");
    private final JPanel topBadgesPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel screenContainer = new JPanel(cardLayout);
    private final Map<ScreenId, BaseScreen> screens = new EnumMap<>(ScreenId.class);

    public MainFrame(AppController controller) {
        super("TasteTrack — Verified Hostel Food Feedback & Discussion System");
        this.controller = controller;
        this.sidebar = new SidebarNav(controller::navigate, controller::logout);

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1100, 720));
        setPreferredSize(new Dimension(1280, 820));
        setLayout(new BorderLayout());
        getContentPane().setBackground(Theme.CANVAS_BG);

        buildTopBar();

        JPanel rightWorkspace = new JPanel(new BorderLayout());
        rightWorkspace.setOpaque(false);
        rightWorkspace.add(topBar, BorderLayout.NORTH);
        rightWorkspace.add(screenContainer, BorderLayout.CENTER);

        sidebar.setVisible(false);
        topBar.setVisible(false);
        add(sidebar, BorderLayout.WEST);
        add(rightWorkspace, BorderLayout.CENTER);

        registerScreens();
        pack();
        setLocationRelativeTo(null);
    }

    private void buildTopBar() {
        topBar.setBackground(Color.WHITE);
        topBar.setPreferredSize(new Dimension(800, 54));
        topBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER_LIGHT),
                new EmptyBorder(10, 24, 10, 24)
        ));
        topTitleLabel.setFont(Theme.FONT_H2);
        topTitleLabel.setForeground(Theme.TEXT_PRIMARY);
        topBadgesPanel.setOpaque(false);

        topBar.add(topTitleLabel, BorderLayout.WEST);
        topBar.add(topBadgesPanel, BorderLayout.EAST);
    }

    private void registerScreens() {
        addScreen(ScreenId.WELCOME_LOGIN, new WelcomeLoginScreen(controller));
        addScreen(ScreenId.STUDENT_REGISTER, new StudentRegisterScreen(controller));
        addScreen(ScreenId.PENDING_STATUS, new PendingStatusScreen(controller));
        addScreen(ScreenId.STUDENT_DASHBOARD, new StudentDashboardScreen(controller));
        addScreen(ScreenId.DAILY_MENU, new DailyMenuScreen(controller));
        addScreen(ScreenId.FEEDBACK_FORM, new FeedbackFormScreen(controller));
        addScreen(ScreenId.COMMUNITY_FEED, new CommunityFeedScreen(controller));
        addScreen(ScreenId.FEEDBACK_DETAIL, new FeedbackDetailScreen(controller));
        addScreen(ScreenId.MY_ACTIVITY, new MyActivityScreen(controller));
        addScreen(ScreenId.ADMIN_DASHBOARD, new AdminDashboardScreen(controller));
        addScreen(ScreenId.STUDENT_VERIFICATION, new StudentVerificationScreen(controller));
        addScreen(ScreenId.RESIDENT_REGISTER, new ResidentRegisterScreen(controller));
        addScreen(ScreenId.FEEDBACK_MODERATION, new FeedbackModerationScreen(controller));
        addScreen(ScreenId.REPORTS, new ReportsScreen(controller));
        addScreen(ScreenId.PROFILE_SETTINGS, new ProfileSettingsScreen(controller));
    }

    private void addScreen(ScreenId id, BaseScreen screen) {
        screens.put(id, screen);
        screenContainer.add(screen, id.name());
    }

    public void configureShellForSession(UserSession session, String hostelName) {
        sidebar.configureForSession(session, hostelName);
        topBadgesPanel.removeAll();
        if (session != null) {
            topBadgesPanel.add(StatusChip.teal(hostelName));
            topBadgesPanel.add(StatusChip.amber(session.getRole().getDisplayLabel()));
            topBadgesPanel.add(StatusChip.neutral("Local Prototype Storage"));
        }
        topBadgesPanel.revalidate();
        topBadgesPanel.repaint();
    }

    public void showScreen(ScreenId screenId) {
        boolean showShell = screenId != ScreenId.WELCOME_LOGIN
                && screenId != ScreenId.STUDENT_REGISTER
                && screenId != ScreenId.PENDING_STATUS;
        sidebar.setVisible(showShell);
        topBar.setVisible(showShell);
        sidebar.setActiveScreen(screenId);
        topTitleLabel.setText(labelForScreen(screenId));

        cardLayout.show(screenContainer, screenId.name());
        BaseScreen target = screens.get(screenId);
        if (target != null) {
            target.onShow();
        }
    }

    private static String labelForScreen(ScreenId id) {
        return switch (id) {
            case STUDENT_DASHBOARD -> "Resident Dashboard";
            case DAILY_MENU -> "Daily Hostel Menu";
            case FEEDBACK_FORM -> "Submit Meal Feedback";
            case COMMUNITY_FEED -> "Community Feedback Feed";
            case FEEDBACK_DETAIL -> "Feedback Discussion";
            case MY_ACTIVITY -> "My Feedback & Activity";
            case ADMIN_DASHBOARD -> "Administrator Dashboard";
            case STUDENT_VERIFICATION -> "Student Verification";
            case RESIDENT_REGISTER -> "Hostel Resident Register";
            case FEEDBACK_MODERATION -> "Moderation & Official Action";
            case REPORTS -> "Hostel Quality Reports";
            case PROFILE_SETTINGS -> "Profile, Privacy & Settings";
            default -> "TasteTrack";
        };
    }
}
