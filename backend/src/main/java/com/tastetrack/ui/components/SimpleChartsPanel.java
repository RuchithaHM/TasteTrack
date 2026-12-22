package com.tastetrack.ui.components;

import com.tastetrack.reporting.CategoryAverages;
import com.tastetrack.reporting.TrendPoint;
import com.tastetrack.ui.Theme;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.List;
import javax.swing.JPanel;

/**
 * Clean Java2D chart components with dashed gridlines, gradient bars,
 * and shaded area trend curves (zero external chart dependencies).
 */
public final class SimpleChartsPanel {
    private SimpleChartsPanel() {
    }

    public static class CategoryBarChart extends JPanel {
        private CategoryAverages averages = new CategoryAverages(0, 0, 0, 0, 0, 0);

        public CategoryBarChart() {
            setOpaque(false);
            setPreferredSize(new Dimension(440, 240));
        }

        public void setAverages(CategoryAverages averages) {
            this.averages = averages != null ? averages : new CategoryAverages(0, 0, 0, 0, 0, 0);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            if (averages.sampleSize() == 0) {
                drawEmpty(g2, w, h, "No feedback ratings yet for this filter (n = 0).");
                g2.dispose();
                return;
            }

            String[] labels = {"Taste", "Quality", "Quantity", "Hygiene", "Overall"};
            double[] values = {
                    averages.taste(),
                    averages.quality(),
                    averages.quantity(),
                    averages.hygiene(),
                    averages.overall()
            };
            Color[] colors = {
                    Theme.TEAL_PRIMARY,
                    new Color(99, 102, 241),
                    Theme.AMBER_ACCENT,
                    new Color(22, 163, 74),
                    Theme.NAVY_SIDEBAR
            };

            int padLeft = 36;
            int padRight = 18;
            int padTop = 26;
            int padBottom = 38;
            int chartW = Math.max(80, w - padLeft - padRight);
            int chartH = Math.max(60, h - padTop - padBottom);

            g2.setFont(Theme.FONT_CAPTION);
            BasicStroke dashed = new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER,
                    10f, new float[]{4f, 4f}, 0f);
            for (int tick = 0; tick <= 5; tick++) {
                int y = padTop + chartH - (int) ((tick / 5.0) * chartH);
                g2.setColor(Theme.BORDER_LIGHT);
                g2.setStroke(tick == 0 ? new BasicStroke(1.2f) : dashed);
                g2.drawLine(padLeft, y, padLeft + chartW, y);
                g2.setColor(Theme.TEXT_SECONDARY);
                g2.drawString(String.valueOf(tick), 12, y + 4);
            }

            int slotW = chartW / labels.length;
            int barW = Math.min(48, Math.max(22, slotW - 22));
            FontMetrics fm = g2.getFontMetrics();

            for (int i = 0; i < labels.length; i++) {
                int barH = (int) Math.round((values[i] / 5.0) * chartH);
                int x = padLeft + i * slotW + (slotW - barW) / 2;
                int y = padTop + chartH - barH;

                Color topCol = colors[i];
                Color botCol = new Color(topCol.getRed(), topCol.getGreen(), topCol.getBlue(), 185);
                g2.setPaint(new GradientPaint(x, y, topCol, x, y + Math.max(6, barH), botCol));
                g2.fill(new RoundRectangle2D.Float(x, y, barW, Math.max(4, barH), 9, 9));

                String valStr = String.format("%.2f", values[i]);
                g2.setColor(Theme.TEXT_PRIMARY);
                g2.setFont(Theme.FONT_SMALL_BOLD);
                g2.drawString(valStr, x + (barW - fm.stringWidth(valStr)) / 2, y - 6);

                g2.setFont(Theme.FONT_CAPTION);
                g2.setColor(Theme.TEXT_SECONDARY);
                g2.drawString(labels[i], x + (barW - fm.stringWidth(labels[i])) / 2, padTop + chartH + 18);
            }
            g2.dispose();
        }
    }

    public static class TrendLineChart extends JPanel {
        private List<TrendPoint> points = List.of();

        public TrendLineChart() {
            setOpaque(false);
            setPreferredSize(new Dimension(440, 240));
        }

        public void setPoints(List<TrendPoint> points) {
            this.points = points != null ? points : List.of();
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            if (points.isEmpty()) {
                drawEmpty(g2, w, h, "No rating trend points available.");
                g2.dispose();
                return;
            }

            int padLeft = 36;
            int padRight = 24;
            int padTop = 26;
            int padBottom = 42;
            int chartW = Math.max(80, w - padLeft - padRight);
            int chartH = Math.max(60, h - padTop - padBottom);

            g2.setFont(Theme.FONT_CAPTION);
            BasicStroke dashed = new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER,
                    10f, new float[]{4f, 4f}, 0f);
            for (int tick = 0; tick <= 5; tick++) {
                int y = padTop + chartH - (int) ((tick / 5.0) * chartH);
                g2.setColor(Theme.BORDER_LIGHT);
                g2.setStroke(tick == 0 ? new BasicStroke(1.2f) : dashed);
                g2.drawLine(padLeft, y, padLeft + chartW, y);
                g2.setColor(Theme.TEXT_SECONDARY);
                g2.drawString(String.valueOf(tick), 12, y + 4);
            }

            int count = points.size();
            int[] xs = new int[count];
            int[] ys = new int[count];
            for (int i = 0; i < count; i++) {
                xs[i] = count == 1
                        ? padLeft + chartW / 2
                        : padLeft + (int) Math.round((i / (double) (count - 1)) * chartW);
                ys[i] = padTop + chartH - (int) Math.round((points.get(i).averageOverall() / 5.0) * chartH);
            }

            if (count > 1) {
                Path2D area = new Path2D.Float();
                area.moveTo(xs[0], padTop + chartH);
                for (int i = 0; i < count; i++) {
                    area.lineTo(xs[i], ys[i]);
                }
                area.lineTo(xs[count - 1], padTop + chartH);
                area.closePath();
                g2.setPaint(new GradientPaint(0, padTop,
                        new Color(79, 70, 229, 55),
                        0, padTop + chartH,
                        new Color(79, 70, 229, 5)));
                g2.fill(area);
            }

            g2.setColor(Theme.TEAL_PRIMARY);
            g2.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            for (int i = 0; i < count - 1; i++) {
                g2.drawLine(xs[i], ys[i], xs[i + 1], ys[i + 1]);
            }

            FontMetrics fm = g2.getFontMetrics();
            int labelStep = Math.max(1, count / 5);
            for (int i = 0; i < count; i++) {
                TrendPoint pt = points.get(i);
                g2.setColor(Theme.AMBER_ACCENT);
                g2.fill(new Ellipse2D.Float(xs[i] - 5, ys[i] - 5, 10, 10));
                g2.setColor(Color.WHITE);
                g2.setStroke(new BasicStroke(2f));
                g2.draw(new Ellipse2D.Float(xs[i] - 5, ys[i] - 5, 10, 10));

                String valLabel = String.format("%.1f (n=%d)", pt.averageOverall(), pt.sampleSize());
                g2.setColor(Theme.TEXT_PRIMARY);
                g2.drawString(valLabel, Math.max(padLeft, xs[i] - fm.stringWidth(valLabel) / 2), Math.max(14, ys[i] - 10));

                if (i % labelStep == 0 || i == count - 1) {
                    String shortLbl = pt.label().length() > 10 ? pt.label().substring(5) : pt.label();
                    g2.setColor(Theme.TEXT_SECONDARY);
                    g2.drawString(shortLbl, Math.max(padLeft, xs[i] - fm.stringWidth(shortLbl) / 2), padTop + chartH + 18);
                }
            }
            g2.dispose();
        }
    }

    private static void drawEmpty(Graphics2D g2, int w, int h, String message) {
        g2.setFont(Theme.FONT_BODY);
        g2.setColor(Theme.TEXT_SECONDARY);
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(message, Math.max(12, (w - fm.stringWidth(message)) / 2), h / 2);
    }
}
