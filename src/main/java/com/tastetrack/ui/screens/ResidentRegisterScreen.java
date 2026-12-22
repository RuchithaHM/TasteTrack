package com.tastetrack.ui.screens;

import com.tastetrack.model.ResidentRecord;
import com.tastetrack.service.VerificationService;
import com.tastetrack.ui.AppController;
import com.tastetrack.ui.Theme;
import com.tastetrack.ui.components.EmptyStatePanel;
import com.tastetrack.ui.components.RoundedButton;
import com.tastetrack.ui.components.RoundedPanel;
import com.tastetrack.ui.components.StatusChip;
import com.tastetrack.ui.components.ToastBanner;
import com.tastetrack.ui.components.UiHelpers;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.io.File;
import java.util.List;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JCheckBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;

/**
 * Screen 12: Hostel Resident Register Management (manual add/update and validated CSV import).
 */
public class ResidentRegisterScreen extends BaseScreen {
    private final JPanel container = new JPanel();
    private final ToastBanner banner = new ToastBanner();
    private final JTextField sidField = UiHelpers.createTextField(14);
    private final JTextField nameField = UiHelpers.createTextField(18);
    private final JTextField roomField = UiHelpers.createTextField(10);
    private final JCheckBox activeCheck = new JCheckBox("Active Resident", true);

    private final DefaultTableModel tableModel = new DefaultTableModel(
            new Object[]{"Student ID", "Full Name", "Room", "Residency Status", "Last Updated"}, 0) {
        @Override
        public boolean isCellEditable(int row, int col) {
            return false;
        }
    };
    private final JTable table = new JTable(tableModel);
    private final JPanel tableWrap = new JPanel(new BorderLayout());

    public ResidentRegisterScreen(AppController controller) {
        super(controller);

        container.setLayout(new BoxLayout(container, BoxLayout.Y_AXIS));
        container.setBackground(Theme.CANVAS_BG);
        container.setBorder(new EmptyBorder(Theme.PADDING_PAGE, Theme.PADDING_PAGE, Theme.PADDING_PAGE, Theme.PADDING_PAGE));

        RoundedButton importCsvBtn = new RoundedButton("Import Residents from CSV", RoundedButton.Variant.AMBER);
        importCsvBtn.addActionListener(e -> chooseAndImportCsv());

        // Add/Update Form Card
        RoundedPanel formCard = new RoundedPanel();
        formCard.setLayout(new BoxLayout(formCard, BoxLayout.Y_AXIS));
        formCard.setBorder(new EmptyBorder(16, 18, 16, 18));
        formCard.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel formTitle = new JLabel("Add or Update Resident Record");
        formTitle.setFont(Theme.FONT_H2);
        formTitle.setForeground(Theme.TEXT_PRIMARY);
        formTitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel fieldsRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        fieldsRow.setOpaque(false);
        fieldsRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        activeCheck.setOpaque(false);
        activeCheck.setFont(Theme.FONT_BODY_BOLD);
        RoundedButton saveBtn = new RoundedButton("Save Resident", RoundedButton.Variant.PRIMARY);
        saveBtn.addActionListener(e -> saveResident());

        fieldsRow.add(UiHelpers.fieldLabel("Student ID:"));
        fieldsRow.add(sidField);
        fieldsRow.add(UiHelpers.fieldLabel("Full Name:"));
        fieldsRow.add(nameField);
        fieldsRow.add(UiHelpers.fieldLabel("Room:"));
        fieldsRow.add(roomField);
        fieldsRow.add(activeCheck);
        fieldsRow.add(saveBtn);

        JLabel csvHelp = UiHelpers.helperText("CSV format: studentId,fullName,roomNumber,active(true/false). "
                + "Invalid rows are skipped and reported cleanly.");

        formCard.add(formTitle);
        formCard.add(Box.createVerticalStrut(6));
        formCard.add(fieldsRow);
        formCard.add(Box.createVerticalStrut(6));
        formCard.add(csvHelp);

        UiHelpers.styleTable(table);
        tableWrap.setOpaque(false);
        tableWrap.setAlignmentX(Component.LEFT_ALIGNMENT);
        tableWrap.setPreferredSize(new Dimension(780, 360));

        banner.setAlignmentX(Component.LEFT_ALIGNMENT);
        banner.setMaximumSize(new Dimension(Integer.MAX_VALUE, 90));

        container.add(UiHelpers.pageHeader("Hostel Resident Register",
                "Official resident roster used to validate student registration requests.", importCsvBtn));
        container.add(Box.createVerticalStrut(10));
        container.add(banner);
        container.add(Box.createVerticalStrut(10));
        container.add(formCard);
        container.add(Box.createVerticalStrut(16));
        container.add(tableWrap);

        add(UiHelpers.verticalScroll(container), BorderLayout.CENTER);
    }

    private void saveResident() {
        banner.clear();
        controller.runAsync(
                () -> controller.getServices().getVerificationService().addOrUpdateResident(
                        sidField.getText(), nameField.getText(), roomField.getText(), activeCheck.isSelected()
                ),
                saved -> {
                    sidField.setText("");
                    nameField.setText("");
                    roomField.setText("");
                    banner.showMessage(ToastBanner.Kind.SUCCESS, "Saved resident record for " + saved.getStudentId() + ".");
                    loadRegister();
                },
                err -> banner.showMessage(ToastBanner.Kind.ERROR, err.getMessage())
        );
    }

    private void chooseAndImportCsv() {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(new FileNameExtensionFilter("CSV Files (*.csv)", "csv"));
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File file = chooser.getSelectedFile();
        controller.runAsync(
                () -> controller.getServices().getVerificationService().importResidentsFromCsv(file.toPath()),
                (VerificationService.CsvImportResult res) -> {
                    if (res.errors().isEmpty()) {
                        banner.showMessage(ToastBanner.Kind.SUCCESS,
                                "Imported " + res.importedCount() + " resident record(s) with 0 errors.");
                    } else {
                        String preview = String.join(" | ", res.errors().stream().limit(3).toList());
                        banner.showMessage(ToastBanner.Kind.WARNING,
                                "Imported " + res.importedCount() + " record(s), skipped " + res.errors().size()
                                        + " invalid row(s): " + preview);
                    }
                    loadRegister();
                },
                err -> banner.showMessage(ToastBanner.Kind.ERROR, err.getMessage())
        );
    }

    private void loadRegister() {
        controller.runAsync(
                () -> controller.getServices().getVerificationService().listResidentsForAdminHostel(),
                this::renderTable,
                err -> banner.showMessage(ToastBanner.Kind.ERROR, err.getMessage())
        );
    }

    private void renderTable(List<ResidentRecord> records) {
        tableWrap.removeAll();
        tableModel.setRowCount(0);
        if (records.isEmpty()) {
            tableWrap.add(new EmptyStatePanel("Resident Register Is Empty",
                    "Add residents manually above or import a CSV roster so students can be verified.",
                    null, null), BorderLayout.CENTER);
        } else {
            for (ResidentRecord r : records) {
                tableModel.addRow(new Object[]{
                        r.getStudentId(),
                        r.getFullName(),
                        r.getRoomNumber(),
                        r.isActiveResident() ? "Active Resident" : "Inactive",
                        UiHelpers.formatInstant(r.getUpdatedAt())
                });
            }
            RoundedPanel card = new RoundedPanel(new BorderLayout());
            card.setBorder(new EmptyBorder(8, 8, 8, 8));
            card.add(new JScrollPane(table), BorderLayout.CENTER);
            tableWrap.add(card, BorderLayout.CENTER);
        }
        container.revalidate();
        container.repaint();
    }

    @Override
    public void onShow() {
        banner.clear();
        loadRegister();
    }
}
