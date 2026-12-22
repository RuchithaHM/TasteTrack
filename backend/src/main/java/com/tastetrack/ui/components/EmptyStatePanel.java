package com.tastetrack.ui.components;

import com.tastetrack.ui.IconFactory;
import com.tastetrack.ui.Theme;

import java.awt.Component;
import java.awt.Dimension;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.border.EmptyBorder;

/**
 * Friendly empty-state card with Java2D icon, explanation, and optional call-to-action button.
 */
public class EmptyStatePanel extends RoundedPanel {
    public EmptyStatePanel(String title, String message, String ctaLabel, Runnable onCta) {
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBorder(new EmptyBorder(32, 24, 32, 24));
        setMaximumSize(new Dimension(Integer.MAX_VALUE, 240));

        JLabel iconLabel = new JLabel(IconFactory.of(IconFactory.Kind.EMPTY_PLATE, 40, Theme.TEAL_PRIMARY));
        iconLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(Theme.FONT_H2);
        titleLabel.setForeground(Theme.TEXT_PRIMARY);
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel msgLabel = new JLabel("<html><div style='text-align:center;width:360px;'>" + escapeHtml(message) + "</div></html>");
        msgLabel.setFont(Theme.FONT_BODY);
        msgLabel.setForeground(Theme.TEXT_SECONDARY);
        msgLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        add(iconLabel);
        add(Box.createVerticalStrut(10));
        add(titleLabel);
        add(Box.createVerticalStrut(6));
        add(msgLabel);

        if (ctaLabel != null && onCta != null) {
            add(Box.createVerticalStrut(14));
            RoundedButton btn = new RoundedButton(ctaLabel, RoundedButton.Variant.PRIMARY);
            btn.setAlignmentX(Component.CENTER_ALIGNMENT);
            btn.addActionListener(e -> onCta.run());
            add(btn);
        }
    }

    private static String escapeHtml(String text) {
        return text == null ? "" : text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
