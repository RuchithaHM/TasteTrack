package com.tastetrack.ui.components;

import com.tastetrack.model.UserRole;
import com.tastetrack.model.UserSession;
import com.tastetrack.ui.IconFactory;
import com.tastetrack.ui.ScreenId;
import com.tastetrack.ui.Theme;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;

/**
 * Midnight Slate navigation sidebar with Royal Indigo active pill,
 * section header, and sleek session card.
 */
public class SidebarNav extends JPanel {
    private final JPanel navList = new JPanel();
    private final JLabel userNameLabel = new JLabel();
    private final JLabel userRoleLabel = new JLabel();
    private final List<NavItemButton> items = new ArrayList<>();
    private final Consumer<ScreenId> onNavigate;
    private final Runnable onLogout;
    private ScreenId activeScreen;

    public SidebarNav(Consumer<ScreenId> onNavigate, Runnable onLogout) {
        this.onNavigate = onNavigate;
        this.onLogout = onLogout;

        setLayout(new BorderLayout());
        setBackground(Theme.NAVY_SIDEBAR);
        setPreferredSize(new Dimension(252, 700));
        setBorder(new EmptyBorder(22, 14, 18, 14));

        // Brand Header
        JPanel brandPanel = new JPanel();
        brandPanel.setOpaque(false);
        brandPanel.setLayout(new BoxLayout(brandPanel, BoxLayout.Y_AXIS));
        brandPanel.setBorder(new EmptyBorder(0, 8, 22, 8));

        JLabel title = new JLabel("TasteTrack");
        title.setIcon(IconFactory.of(IconFactory.Kind.SHIELD_CHECK, 22, Theme.AMBER_ACCENT));
        title.setIconTextGap(10);
        title.setFont(Theme.FONT_H1);
        title.setForeground(Color.WHITE);

        JLabel subtitle = new JLabel("Hostel Dining & Moderation");
        subtitle.setFont(Theme.FONT_CAPTION);
        subtitle.setForeground(Theme.TEXT_MUTED_DARK);
        subtitle.setBorder(new EmptyBorder(3, 32, 0, 0));

        brandPanel.add(title);
        brandPanel.add(subtitle);
        add(brandPanel, BorderLayout.NORTH);

        // Navigation Items
        navList.setOpaque(false);
        navList.setLayout(new BoxLayout(navList, BoxLayout.Y_AXIS));
        add(navList, BorderLayout.CENTER);

        // Footer User Card & Logout
        JPanel footer = new JPanel();
        footer.setOpaque(false);
        footer.setLayout(new BoxLayout(footer, BoxLayout.Y_AXIS));
        footer.setBorder(new EmptyBorder(14, 4, 0, 4));

        RoundedPanel userBox = new RoundedPanel();
        userBox.setElevated(false);
        userBox.setBackground(Theme.NAVY_DEEP);
        userBox.setBorderColor(Theme.NAVY_SIDEBAR_HOVER);
        userBox.setLayout(new BoxLayout(userBox, BoxLayout.Y_AXIS));
        userBox.setBorder(new EmptyBorder(10, 12, 10, 12));
        userBox.setAlignmentX(LEFT_ALIGNMENT);
        userBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));

        userNameLabel.setFont(Theme.FONT_BODY_BOLD);
        userNameLabel.setForeground(Color.WHITE);
        userRoleLabel.setFont(Theme.FONT_CAPTION);
        userRoleLabel.setForeground(Theme.TEXT_MUTED_DARK);
        userBox.add(userNameLabel);
        userBox.add(Box.createVerticalStrut(2));
        userBox.add(userRoleLabel);

        NavItemButton logoutBtn = new NavItemButton("Sign Out", IconFactory.Kind.LOGOUT, null, () -> this.onLogout.run());
        footer.add(userBox);
        footer.add(Box.createVerticalStrut(10));
        footer.add(logoutBtn);
        add(footer, BorderLayout.SOUTH);
    }

    public void configureForSession(UserSession session, String hostelName) {
        navList.removeAll();
        items.clear();

        if (session == null) {
            userNameLabel.setText("Guest");
            userRoleLabel.setText("Not signed in");
            revalidate();
            repaint();
            return;
        }

        userNameLabel.setText(session.getDisplayName());
        userRoleLabel.setText(session.getRole().getDisplayLabel() + " • " + hostelName);

        addSectionHeader(session.getRole() == UserRole.STUDENT ? "RESIDENT WORKSPACE" : "ADMIN CONSOLE");

        if (session.getRole() == UserRole.STUDENT) {
            addNavItem("Dashboard", IconFactory.Kind.DASHBOARD, ScreenId.STUDENT_DASHBOARD);
            addNavItem("Daily Menu", IconFactory.Kind.MENU, ScreenId.DAILY_MENU);
            addNavItem("Submit Feedback", IconFactory.Kind.FEEDBACK, ScreenId.FEEDBACK_FORM);
            addNavItem("Community Feed", IconFactory.Kind.COMMUNITY, ScreenId.COMMUNITY_FEED);
            addNavItem("My Activity", IconFactory.Kind.ACTIVITY, ScreenId.MY_ACTIVITY);
            addSectionHeader("INSIGHTS & ACCOUNT");
            addNavItem("Hostel Reports", IconFactory.Kind.REPORTS, ScreenId.REPORTS);
            addNavItem("Profile & Privacy", IconFactory.Kind.SETTINGS, ScreenId.PROFILE_SETTINGS);
        } else {
            addNavItem("Admin Dashboard", IconFactory.Kind.DASHBOARD, ScreenId.ADMIN_DASHBOARD);
            addNavItem("Verify Students", IconFactory.Kind.VERIFY, ScreenId.STUDENT_VERIFICATION);
            addNavItem("Resident Register", IconFactory.Kind.RESIDENTS, ScreenId.RESIDENT_REGISTER);
            addNavItem("Daily Menus", IconFactory.Kind.MENU, ScreenId.DAILY_MENU);
            addNavItem("Moderation & Action", IconFactory.Kind.MODERATION, ScreenId.FEEDBACK_MODERATION);
            addNavItem("Community View", IconFactory.Kind.COMMUNITY, ScreenId.COMMUNITY_FEED);
            addSectionHeader("ANALYTICS & SYSTEM");
            addNavItem("Reports & Export", IconFactory.Kind.REPORTS, ScreenId.REPORTS);
            addNavItem("Settings & Backup", IconFactory.Kind.SETTINGS, ScreenId.PROFILE_SETTINGS);
        }
        revalidate();
        repaint();
    }

    private void addSectionHeader(String text) {
        JLabel hdr = new JLabel(text);
        hdr.setFont(Theme.FONT_CAPTION);
        hdr.setForeground(Theme.TEXT_MUTED_DARK);
        hdr.setBorder(new EmptyBorder(10, 12, 6, 8));
        hdr.setAlignmentX(LEFT_ALIGNMENT);
        navList.add(hdr);
    }

    public void setActiveScreen(ScreenId screenId) {
        this.activeScreen = screenId;
        for (NavItemButton btn : items) {
            btn.setActive(btn.screenId == screenId);
        }
        repaint();
    }

    private void addNavItem(String label, IconFactory.Kind iconKind, ScreenId screenId) {
        NavItemButton btn = new NavItemButton(label, iconKind, screenId, () -> onNavigate.accept(screenId));
        btn.setActive(screenId == activeScreen);
        items.add(btn);
        navList.add(btn);
        navList.add(Box.createVerticalStrut(4));
    }

    private static final class NavItemButton extends JPanel {
        private final ScreenId screenId;
        private final JLabel label;
        private final IconFactory.Kind iconKind;
        private boolean active;
        private boolean hovered;

        NavItemButton(String text, IconFactory.Kind iconKind, ScreenId screenId, Runnable onClick) {
            this.screenId = screenId;
            this.iconKind = iconKind;

            setLayout(new BorderLayout());
            setOpaque(false);
            setAlignmentX(LEFT_ALIGNMENT);
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
            setPreferredSize(new Dimension(222, 40));
            setBorder(new EmptyBorder(0, 12, 0, 12));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

            label = new JLabel(text);
            label.setFont(Theme.FONT_BODY_BOLD);
            label.setIconTextGap(12);
            add(label, BorderLayout.CENTER);
            updateVisuals();

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hovered = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hovered = false;
                    repaint();
                }

                @Override
                public void mouseClicked(MouseEvent e) {
                    onClick.run();
                }
            });
        }

        void setActive(boolean active) {
            this.active = active;
            updateVisuals();
            repaint();
        }

        private void updateVisuals() {
            Color fg = active ? Color.WHITE : Theme.TEXT_ON_DARK;
            label.setForeground(fg);
            label.setIcon(IconFactory.of(iconKind, 17, active ? Color.WHITE : Theme.TEXT_MUTED_DARK));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (active) {
                g2.setColor(Theme.NAVY_SIDEBAR_ACTIVE);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 9, 9));
                g2.setColor(Theme.AMBER_ACCENT);
                g2.fill(new RoundRectangle2D.Float(0, 7, 4, getHeight() - 14, 3, 3));
            } else if (hovered) {
                g2.setColor(Theme.NAVY_SIDEBAR_HOVER);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 9, 9));
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }
}
