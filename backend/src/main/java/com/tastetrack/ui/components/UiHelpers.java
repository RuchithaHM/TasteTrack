package com.tastetrack.ui.components;

import com.tastetrack.ui.Theme;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;

/**
 * Shared Swing factory helpers for consistent spacing, crisp contrast, table styling, and scroll layout.
 */
public final class UiHelpers {
    public static final DateTimeFormatter TIMESTAMP_FMT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault());

    private UiHelpers() {
    }

    public static String formatInstant(Instant instant) {
        return instant == null ? "—" : TIMESTAMP_FMT.format(instant);
    }

    public static JTextField createTextField(int columns) {
        JTextField field = new JTextField(columns);
        field.setFont(Theme.FONT_BODY);
        field.setForeground(Theme.TEXT_PRIMARY);
        field.setBackground(Color.WHITE);
        field.setBorder(Theme.inputBorder());
        attachFocusBorder(field);
        return field;
    }

    public static JPasswordField createPasswordField(int columns) {
        JPasswordField field = new JPasswordField(columns);
        field.setFont(Theme.FONT_BODY);
        field.setForeground(Theme.TEXT_PRIMARY);
        field.setBackground(Color.WHITE);
        field.setBorder(Theme.inputBorder());
        attachFocusBorder(field);
        return field;
    }

    public static JTextArea createTextArea(int rows, int cols) {
        JTextArea area = new JTextArea(rows, cols);
        area.setFont(Theme.FONT_BODY);
        area.setForeground(Theme.TEXT_PRIMARY);
        area.setBackground(Color.WHITE);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setBorder(new EmptyBorder(8, 10, 8, 10));
        return area;
    }

    public static JScrollPane wrapTextArea(JTextArea area) {
        JScrollPane sp = new JScrollPane(area);
        sp.setBorder(BorderFactory.createLineBorder(Theme.BORDER_LIGHT, 1, true));
        return sp;
    }

    public static <T> void styleComboBox(JComboBox<T> combo) {
        combo.setFont(Theme.FONT_BODY);
        combo.setBackground(Color.WHITE);
        combo.setForeground(Theme.TEXT_PRIMARY);
        combo.setPreferredSize(new Dimension(combo.getPreferredSize().width, 34));
    }

    public static void styleTable(JTable table) {
        table.setFont(Theme.FONT_BODY);
        table.setRowHeight(34);
        table.setShowHorizontalLines(true);
        table.setShowVerticalLines(false);
        table.setGridColor(Theme.BORDER_LIGHT);
        table.setSelectionBackground(Theme.TEAL_SOFT);
        table.setSelectionForeground(Theme.TEXT_PRIMARY);
        table.getTableHeader().setFont(Theme.FONT_SMALL_BOLD);
        table.getTableHeader().setBackground(Theme.CARD_SUBTLE_BG);
        table.getTableHeader().setForeground(Theme.TEXT_SECONDARY);
        table.getTableHeader().setPreferredSize(new Dimension(0, 36));
        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tbl, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int col) {
                JLabel c = (JLabel) super.getTableCellRendererComponent(tbl, value, isSelected, hasFocus, row, col);
                c.setBorder(new EmptyBorder(0, 12, 0, 12));
                if (!isSelected) {
                    c.setBackground(row % 2 == 0 ? Color.WHITE : Theme.CARD_SUBTLE_BG);
                    c.setForeground(Theme.TEXT_PRIMARY);
                }
                return c;
            }
        });
    }

    public static JLabel fieldLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(Theme.FONT_SMALL_BOLD);
        lbl.setForeground(Theme.TEXT_PRIMARY);
        lbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        return lbl;
    }

    public static JLabel helperText(String text) {
        JLabel lbl = new JLabel("<html>" + escapeHtml(text) + "</html>");
        lbl.setFont(Theme.FONT_SMALL);
        lbl.setForeground(Theme.TEXT_SECONDARY);
        lbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        return lbl;
    }

    public static JPanel pageHeader(String title, String subtitle, Component rightAccessory) {
        JPanel header = new JPanel(new BorderLayout(12, 4));
        header.setOpaque(false);
        header.setAlignmentX(Component.LEFT_ALIGNMENT);
        header.setMaximumSize(new Dimension(Integer.MAX_VALUE, 68));

        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));

        JLabel titleLbl = new JLabel(title);
        titleLbl.setFont(Theme.FONT_HERO);
        titleLbl.setForeground(Theme.TEXT_PRIMARY);

        JLabel subLbl = new JLabel(subtitle);
        subLbl.setFont(Theme.FONT_BODY);
        subLbl.setForeground(Theme.TEXT_SECONDARY);

        left.add(titleLbl);
        left.add(Box.createVerticalStrut(3));
        left.add(subLbl);

        header.add(left, BorderLayout.CENTER);
        if (rightAccessory != null) {
            JPanel rightWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 4));
            rightWrap.setOpaque(false);
            rightWrap.add(rightAccessory);
            header.add(rightWrap, BorderLayout.EAST);
        }
        return header;
    }

    public static RoundedPanel metricCard(String label, String value, String footnote, Color accentColor) {
        RoundedPanel card = new RoundedPanel();
        card.setTopAccentColor(accentColor != null ? accentColor : Theme.TEAL_PRIMARY);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(18, 18, 16, 18));

        JLabel lbl = new JLabel(label);
        lbl.setFont(Theme.FONT_SMALL_BOLD);
        lbl.setForeground(Theme.TEXT_SECONDARY);

        JLabel val = new JLabel(value);
        val.setFont(Theme.FONT_HERO);
        val.setForeground(accentColor != null ? accentColor : Theme.TEXT_PRIMARY);

        JLabel foot = new JLabel(footnote);
        foot.setFont(Theme.FONT_CAPTION);
        foot.setForeground(Theme.TEXT_SECONDARY);

        card.add(lbl);
        card.add(Box.createVerticalStrut(6));
        card.add(val);
        card.add(Box.createVerticalStrut(4));
        card.add(foot);
        return card;
    }

    /**
     * Wraps a vertical content panel inside a BorderLayout(NORTH) container
     * so BoxLayout children never stretch vertically when viewport is tall.
     */
    public static JScrollPane verticalScroll(JPanel content) {
        JPanel anchor = new JPanel(new BorderLayout());
        anchor.setBackground(Theme.CANVAS_BG);
        anchor.add(content, BorderLayout.NORTH);

        JScrollPane sp = new JScrollPane(anchor);
        sp.setBorder(null);
        sp.getViewport().setBackground(Theme.CANVAS_BG);
        sp.getVerticalScrollBar().setUnitIncrement(16);
        sp.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        return sp;
    }

    public static String escapeHtml(String s) {
        return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static void attachFocusBorder(javax.swing.JComponent comp) {
        comp.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                comp.setBorder(Theme.focusInputBorder());
            }

            @Override
            public void focusLost(FocusEvent e) {
                comp.setBorder(Theme.inputBorder());
            }
        });
    }
}
