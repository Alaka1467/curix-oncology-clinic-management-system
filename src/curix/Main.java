package curix;

import curix.db.Database;
import curix.ui.LoginFrame;
import javax.swing.*;

/** Entry point: loads the SQLite driver, applies the theme, creates the database and opens the login window. */
public class Main {
    public static void main(String[] args) {
        try {
            Class.forName("org.sqlite.JDBC");
            LoginFrame.installTheme();
            Database.init();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(null,
                "Database setup failed. Is sqlite-jdbc on the classpath?\n" + e.getMessage(),
                "CURIX", JOptionPane.ERROR_MESSAGE);
            return;
        }
        SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
    }
}
