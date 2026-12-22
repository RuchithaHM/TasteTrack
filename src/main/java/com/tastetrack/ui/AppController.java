package com.tastetrack.ui;

import com.tastetrack.model.AccountStatus;
import com.tastetrack.model.Hostel;
import com.tastetrack.model.MealType;
import com.tastetrack.model.Student;
import com.tastetrack.model.UserRole;
import com.tastetrack.model.UserSession;
import com.tastetrack.service.ServiceRegistry;

import java.awt.Cursor;
import java.time.LocalDate;
import java.util.function.Consumer;
import java.util.function.Supplier;
import javax.swing.JOptionPane;
import javax.swing.SwingWorker;

/**
 * Coordinates screen navigation, SwingWorker background execution (keeping file I/O off the EDT),
 * and shared UI context such as selected post ID or pre-filled meal feedback target.
 */
public class AppController {
    private final ServiceRegistry services;
    private MainFrame mainFrame;

    private String selectedPostId;
    private LocalDate prefillFeedbackDate;
    private MealType prefillFeedbackMeal;

    public AppController(ServiceRegistry services) {
        this.services = services;
    }

    public void attachMainFrame(MainFrame mainFrame) {
        this.mainFrame = mainFrame;
    }

    public ServiceRegistry getServices() {
        return services;
    }

    public MainFrame getMainFrame() {
        return mainFrame;
    }

    public String getSelectedPostId() {
        return selectedPostId;
    }

    public LocalDate getPrefillFeedbackDate() {
        return prefillFeedbackDate;
    }

    public MealType getPrefillFeedbackMeal() {
        return prefillFeedbackMeal;
    }

    public void clearPrefillFeedback() {
        this.prefillFeedbackDate = null;
        this.prefillFeedbackMeal = null;
    }

    public void openFeedbackFormForMeal(LocalDate date, MealType mealType) {
        this.prefillFeedbackDate = date;
        this.prefillFeedbackMeal = mealType;
        navigate(ScreenId.FEEDBACK_FORM);
    }

    public void openPostDetail(String postId) {
        this.selectedPostId = postId;
        navigate(ScreenId.FEEDBACK_DETAIL);
    }

    public void navigate(ScreenId screenId) {
        if (mainFrame != null) {
            mainFrame.showScreen(screenId);
        }
    }

    public void onLoginSuccess(UserSession session) {
        String hostelName = services.getAuthService().findHostelById(session.getHostelId())
                .map(Hostel::getName)
                .orElse("Hostel");
        mainFrame.configureShellForSession(session, hostelName);

        if (session.getRole() == UserRole.ADMIN) {
            navigate(ScreenId.ADMIN_DASHBOARD);
        } else {
            Student student = services.getAuthService().getLoggedInStudent();
            if (student.getStatus() == AccountStatus.APPROVED) {
                navigate(ScreenId.STUDENT_DASHBOARD);
            } else {
                navigate(ScreenId.PENDING_STATUS);
            }
        }
    }

    public void logout() {
        services.getAuthService().logout();
        selectedPostId = null;
        clearPrefillFeedback();
        mainFrame.configureShellForSession(null, "");
        navigate(ScreenId.WELCOME_LOGIN);
    }

    public String getHostelName(String hostelId) {
        if (hostelId == null) return "";
        return services.getAuthService().findHostelById(hostelId)
                .map(Hostel::getName)
                .orElse("Unknown Hostel");
    }

    /**
     * Executes repository/service work off the Swing Event Dispatch Thread.
     */
    public <T> void runAsync(Supplier<T> work, Consumer<T> onSuccess, Consumer<Throwable> onError) {
        if (mainFrame != null) {
            mainFrame.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        }
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() {
                return work.get();
            }

            @Override
            protected void done() {
                if (mainFrame != null) {
                    mainFrame.setCursor(Cursor.getDefaultCursor());
                }
                try {
                    T result = get();
                    if (onSuccess != null) {
                        onSuccess.accept(result);
                    }
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    if (onError != null) {
                        onError.accept(cause);
                    } else {
                        showErrorDialog("Operation Failed", cause.getMessage());
                    }
                }
            }
        }.execute();
    }

    public void showErrorDialog(String title, String message) {
        JOptionPane.showMessageDialog(mainFrame, message, title, JOptionPane.ERROR_MESSAGE);
    }

    public boolean confirm(String title, String message) {
        int result = JOptionPane.showConfirmDialog(
                mainFrame,
                message,
                title,
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );
        return result == JOptionPane.YES_OPTION;
    }
}
