package com.tastetrack.ui.components;

import com.tastetrack.ui.Theme;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.RoundRectangle2D;
import javax.swing.JPanel;

/**
 * Rounded card surface with soft multi-layer shadow, crisp border, and optional top accent bar.
 */
public class RoundedPanel extends JPanel {
    private int radius = Theme.RADIUS_CARD;
    private Color borderColor = Theme.BORDER_LIGHT;
    private Color topAccentColor = null;
    private boolean elevated = true;

    public RoundedPanel() {
        setOpaque(false);
        setBackground(Theme.CARD_BG);
    }

    public RoundedPanel(LayoutManager layout) {
        super(layout);
        setOpaque(false);
        setBackground(Theme.CARD_BG);
    }

    public RoundedPanel(LayoutManager layout, int radius) {
        super(layout);
        this.radius = radius;
        setOpaque(false);
        setBackground(Theme.CARD_BG);
    }

    public void setBorderColor(Color borderColor) {
        this.borderColor = borderColor;
        repaint();
    }

    public void setTopAccentColor(Color topAccentColor) {
        this.topAccentColor = topAccentColor;
        repaint();
    }

    public void setElevated(boolean elevated) {
        this.elevated = elevated;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();
        int shadowPad = elevated ? 3 : 0;

        if (elevated) {
            g2.setColor(new Color(15, 23, 42, 10));
            g2.fill(new RoundRectangle2D.Float(1, 3, w - 2, h - 4, radius + 1, radius + 1));
            g2.setColor(new Color(15, 23, 42, 14));
            g2.fill(new RoundRectangle2D.Float(1, 2, w - 3, h - 4, radius, radius));
        }

        RoundRectangle2D.Float cardShape = new RoundRectangle2D.Float(
                0, 0, w - 1 - (shadowPad > 0 ? 1 : 0), h - 1 - shadowPad, radius, radius);
        g2.setColor(getBackground());
        g2.fill(cardShape);

        if (topAccentColor != null) {
            Shape oldClip = g2.getClip();
            g2.clip(cardShape);
            g2.setColor(topAccentColor);
            g2.fillRect(0, 0, w, 4);
            g2.setClip(oldClip);
        }

        if (borderColor != null) {
            g2.setColor(borderColor);
            g2.draw(new RoundRectangle2D.Float(0.5f, 0.5f, w - 2 - (shadowPad > 0 ? 1 : 0), h - 2 - shadowPad, radius, radius));
        }
        g2.dispose();
        super.paintComponent(g);
    }
}
