package com.tastetrack.ui.screens;

import com.tastetrack.model.MealMenu;
import com.tastetrack.model.MealType;
import com.tastetrack.model.UserSession;
import com.tastetrack.ui.AppController;
import com.tastetrack.ui.Theme;
import com.tastetrack.ui.components.EmptyStatePanel;
import com.tastetrack.ui.components.RoundedButton;
import com.tastetrack.ui.components.RoundedPanel;
import com.tastetrack.ui.components.StatusChip;
import com.tastetrack.ui.components.ToastBanner;
import com.tastetrack.ui.components.UiHelpers;
import com.tastetrack.util.ValidationUtil;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;

/**
 * Screen 5: Daily Menu screen (viewable by students & admins; editable by hostel admins).
 */
public class DailyMenuScreen extends BaseScreen {
    private final JPanel container = new JPanel();
    private final ToastBanner banner = new ToastBanner();
    private final JTextField dateField = UiHelpers.createTextField(12);
    private final JPanel menuListPanel = new JPanel(new GridLayout(0, 2, 14, 14));

    // Admin Editor Card
    private final RoundedPanel adminEditorCard = new RoundedPanel();
    private final JComboBox<MealType> mealCombo = new JComboBox<>(MealType.values());
    private final JTextArea dishesArea = UiHelpers.createTextArea(4, 30);
    private final JTextField notesField = UiHelpers.createTextField(30);

    public DailyMenuScreen(AppController controller) {
        super(controller);
        dateField.setText(LocalDate.now().toString());
        UiHelpers.styleComboBox(mealCombo);

        container.setLayout(new BoxLayout(container, BoxLayout.Y_AXIS));
        container.setBackground(Theme.CANVAS_BG);
        container.setBorder(new EmptyBorder(Theme.PADDING_PAGE, Theme.PADDING_PAGE, Theme.PADDING_PAGE, Theme.PADDING_PAGE));

        JPanel filterBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        filterBar.setOpaque(false);
        filterBar.setAlignmentX(Component.LEFT_ALIGNMENT);
        filterBar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        RoundedButton loadBtn = new RoundedButton("Load Date", RoundedButton.Variant.PRIMARY);
        loadBtn.addActionListener(e -> loadMenus());
        RoundedButton todayBtn = new RoundedButton("Today", RoundedButton.Variant.SECONDARY);
        todayBtn.addActionListener(e -> {
            dateField.setText(LocalDate.now().toString());
            loadMenus();
        });
        filterBar.add(UiHelpers.fieldLabel("Menu Date (YYYY-MM-DD):"));
        filterBar.add(dateField);
        filterBar.add(loadBtn);
        filterBar.add(todayBtn);

        buildAdminEditor();

        banner.setAlignmentX(Component.LEFT_ALIGNMENT);
        banner.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));
        menuListPanel.setOpaque(false);
        menuListPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        container.add(UiHelpers.pageHeader("Daily Hostel Menu",
                "View scheduled dishes by date and meal slot.", null));
        container.add(Box.createVerticalStrut(10));
        container.add(banner);
        container.add(Box.createVerticalStrut(10));
        container.add(filterBar);
        container.add(Box.createVerticalStrut(16));
        container.add(adminEditorCard);
        container.add(Box.createVerticalStrut(16));
        container.add(menuListPanel);

        add(UiHelpers.verticalScroll(container), BorderLayout.CENTER);
    }

    private void buildAdminEditor() {
        adminEditorCard.setLayout(new BoxLayout(adminEditorCard, BoxLayout.Y_AXIS));
        adminEditorCard.setBorder(new EmptyBorder(18, 20, 18, 20));
        adminEditorCard.setAlignmentX(Component.LEFT_ALIGNMENT);
        adminEditorCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 320));

        JLabel title = new JLabel("Hostel Admin Menu Publisher");
        title.setFont(Theme.FONT_H2);
        title.setForeground(Theme.TEXT_PRIMARY);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        row.setOpaque(false);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.add(UiHelpers.fieldLabel("Meal Slot:"));
        row.add(mealCombo);
        row.add(UiHelpers.fieldLabel("Serving Notes:"));
        row.add(notesField);

        RoundedButton saveBtn = new RoundedButton("Save / Update Menu", RoundedButton.Variant.PRIMARY);
        saveBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        saveBtn.addActionListener(e -> saveMenu());

        adminEditorCard.add(title);
        adminEditorCard.add(Box.createVerticalStrut(8));
        adminEditorCard.add(row);
        adminEditorCard.add(Box.createVerticalStrut(8));
        adminEditorCard.add(UiHelpers.fieldLabel("Dishes (one per line or comma-separated)"));
        adminEditorCard.add(Box.createVerticalStrut(4));
        adminEditorCard.add(UiHelpers.wrapTextArea(dishesArea));
        adminEditorCard.add(Box.createVerticalStrut(10));
        adminEditorCard.add(saveBtn);
    }

    private void loadMenus() {
        banner.clear();
        LocalDate targetDate;
        try {
            targetDate = ValidationUtil.parseDate(dateField.getText(), "Menu date");
        } catch (Exception ex) {
            banner.showMessage(ToastBanner.Kind.ERROR, ex.getMessage());
            return;
        }
        UserSession session = controller.getServices().getAuthService().getCurrentSession();
        adminEditorCard.setVisible(session != null && session.isAdmin());

        controller.runAsync(
                () -> controller.getServices().getMenuService().getMenusForDate(targetDate),
                menus -> renderMenus(targetDate, menus, session != null && session.isStudent()),
                err -> banner.showMessage(ToastBanner.Kind.ERROR, err.getMessage())
        );
    }

    private void renderMenus(LocalDate date, List<MealMenu> menus, boolean isStudent) {
        menuListPanel.removeAll();
        if (menus.isEmpty()) {
            menuListPanel.add(new EmptyStatePanel("No Menus Published for " + date,
                    isStudent ? "No dishes were listed for this date, though you can still rate any meal."
                            : "Use the Hostel Admin Menu Publisher above to add Breakfast, Lunch, Snacks, or Dinner.",
                    isStudent ? "Rate a Meal for " + date : null,
                    isStudent ? () -> controller.openFeedbackFormForMeal(date, MealType.LUNCH) : null));
        } else {
            for (MealMenu menu : menus) {
                RoundedPanel card = new RoundedPanel(new BorderLayout(0, 10));
                card.setBorder(new EmptyBorder(16, 18, 16, 18));

                JPanel top = new JPanel(new BorderLayout());
                top.setOpaque(false);
                JLabel mealTitle = new JLabel(menu.getMealType().getDisplayLabel());
                mealTitle.setFont(Theme.FONT_H2);
                mealTitle.setForeground(Theme.TEXT_PRIMARY);
                top.add(mealTitle, BorderLayout.WEST);
                top.add(StatusChip.teal(menu.getDishes().size() + " dishes"), BorderLayout.EAST);

                StringBuilder dishHtml = new StringBuilder("<html><ul style='margin:0 0 0 16px;padding:0;'>");
                for (String d : menu.getDishes()) {
                    dishHtml.append("<li>").append(UiHelpers.escapeHtml(d)).append("</li>");
                }
                dishHtml.append("</ul>");
                if (menu.getNotes() != null && !menu.getNotes().isBlank()) {
                    dishHtml.append("<br><i>").append(UiHelpers.escapeHtml(menu.getNotes())).append("</i>");
                }
                dishHtml.append("</html>");

                JLabel body = new JLabel(dishHtml.toString());
                body.setFont(Theme.FONT_BODY);
                body.setForeground(Theme.TEXT_PRIMARY);

                card.add(top, BorderLayout.NORTH);
                card.add(body, BorderLayout.CENTER);

                JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
                footer.setOpaque(false);
                if (isStudent) {
                    RoundedButton rateBtn = new RoundedButton("Submit / Edit Feedback", RoundedButton.Variant.PRIMARY);
                    rateBtn.addActionListener(e -> controller.openFeedbackFormForMeal(menu.getDate(), menu.getMealType()));
                    footer.add(rateBtn);
                } else {
                    RoundedButton loadEditBtn = new RoundedButton("Edit in Form", RoundedButton.Variant.SECONDARY);
                    loadEditBtn.addActionListener(e -> {
                        mealCombo.setSelectedItem(menu.getMealType());
                        dishesArea.setText(String.join("\n", menu.getDishes()));
                        notesField.setText(menu.getNotes() == null ? "" : menu.getNotes());
                    });
                    footer.add(loadEditBtn);
                }
                card.add(footer, BorderLayout.SOUTH);
                menuListPanel.add(card);
            }
        }
        container.revalidate();
        container.repaint();
    }

    private void saveMenu() {
        banner.clear();
        LocalDate date;
        try {
            date = ValidationUtil.parseDate(dateField.getText(), "Menu date");
        } catch (Exception ex) {
            banner.showMessage(ToastBanner.Kind.ERROR, ex.getMessage());
            return;
        }
        MealType mealType = (MealType) mealCombo.getSelectedItem();
        List<String> dishes = Arrays.stream(dishesArea.getText().split("[\\r\\n,]+"))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
        String notes = notesField.getText();

        controller.runAsync(
                () -> controller.getServices().getMenuService().saveMenu(date, mealType, dishes, notes),
                saved -> {
                    dishesArea.setText("");
                    notesField.setText("");
                    banner.showMessage(ToastBanner.Kind.SUCCESS,
                            "Saved " + saved.getMealType().getDisplayLabel() + " menu for " + saved.getDate() + ".");
                    loadMenus();
                },
                err -> banner.showMessage(ToastBanner.Kind.ERROR, err.getMessage())
        );
    }

    @Override
    public void onShow() {
        loadMenus();
    }
}
