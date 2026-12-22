package curix.db;

import curix.exceptions.AuthenticationException;
import curix.model.User;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class UserDAO {

    private static User map(ResultSet rs) throws SQLException {
        return User.create(rs.getInt(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getInt(5), rs.getString(6));
    }

    /** Age 1-120 and one of the listed genders. */
    public static void validatePatientDetails(int age, String gender) throws AuthenticationException {
        if (age < 1 || age > 120) throw new AuthenticationException("Age must be between 1 and 120");
        boolean ok = false;
        for (String g : curix.model.Patient.GENDERS) if (g.equals(gender)) ok = true;
        if (!ok) throw new AuthenticationException("Please choose a gender");
    }

    /** Patient self-registration: name, age and gender are required. */
    public void addPatient(String username, String password, String fullName, int age, String gender)
            throws SQLException, AuthenticationException {
        validatePatientDetails(age, gender);
        add(username, password, fullName, "PATIENT");
        updatePatientDetails(username.trim(), age, gender);
    }

    /** Prefix of the placeholder username given to walk-in patients (they have no login). */
    public static final String WALKIN_PREFIX = "walkin-";

    public static boolean isWalkIn(String username) { return username != null && username.startsWith(WALKIN_PREFIX); }

    /**
     * Receptionist registers a walk-in patient at the desk: name, age and gender only.
     * No login is created: a placeholder username and a random password nobody knows are stored,
     * so the patient can be booked and billed like any other patient.
     */
    public curix.model.Patient addWalkInPatient(String fullName, int age, String gender)
            throws SQLException, AuthenticationException {
        if (fullName == null || fullName.isBlank()) throw new AuthenticationException("Enter the patient's full name");
        validatePatientDetails(age, gender);
        String username = WALKIN_PREFIX + java.util.UUID.randomUUID().toString().substring(0, 8);
        String sql = "INSERT INTO users(username,password,full_name,role,age,gender) VALUES(?,?,?,'PATIENT',?,?)";
        try (Connection c = Database.get(); PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, username);
            ps.setString(2, Database.hash(java.util.UUID.randomUUID().toString()));
            ps.setString(3, fullName.trim());
            ps.setInt(4, age);
            ps.setString(5, gender);
            ps.executeUpdate();
            try (ResultSet k = ps.getGeneratedKeys()) {
                k.next();
                return new curix.model.Patient(k.getInt(1), username, fullName.trim(), age, gender);
            }
        }
    }

    /** Used at registration and when an older patient account is missing details. */
    public void updatePatientDetails(String username, int age, String gender) throws SQLException, AuthenticationException {
        validatePatientDetails(age, gender);
        try (Connection c = Database.get(); PreparedStatement ps =
                c.prepareStatement("UPDATE users SET age=?, gender=? WHERE username=? AND role='PATIENT'")) {
            ps.setInt(1, age); ps.setString(2, gender); ps.setString(3, username); ps.executeUpdate();
        }
    }

    public User login(String username, String password) throws SQLException, AuthenticationException {
        String sql = "SELECT id, username, full_name, role, age, gender FROM users WHERE username=? AND password=?";
        try (Connection c = Database.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setString(2, Database.hash(password));
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new AuthenticationException("Invalid username or password");
                return map(rs);
            }
        }
    }

    public void add(String username, String password, String fullName, String role)
            throws SQLException, AuthenticationException {
        if (username.isBlank() || password.length() < 4 || fullName.isBlank())
            throw new AuthenticationException("Fill all fields (password min 4 chars)");
        String sql = "INSERT INTO users(username,password,full_name,role) VALUES(?,?,?,?)";
        try (Connection c = Database.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username.trim());
            ps.setString(2, Database.hash(password));
            ps.setString(3, fullName.trim());
            ps.setString(4, role);
            ps.executeUpdate();
        } catch (SQLException e) {
            if (e.getMessage() != null && e.getMessage().contains("UNIQUE"))
                throw new AuthenticationException("Username already taken");
            throw e;
        }
    }

    public List<User> listByRole(String role) throws SQLException {
        List<User> out = new ArrayList<>();
        String sql = "SELECT id, username, full_name, role, age, gender FROM users WHERE role=? ORDER BY full_name";
        try (Connection c = Database.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, role);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next())
                    out.add(map(rs));
            }
        }
        return out;
    }

    public List<User> listAll() throws SQLException {
        List<User> out = new ArrayList<>();
        try (Connection c = Database.get(); Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT id, username, full_name, role, age, gender FROM users ORDER BY role, full_name")) {
            while (rs.next())
                out.add(map(rs));
        }
        return out;
    }

    /** Staff patient registry: {id, name, age, gender, username, upcoming appointments, bills}. No clinical notes are exposed. */
    public List<Object[]> patientRegistry() throws SQLException {
        List<Object[]> out = new ArrayList<>();
        String sql = "SELECT u.id,u.full_name,u.age,u.gender,u.username,"
            + "(SELECT COUNT(*) FROM appointments a WHERE a.patient_id=u.id AND a.slot_date>=date('now')),"
            + "(SELECT COUNT(*) FROM bills b WHERE b.patient_id=u.id) FROM users u WHERE u.role='PATIENT' ORDER BY u.full_name";
        try (Connection c = Database.get(); Statement st = c.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) out.add(new Object[]{rs.getInt(1), rs.getString(2), rs.getInt(3) > 0 ? rs.getInt(3) : "-", rs.getString(4).isBlank() ? "-" : rs.getString(4), isWalkIn(rs.getString(5)) ? "Walk-in (no login)" : rs.getString(5), rs.getInt(6), rs.getInt(7)});
        }
        return out;
    }
}
