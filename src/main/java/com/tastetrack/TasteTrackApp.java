package com.tastetrack;

import com.tastetrack.service.ServiceRegistry;
import com.tastetrack.ui.AppController;
import com.tastetrack.ui.MainFrame;
import com.tastetrack.ui.ScreenId;
import com.tastetrack.util.SingleInstanceLock;

import java.awt.Font;
import java.nio.file.Path;
import java.nio.file.Paths;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * TasteTrack desktop application entry point.
 * Enforces a single running instance lock on the local data directory and launches the Swing UI on the EDT.
 */
public final class TasteTrackApp {
    private TasteTrackApp() {
    }

    public static void main(String[] args) throws Exception {
        if (args != null) {
            for (String arg : args) {
                if ("--web".equals(arg)) {
                    com.tastetrack.web.TasteTrackWebApp.main(args);
                    return;
                }
            }
        }
        Path dataDir = resolveDataDir(args);
        SingleInstanceLock instanceLock = new SingleInstanceLock(dataDir);
        if (!instanceLock.tryAcquire()) {
            JOptionPane.showMessageDialog(
                    null,
                    "Another instance of TasteTrack is already running for data directory:\n"
                            + dataDir.toAbsolutePath()
                            + "\n\nOnly one instance can run at a time to protect local files.",
                    "TasteTrack Already Running",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }
        Runtime.getRuntime().addShutdownHook(new Thread(instanceLock::close));

        ServiceRegistry registry = new ServiceRegistry(dataDir);

        SwingUtilities.invokeLater(() -> {
            installLookAndFeel();
            AppController controller = new AppController(registry);
            MainFrame frame = new MainFrame(controller);
            controller.attachMainFrame(frame);
            frame.setVisible(true);
            controller.navigate(ScreenId.WELCOME_LOGIN);
        });
    }

    private static Path resolveDataDir(String[] args) {
        if (args != null) {
            for (String arg : args) {
                if (arg.startsWith("--data-dir=")) {
                    return Paths.get(arg.substring("--data-dir=".length()));
                }
            }
        }
        return Paths.get("tastetrack-data");
    }

    private static void installLookAndFeel() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
        }
        Font base = new Font(com.tastetrack.ui.Theme.FONT_FAMILY, Font.PLAIN, 13);
        UIManager.put("OptionPane.messageFont", base);
        UIManager.put("OptionPane.buttonFont", base);
    }
}
