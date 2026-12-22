package com.tastetrack.ui.components;

import com.tastetrack.ui.IconFactory;
import com.tastetrack.ui.Theme;

import java.awt.Cursor;
import java.awt.FlowLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.JLabel;
import javax.swing.JPanel;

/**
 * Interactive 1-5 rating selector using crisp Java2D star icons and text label.
 */
public class RatingStarsPanel extends JPanel {
    private int rating = 3;
    private final boolean interactive;
    private final JLabel[] stars = new JLabel[5];
    private final JLabel valueLabel = new JLabel();

    public RatingStarsPanel(int initialRating, boolean interactive) {
        super(new FlowLayout(FlowLayout.LEFT, 4, 0));
        this.rating = Math.max(1, Math.min(5, initialRating));
        this.interactive = interactive;
        setOpaque(false);

        for (int i = 0; i < 5; i++) {
            final int starVal = i + 1;
            JLabel star = new JLabel();
            if (interactive) {
                star.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                star.addMouseListener(new MouseAdapter() {
                    @Override
                    public void mouseClicked(MouseEvent e) {
                        setRating(starVal);
                    }
                });
            }
            stars[i] = star;
            add(star);
        }
        valueLabel.setFont(Theme.FONT_SMALL_BOLD);
        valueLabel.setForeground(Theme.TEXT_SECONDARY);
        add(valueLabel);
        refresh();
    }

    public int getRating() {
        return rating;
    }

    public void setRating(int rating) {
        this.rating = Math.max(1, Math.min(5, rating));
        refresh();
    }

    private void refresh() {
        int iconSize = interactive ? 20 : 15;
        for (int i = 0; i < 5; i++) {
            boolean filled = i < rating;
            stars[i].setIcon(IconFactory.of(
                    filled ? IconFactory.Kind.STAR_FILLED : IconFactory.Kind.STAR_OUTLINE,
                    iconSize,
                    filled ? Theme.AMBER_ACCENT : Theme.BORDER_LIGHT
            ));
        }
        valueLabel.setText(" " + rating + "/5");
    }
}
