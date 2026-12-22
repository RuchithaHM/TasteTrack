package com.tastetrack.ui;

import java.awt.Color;
import java.awt.Font;
import javax.swing.BorderFactory;
import javax.swing.border.Border;

/**
 * TasteTrack visual design system:
 * Modern campus dashboard with Midnight Slate sidebar, Cool Alabaster canvas,
 * Royal Indigo primary accent, and Warm Terracotta-Amber highlights.
 */
public final class Theme {
    // Core Palette (Midnight Slate + Royal Indigo + Terracotta Amber)
    public static final Color NAVY_SIDEBAR = new Color(17, 24, 39);
    public static final Color NAVY_SIDEBAR_HOVER = new Color(31, 41, 55);
    public static final Color NAVY_SIDEBAR_ACTIVE = new Color(79, 70, 229);
    public static final Color NAVY_DEEP = new Color(11, 15, 25);

    public static final Color CANVAS_BG = new Color(243, 245, 250);
    public static final Color CARD_BG = Color.WHITE;
    public static final Color CARD_SUBTLE_BG = new Color(248, 250, 252);
    public static final Color BORDER_LIGHT = new Color(226, 232, 240);
    public static final Color BORDER_FOCUS = new Color(79, 70, 229);

    // Primary Accent (Royal Indigo)
    public static final Color TEAL_PRIMARY = new Color(79, 70, 229);
    public static final Color TEAL_DARK = new Color(67, 56, 202);
    public static final Color TEAL_SOFT = new Color(238, 242, 255);

    // Secondary Warm Highlight (Terracotta Amber)
    public static final Color AMBER_ACCENT = new Color(234, 88, 12);
    public static final Color AMBER_SOFT = new Color(255, 237, 213);
    public static final Color AMBER_TEXT = new Color(154, 52, 18);

    public static final Color TEXT_PRIMARY = new Color(15, 23, 42);
    public static final Color TEXT_SECONDARY = new Color(100, 116, 139);
    public static final Color TEXT_ON_DARK = new Color(241, 245, 249);
    public static final Color TEXT_MUTED_DARK = new Color(148, 163, 184);

    // Semantic Status Colors (always paired with text labels)
    public static final Color SUCCESS_BG = new Color(220, 252, 231);
    public static final Color SUCCESS_FG = new Color(21, 128, 61);

    public static final Color WARNING_BG = new Color(254, 243, 199);
    public static final Color WARNING_FG = new Color(180, 83, 9);

    public static final Color INFO_BG = new Color(224, 231, 255);
    public static final Color INFO_FG = new Color(55, 48, 163);

    public static final Color DANGER_BG = new Color(254, 226, 226);
    public static final Color DANGER_FG = new Color(185, 28, 28);
    public static final Color DANGER_PRIMARY = new Color(220, 38, 38);
    public static final Color DANGER_DARK = new Color(185, 28, 28);

    public static final Color NEUTRAL_CHIP_BG = new Color(241, 245, 249);
    public static final Color NEUTRAL_CHIP_FG = new Color(51, 65, 85);

    // Typography
    public static final String FONT_FAMILY = resolveFontFamily();
    public static final Font FONT_HERO = new Font(FONT_FAMILY, Font.BOLD, 25);
    public static final Font FONT_H1 = new Font(FONT_FAMILY, Font.BOLD, 20);
    public static final Font FONT_H2 = new Font(FONT_FAMILY, Font.BOLD, 16);
    public static final Font FONT_H3 = new Font(FONT_FAMILY, Font.BOLD, 14);
    public static final Font FONT_BODY = new Font(FONT_FAMILY, Font.PLAIN, 13);
    public static final Font FONT_BODY_BOLD = new Font(FONT_FAMILY, Font.BOLD, 13);
    public static final Font FONT_SMALL = new Font(FONT_FAMILY, Font.PLAIN, 12);
    public static final Font FONT_SMALL_BOLD = new Font(FONT_FAMILY, Font.BOLD, 12);
    public static final Font FONT_CAPTION = new Font(FONT_FAMILY, Font.PLAIN, 11);

    // Layout & Radii
    public static final int RADIUS_CARD = 14;
    public static final int RADIUS_BUTTON = 9;
    public static final int RADIUS_CHIP = 12;
    public static final int PADDING_PAGE = 26;
    public static final int PADDING_CARD = 18;
    public static final int GAP_SM = 8;
    public static final int GAP_MD = 14;
    public static final int GAP_LG = 20;

    private Theme() {
    }

    private static String resolveFontFamily() {
        String os = System.getProperty("os.name", "").toLowerCase();
        if (os.contains("win")) {
            return "Segoe UI";
        }
        if (os.contains("mac")) {
            return "SF Pro Text";
        }
        return "SansSerif";
    }

    public static Border inputBorder() {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_LIGHT, 1, true),
                BorderFactory.createEmptyBorder(8, 11, 8, 11)
        );
    }

    public static Border focusInputBorder() {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_FOCUS, 2, true),
                BorderFactory.createEmptyBorder(7, 10, 7, 10)
        );
    }
}
