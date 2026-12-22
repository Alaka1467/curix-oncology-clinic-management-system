package curix.ui;

import curix.db.UserDAO;
import curix.exceptions.AuthenticationException;
import curix.model.*;
import java.awt.*;
import javax.swing.*;
import javax.swing.border.*;

public class LoginFrame extends JFrame {
    private final JTextField user = new JTextField(16);
    private final JPasswordField pass = new JPasswordField(16);
    private final UserDAO dao = new UserDAO();

    /** Applies the light healthcare theme; call once before showing any window. */
    public static void installTheme() { Ui.installTheme(); }

    public LoginFrame() {
        super("CURIX - Oncology Clinic Management System");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        getContentPane().setBackground(Ui.BG);
        JPanel header = new JPanel(new GridLayout(2, 1));
        header.setBackground(Ui.NAVY);
        JLabel t = new JLabel("CURIX", SwingConstants.CENTER);
        t.setFont(Ui.BASE.deriveFont(Font.BOLD, 30f)); t.setForeground(Color.WHITE);
        JLabel s = new JLabel("Oncology Clinic Management System", SwingConstants.CENTER);
        s.setForeground(new Color(0x9FB4C8));
        header.add(t); header.add(s);
        header.setBorder(new EmptyBorder(18, 10, 18, 10));

        JButton login = Ui.button("Sign in");
        JButton register = Ui.secondary("Register as patient");
        JButton donate = Ui.secondary("Donate hair (no account needed)");
        login.addActionListener(e -> doLogin());
        register.addActionListener(e -> doRegister());
        donate.addActionListener(e -> new PublicPortalFrame().setVisible(true));
        pass.addActionListener(e -> doLogin());

        JPanel form = Ui.form(new Object[][]{{"Username", user}, {"Password", pass}});
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER)); buttons.setOpaque(false);
        buttons.add(login); buttons.add(register);
        JPanel pub = new JPanel(new FlowLayout(FlowLayout.CENTER)); pub.setOpaque(false); pub.add(donate);
        JButton demo = Ui.secondary("Show demo logins");
        demo.addActionListener(e -> {
            JTable tbl = Ui.table("Role", "Username", "Password");
            String[][] rows = {{"Admin", "admin", "admin123"}, {"Receptionist", "reception", "rec123"},
                {"Doctor (Dr. Naina)", "drnaina", "doc123"}, {"Doctor (Dr. Aditya)", "draditya", "doc123"},
                {"Doctor (Dr. Sidharth)", "drsidharth", "doc123"}, {"Doctor (Dr. Zain)", "drzain", "doc123"}};
            for (String[] r : rows) ((javax.swing.table.DefaultTableModel) tbl.getModel()).addRow(r);
            JScrollPane sp = new JScrollPane(tbl); sp.setPreferredSize(new Dimension(460, 230));
            JOptionPane.showMessageDialog(this, new Object[]{sp, "Patients: use \"Register as patient\" on the login screen."}, "Demo logins (classroom use only, not production-safe)", JOptionPane.PLAIN_MESSAGE);
        });
        pub.add(demo);
        JLabel hint = Ui.note("Demo accounts are for the OOP project only, never for production.");
        hint.setBorder(new EmptyBorder(0, 14, 12, 14));

        JPanel center = new JPanel(new GridLayout(3, 1, 0, 0)); center.setOpaque(false);
        center.setBorder(new EmptyBorder(14, 24, 0, 24));
        center.add(form); center.add(buttons); center.add(pub);
        add(header, BorderLayout.NORTH); add(center, BorderLayout.CENTER); add(hint, BorderLayout.SOUTH);
        setSize(480, 420); setLocationRelativeTo(null);
    }

    private void doLogin() {
        try {
            User u = dao.login(user.getText().trim(), new String(pass.getPassword()));
            if (u instanceof Patient && !((Patient) u).hasDetails()) {
                if (!completeDetails((Patient) u)) return;
                u = dao.login(user.getText().trim(), new String(pass.getPassword()));   // reload with the new details
            }
            DashboardFrame d;
            if (u instanceof Admin) d = new AdminDashboard(u);
            else if (u instanceof Doctor) d = new DoctorDashboard(u);
            else if (u instanceof Receptionist) d = new ReceptionistDashboard(u);
            else d = new PatientDashboard(u);
            d.setVisible(true);
            dispose();
        } catch (AuthenticationException ex) {
            Ui.error(this, ex.getMessage());
        } catch (Exception ex) {
            Ui.error(this, "Database error: " + ex.getMessage());
        }
    }

    private void doRegister() {
        JTextField n = new JTextField(14), u = new JTextField(14);
        JPasswordField p = new JPasswordField(14);
        JSpinner age = new JSpinner(new SpinnerNumberModel(30, 1, 120, 1));
        JComboBox<String> gender = new JComboBox<>(Patient.GENDERS);
        JPanel f = Ui.form(new Object[][]{{"Full name", n}, {"Age", age}, {"Gender", gender}, {"Username", u}, {"Password", p}});
        if (JOptionPane.showConfirmDialog(this, f, "Patient registration",
                JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
        try {
            dao.addPatient(u.getText(), new String(p.getPassword()), n.getText(), (Integer) age.getValue(), (String) gender.getSelectedItem());
            Ui.info(this, "Registered. You can log in now.");
        } catch (AuthenticationException ex) { Ui.error(this, ex.getMessage()); }
        catch (Exception ex) { Ui.error(this, "Database error: " + ex.getMessage()); }
    }

    /** Older patient accounts have no age/gender: ask for them before opening the dashboard. */
    private boolean completeDetails(Patient pt) {
        JSpinner age = new JSpinner(new SpinnerNumberModel(30, 1, 120, 1));
        JComboBox<String> gender = new JComboBox<>(Patient.GENDERS);
        JPanel f = Ui.form(new Object[][]{{"Age", age}, {"Gender", gender}});
        if (JOptionPane.showConfirmDialog(this, new Object[]{"Please complete your details to continue.", f}, "Patient details",
                JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return false;
        try { dao.updatePatientDetails(pt.getUsername(), (Integer) age.getValue(), (String) gender.getSelectedItem()); return true; }
        catch (AuthenticationException ex) { Ui.error(this, ex.getMessage()); return false; }
        catch (Exception ex) { Ui.error(this, "Database error: " + ex.getMessage()); return false; }
    }
}
