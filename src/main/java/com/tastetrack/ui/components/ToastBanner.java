package com.tastetrack.ui.components;

import com.tastetrack.ui.Theme;

import java.awt.BorderLayout;
import java.awt.Color;
import javax.swing.JLabel;
import javax.swing.border.EmptyBorder;

/**
 * Inline notification banner for confirmations, warnings, and validation errors.
 */
public class ToastBanner extends RoundedPanel {
    public enum Kind {
        INFO, SUCCESS, WARNING, ERROR
    }

    private final JLabel messageLabel = new JLabel();

    public ToastBanner() {
        super(new BorderLayout(), 8);
        setElevated(false);
        setBorder(new EmptyBorder(10, 14, 10, 14));
        messageLabel.setFont(Theme.FONT_BODY_BOLD);
        add(messageLabel, BorderLayout.CENTER);
        setVisible(false);
    }

    public void showMessage(Kind kind, String text) {
        Color bg;
        Color fg;
        Color border;
        switch (kind) {
            case SUCCESS -> {
                bg = Theme.SUCCESS_BG;
                fg = Theme.SUCCESS_FG;
                border = new Color(134, 239, 172);
            }
            case WARNING -> {
                bg = Theme.WARNING_BG;
                fg = Theme.WARNING_FG;
                border = new Color(252, 211, 77);
            }
            case ERROR -> {
                bg = Theme.DANGER_BG;
                fg = Theme.DANGER_FG;
                border = new Color(252, 165, 165);
            }
            default -> {
                bg = Theme.INFO_BG;
                fg = Theme.INFO_FG;
                border = new Color(147, 197, 253);
            }
        }
        setBackground(bg);
        setBorderColor(border);
        messageLabel.setForeground(fg);
        messageLabel.setText("<html>" + escapeHtml(text) + "</html>");
        setVisible(true);
        revalidate();
        repaint();
    }

    public void clear() {
        setVisible(false);
        messageLabel.setText("");
    }

    private static String escapeHtml(String s) {
        return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
