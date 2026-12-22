package com.tastetrack.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import javax.swing.Icon;

/**
 * Crisp Java2D vector icons (no external images or emoji dependencies).
 */
public final class IconFactory {
    private IconFactory() {
    }

    public enum Kind {
        DASHBOARD,
        MENU,
        FEEDBACK,
        COMMUNITY,
        ACTIVITY,
        VERIFY,
        RESIDENTS,
        MODERATION,
        REPORTS,
        SETTINGS,
        LOGOUT,
        STAR_FILLED,
        STAR_OUTLINE,
        SHIELD_CHECK,
        SUPPORT_UP,
        COMMENT,
        ALERT,
        EMPTY_PLATE
    }

    public static Icon of(Kind kind, int size, Color color) {
        return new VectorIcon(kind, size, color);
    }

    private record VectorIcon(Kind kind, int size, Color color) implements Icon {
        @Override
        public int getIconWidth() {
            return size;
        }

        @Override
        public int getIconHeight() {
            return size;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.translate(x, y);
            g2.setColor(color);
            float s = size;
            g2.setStroke(new BasicStroke(Math.max(1.4f, s / 11f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

            switch (kind) {
                case DASHBOARD -> {
                    float w = s * 0.34f;
                    g2.draw(new RoundRectangle2D.Float(s * 0.12f, s * 0.12f, w, w, 3, 3));
                    g2.draw(new RoundRectangle2D.Float(s * 0.54f, s * 0.12f, w, w, 3, 3));
                    g2.draw(new RoundRectangle2D.Float(s * 0.12f, s * 0.54f, w, w, 3, 3));
                    g2.draw(new RoundRectangle2D.Float(s * 0.54f, s * 0.54f, w, w, 3, 3));
                }
                case MENU -> {
                    g2.draw(new RoundRectangle2D.Float(s * 0.18f, s * 0.12f, s * 0.64f, s * 0.76f, 4, 4));
                    g2.drawLine((int) (s * 0.32f), (int) (s * 0.34f), (int) (s * 0.68f), (int) (s * 0.34f));
                    g2.drawLine((int) (s * 0.32f), (int) (s * 0.52f), (int) (s * 0.68f), (int) (s * 0.52f));
                    g2.drawLine((int) (s * 0.32f), (int) (s * 0.70f), (int) (s * 0.56f), (int) (s * 0.70f));
                }
                case FEEDBACK -> {
                    g2.draw(new RoundRectangle2D.Float(s * 0.14f, s * 0.16f, s * 0.72f, s * 0.58f, 5, 5));
                    g2.drawLine((int) (s * 0.30f), (int) (s * 0.36f), (int) (s * 0.70f), (int) (s * 0.36f));
                    g2.drawLine((int) (s * 0.30f), (int) (s * 0.54f), (int) (s * 0.58f), (int) (s * 0.54f));
                    g2.drawLine((int) (s * 0.30f), (int) (s * 0.74f), (int) (s * 0.22f), (int) (s * 0.88f));
                }
                case COMMUNITY -> {
                    g2.draw(new Ellipse2D.Float(s * 0.28f, s * 0.16f, s * 0.26f, s * 0.26f));
                    g2.draw(new Arc2D.Float(s * 0.16f, s * 0.48f, s * 0.50f, s * 0.40f, 0, 180, Arc2D.OPEN));
                    g2.draw(new Ellipse2D.Float(s * 0.58f, s * 0.22f, s * 0.20f, s * 0.20f));
                    g2.draw(new Arc2D.Float(s * 0.52f, s * 0.52f, s * 0.34f, s * 0.32f, 0, 140, Arc2D.OPEN));
                }
                case ACTIVITY -> {
                    Path2D p = new Path2D.Float();
                    p.moveTo(s * 0.12f, s * 0.55f);
                    p.lineTo(s * 0.32f, s * 0.55f);
                    p.lineTo(s * 0.44f, s * 0.22f);
                    p.lineTo(s * 0.58f, s * 0.78f);
                    p.lineTo(s * 0.70f, s * 0.50f);
                    p.lineTo(s * 0.88f, s * 0.50f);
                    g2.draw(p);
                }
                case VERIFY, SHIELD_CHECK -> {
                    Path2D shield = new Path2D.Float();
                    shield.moveTo(s * 0.50f, s * 0.10f);
                    shield.lineTo(s * 0.84f, s * 0.24f);
                    shield.lineTo(s * 0.80f, s * 0.58f);
                    shield.quadTo(s * 0.72f, s * 0.80f, s * 0.50f, s * 0.90f);
                    shield.quadTo(s * 0.28f, s * 0.80f, s * 0.20f, s * 0.58f);
                    shield.lineTo(s * 0.16f, s * 0.24f);
                    shield.closePath();
                    g2.draw(shield);
                    Path2D check = new Path2D.Float();
                    check.moveTo(s * 0.34f, s * 0.52f);
                    check.lineTo(s * 0.46f, s * 0.64f);
                    check.lineTo(s * 0.68f, s * 0.38f);
                    g2.draw(check);
                }
                case RESIDENTS -> {
                    g2.draw(new RoundRectangle2D.Float(s * 0.14f, s * 0.18f, s * 0.72f, s * 0.64f, 5, 5));
                    g2.draw(new Ellipse2D.Float(s * 0.24f, s * 0.32f, s * 0.20f, s * 0.20f));
                    g2.drawLine((int) (s * 0.52f), (int) (s * 0.38f), (int) (s * 0.76f), (int) (s * 0.38f));
                    g2.drawLine((int) (s * 0.52f), (int) (s * 0.54f), (int) (s * 0.76f), (int) (s * 0.54f));
                    g2.drawLine((int) (s * 0.24f), (int) (s * 0.68f), (int) (s * 0.76f), (int) (s * 0.68f));
                }
                case MODERATION -> {
                    g2.draw(new RoundRectangle2D.Float(s * 0.16f, s * 0.18f, s * 0.68f, s * 0.64f, 5, 5));
                    g2.drawLine((int) (s * 0.30f), (int) (s * 0.38f), (int) (s * 0.70f), (int) (s * 0.38f));
                    g2.drawLine((int) (s * 0.30f), (int) (s * 0.56f), (int) (s * 0.60f), (int) (s * 0.56f));
                }
                case REPORTS -> {
                    g2.drawLine((int) (s * 0.16f), (int) (s * 0.84f), (int) (s * 0.86f), (int) (s * 0.84f));
                    g2.fill(new RoundRectangle2D.Float(s * 0.22f, s * 0.50f, s * 0.14f, s * 0.30f, 3, 3));
                    g2.fill(new RoundRectangle2D.Float(s * 0.44f, s * 0.30f, s * 0.14f, s * 0.50f, 3, 3));
                    g2.fill(new RoundRectangle2D.Float(s * 0.66f, s * 0.18f, s * 0.14f, s * 0.62f, 3, 3));
                }
                case SETTINGS -> {
                    g2.draw(new Ellipse2D.Float(s * 0.34f, s * 0.34f, s * 0.32f, s * 0.32f));
                    g2.draw(new Ellipse2D.Float(s * 0.16f, s * 0.16f, s * 0.68f, s * 0.68f));
                }
                case LOGOUT -> {
                    g2.drawLine((int) (s * 0.50f), (int) (s * 0.18f), (int) (s * 0.20f), (int) (s * 0.18f));
                    g2.drawLine((int) (s * 0.20f), (int) (s * 0.18f), (int) (s * 0.20f), (int) (s * 0.82f));
                    g2.drawLine((int) (s * 0.20f), (int) (s * 0.82f), (int) (s * 0.50f), (int) (s * 0.82f));
                    g2.drawLine((int) (s * 0.42f), (int) (s * 0.50f), (int) (s * 0.84f), (int) (s * 0.50f));
                    g2.drawLine((int) (s * 0.68f), (int) (s * 0.34f), (int) (s * 0.84f), (int) (s * 0.50f));
                    g2.drawLine((int) (s * 0.68f), (int) (s * 0.66f), (int) (s * 0.84f), (int) (s * 0.50f));
                }
                case STAR_FILLED, STAR_OUTLINE -> {
                    Path2D star = buildStar(s * 0.50f, s * 0.52f, s * 0.42f, s * 0.18f);
                    if (kind == Kind.STAR_FILLED) {
                        g2.fill(star);
                    } else {
                        g2.draw(star);
                    }
                }
                case SUPPORT_UP -> {
                    Path2D arrow = new Path2D.Float();
                    arrow.moveTo(s * 0.50f, s * 0.18f);
                    arrow.lineTo(s * 0.82f, s * 0.54f);
                    arrow.lineTo(s * 0.62f, s * 0.54f);
                    arrow.lineTo(s * 0.62f, s * 0.84f);
                    arrow.lineTo(s * 0.38f, s * 0.84f);
                    arrow.lineTo(s * 0.38f, s * 0.54f);
                    arrow.lineTo(s * 0.18f, s * 0.54f);
                    arrow.closePath();
                    g2.draw(arrow);
                }
                case COMMENT -> {
                    g2.draw(new RoundRectangle2D.Float(s * 0.14f, s * 0.18f, s * 0.72f, s * 0.54f, 5, 5));
                    g2.drawLine((int) (s * 0.32f), (int) (s * 0.72f), (int) (s * 0.24f), (int) (s * 0.86f));
                }
                case ALERT -> {
                    Path2D tri = new Path2D.Float();
                    tri.moveTo(s * 0.50f, s * 0.14f);
                    tri.lineTo(s * 0.86f, s * 0.82f);
                    tri.lineTo(s * 0.14f, s * 0.82f);
                    tri.closePath();
                    g2.draw(tri);
                    g2.drawLine((int) (s * 0.50f), (int) (s * 0.38f), (int) (s * 0.50f), (int) (s * 0.58f));
                    g2.fill(new Ellipse2D.Float(s * 0.46f, s * 0.66f, s * 0.08f, s * 0.08f));
                }
                case EMPTY_PLATE -> {
                    g2.draw(new Ellipse2D.Float(s * 0.14f, s * 0.14f, s * 0.72f, s * 0.72f));
                    g2.draw(new Ellipse2D.Float(s * 0.28f, s * 0.28f, s * 0.44f, s * 0.44f));
                }
            }
            g2.dispose();
        }

        private static Path2D buildStar(float cx, float cy, float outerR, float innerR) {
            Path2D path = new Path2D.Float();
            for (int i = 0; i < 10; i++) {
                double angle = Math.toRadians(-90 + i * 36);
                float r = (i % 2 == 0) ? outerR : innerR;
                float px = cx + (float) (Math.cos(angle) * r);
                float py = cy + (float) (Math.sin(angle) * r);
                if (i == 0) {
                    path.moveTo(px, py);
                } else {
                    path.lineTo(px, py);
                }
            }
            path.closePath();
            return path;
        }
    }
}
