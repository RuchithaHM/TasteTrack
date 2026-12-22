package com.tastetrack.ui.components;

import com.tastetrack.ui.Theme;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import javax.swing.BorderFactory;
import javax.swing.JButton;

/**
 * Sleek rounded button with crisp hover, pressed, disabled, and keyboard focus states.
 */
public class RoundedButton extends JButton {
    public enum Variant {
        PRIMARY,
        SECONDARY,
        AMBER,
        DANGER,
        GHOST
    }

    private Variant variant;
    private boolean hovered = false;
    private boolean focused = false;

    public RoundedButton(String text) {
        this(text, Variant.PRIMARY);
    }

    public RoundedButton(String text, Variant variant) {
        super(text);
        this.variant = variant;
        setOpaque(false);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setFont(Theme.FONT_BODY_BOLD);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setBorder(BorderFactory.createEmptyBorder(9, 18, 9, 18));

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
        });
        addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                focused = true;
                repaint();
            }

            @Override
            public void focusLost(FocusEvent e) {
                focused = false;
                repaint();
            }
        });
    }

    public void setVariant(Variant variant) {
        this.variant = variant;
        repaint();
    }

    @Override
    public Dimension getPreferredSize() {
        Dimension d = super.getPreferredSize();
        return new Dimension(Math.max(d.width, 84), Math.max(d.height, 36));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        Color bg;
        Color fg;
        Color border = null;

        boolean enabled = isEnabled();
        boolean pressed = getModel().isPressed();

        switch (variant) {
            case PRIMARY -> {
                bg = !enabled ? new Color(165, 180, 252)
                        : pressed ? Theme.TEAL_DARK
                        : hovered ? Theme.TEAL_DARK
                        : Theme.TEAL_PRIMARY;
                fg = Color.WHITE;
            }
            case AMBER -> {
                bg = !enabled ? new Color(253, 186, 116)
                        : pressed ? Theme.AMBER_TEXT
                        : hovered ? new Color(194, 65, 12)
                        : Theme.AMBER_ACCENT;
                fg = Color.WHITE;
            }
            case DANGER -> {
                bg = !enabled ? new Color(252, 165, 165)
                        : pressed ? Theme.DANGER_DARK
                        : hovered ? Theme.DANGER_DARK
                        : Theme.DANGER_PRIMARY;
                fg = Color.WHITE;
            }
            case SECONDARY -> {
                bg = !enabled ? Theme.CARD_SUBTLE_BG
                        : pressed ? Theme.BORDER_LIGHT
                        : hovered ? Theme.CARD_SUBTLE_BG
                        : Color.WHITE;
                fg = enabled ? Theme.TEXT_PRIMARY : Theme.TEXT_SECONDARY;
                border = hovered ? Theme.TEXT_SECONDARY : Theme.BORDER_LIGHT;
            }
            case GHOST -> {
                bg = hovered ? Theme.TEAL_SOFT : new Color(0, 0, 0, 0);
                fg = Theme.TEAL_DARK;
            }
            default -> {
                bg = Theme.TEAL_PRIMARY;
                fg = Color.WHITE;
            }
        }

        int w = getWidth();
        int h = getHeight();
        g2.setColor(bg);
        g2.fill(new RoundRectangle2D.Float(1, 1, w - 2, h - 2, Theme.RADIUS_BUTTON, Theme.RADIUS_BUTTON));

        if (border != null) {
            g2.setColor(border);
            g2.draw(new RoundRectangle2D.Float(1, 1, w - 3, h - 3, Theme.RADIUS_BUTTON, Theme.RADIUS_BUTTON));
        }

        if (focused) {
            g2.setColor(Theme.TEAL_DARK);
            g2.setStroke(new BasicStroke(1.6f));
            g2.draw(new RoundRectangle2D.Float(0.5f, 0.5f, w - 2, h - 2, Theme.RADIUS_BUTTON + 1, Theme.RADIUS_BUTTON + 1));
        }

        g2.setColor(fg);
        g2.setFont(getFont());
        FontMetrics fm = g2.getFontMetrics();
        int textX = (w - fm.stringWidth(getText())) / 2;
        int textY = (h - fm.getHeight()) / 2 + fm.getAscent();
        g2.drawString(getText(), textX, textY);

        g2.dispose();
    }
}
