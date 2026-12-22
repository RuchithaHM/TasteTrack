package com.tastetrack.ui.components;

import com.tastetrack.model.AccountStatus;
import com.tastetrack.model.ComplaintStatus;
import com.tastetrack.ui.Theme;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import javax.swing.JLabel;
import javax.swing.border.EmptyBorder;

/**
 * Pill-shaped status badge that always displays a clear text label alongside color.
 */
public class StatusChip extends JLabel {
    private Color bgColor;
    private Color fgColor;

    public StatusChip(String text, Color bgColor, Color fgColor) {
        super(text);
        this.bgColor = bgColor;
        this.fgColor = fgColor;
        setFont(Theme.FONT_SMALL_BOLD);
        setForeground(fgColor);
        setOpaque(false);
        setBorder(new EmptyBorder(4, 10, 4, 10));
    }

    public static StatusChip forAccountStatus(AccountStatus status) {
        return switch (status) {
            case APPROVED -> new StatusChip(status.getDisplayLabel(), Theme.SUCCESS_BG, Theme.SUCCESS_FG);
            case PENDING -> new StatusChip(status.getDisplayLabel(), Theme.WARNING_BG, Theme.WARNING_FG);
            case REJECTED, SUSPENDED, REVOKED ->
                    new StatusChip(status.getDisplayLabel(), Theme.DANGER_BG, Theme.DANGER_FG);
        };
    }

    public static StatusChip forComplaintStatus(ComplaintStatus status) {
        return switch (status) {
            case OPEN -> new StatusChip(status.getDisplayLabel(), Theme.WARNING_BG, Theme.WARNING_FG);
            case ACKNOWLEDGED -> new StatusChip(status.getDisplayLabel(), Theme.INFO_BG, Theme.INFO_FG);
            case IN_PROGRESS -> new StatusChip(status.getDisplayLabel(), Theme.TEAL_SOFT, Theme.TEAL_DARK);
            case RESOLVED -> new StatusChip(status.getDisplayLabel(), Theme.SUCCESS_BG, Theme.SUCCESS_FG);
            case REOPENED -> new StatusChip(status.getDisplayLabel(), Theme.DANGER_BG, Theme.DANGER_FG);
        };
    }

    public static StatusChip neutral(String text) {
        return new StatusChip(text, Theme.NEUTRAL_CHIP_BG, Theme.NEUTRAL_CHIP_FG);
    }

    public static StatusChip teal(String text) {
        return new StatusChip(text, Theme.TEAL_SOFT, Theme.TEAL_DARK);
    }

    public static StatusChip amber(String text) {
        return new StatusChip(text, Theme.AMBER_SOFT, Theme.AMBER_TEXT);
    }

    @Override
    public Dimension getPreferredSize() {
        FontMetrics fm = getFontMetrics(getFont());
        int w = fm.stringWidth(getText()) + 22;
        int h = fm.getHeight() + 8;
        return new Dimension(w, h);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(bgColor);
        g2.fill(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, Theme.RADIUS_CHIP * 2f, Theme.RADIUS_CHIP * 2f));
        g2.dispose();
        setForeground(fgColor);
        super.paintComponent(g);
    }
}
