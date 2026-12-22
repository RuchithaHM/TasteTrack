package com.tastetrack.ui.screens;

import com.tastetrack.ui.AppController;
import com.tastetrack.ui.Theme;

import java.awt.BorderLayout;
import javax.swing.JPanel;

/**
 * Base class for all TasteTrack CardLayout screens.
 */
public abstract class BaseScreen extends JPanel {
    protected final AppController controller;

    protected BaseScreen(AppController controller) {
        this.controller = controller;
        setLayout(new BorderLayout());
        setBackground(Theme.CANVAS_BG);
    }

    /**
     * Called each time the screen becomes active so data refreshes cleanly off the EDT.
     */
    public abstract void onShow();
}
