package sms;

import sms.dao.MySqlStudentDAO;
import sms.dao.StudentDAO;
import sms.service.StudentService;
import sms.view.Dashboard;
import sms.view.components.Theme;

import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

/**
 * APPLICATION ENTRY POINT.
 *
 * <p>Notice how little happens here - that is the point. Main only wires the
 * layers together:</p>
 *
 * <pre>
 *   MySqlStudentDAO  ->  StudentService  ->  Dashboard
 *      (storage)          (business)         (presentation)
 * </pre>
 *
 * <p>Every "new" in the project happens in exactly one place, so replacing
 * MySQL with another storage engine is a one-line change.</p>
 */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        // Swing is not thread-safe: every component must be created and touched
        // on the Event Dispatch Thread. invokeLater hands our startup code over.
        SwingUtilities.invokeLater(() -> {
            try {
                Theme.install();                 // FlatLaf + our palette
                StudentDAO dao = new MySqlStudentDAO();
                StudentService service = new StudentService(dao);

                Dashboard dashboard = new Dashboard(service);
                dashboard.setVisible(true);

                if (!Dashboard.databaseReachable()) {
                    // Non-fatal: the window stays open so the user sees WHY.
                    JOptionPane.showMessageDialog(dashboard,
                            "The application started, but MySQL is not reachable.\n\n"
                                    + "1. Make sure the MySQL80 service is running.\n"
                                    + "2. Check the credentials in src/sms/database/db.properties.\n\n"
                                    + "Data will load once the connection works.",
                            "Database unavailable",
                            JOptionPane.WARNING_MESSAGE);
                }

            } catch (Throwable t) {
                // Startup failures (missing driver, bad config) get a readable
                // dialog instead of a silent dead window.
                t.printStackTrace();
                JOptionPane.showMessageDialog(null,
                        "The application could not start.\n\n" + t.getMessage(),
                        "Startup error",
                        JOptionPane.ERROR_MESSAGE);
                System.exit(1);
            }
        });
    }
}
