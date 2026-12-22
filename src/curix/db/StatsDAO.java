package curix.db;

import java.sql.*;
import java.time.LocalDate;

/** Read-only counts for the overview dashboard. Every number comes from the database. */
public class StatsDAO {
    public int count(String sql, String... args) throws SQLException {
        try (Connection c = Database.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < args.length; i++) ps.setString(i + 1, args[i]);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? rs.getInt(1) : 0; }
        }
    }
    public int appointmentsOn(LocalDate d) throws SQLException {
        return count("SELECT COUNT(*) FROM appointments WHERE slot_date=?", d.toString());
    }
    public int patients() throws SQLException { return count("SELECT COUNT(*) FROM users WHERE role='PATIENT'"); }
    public int doctors() throws SQLException { return count("SELECT COUNT(*) FROM users WHERE role='DOCTOR'"); }
    public int lowStock() throws SQLException { return count("SELECT COUNT(*) FROM medicines WHERE stock <= min_stock"); }
    public int pendingDonations() throws SQLException { return count("SELECT COUNT(*) FROM hair_donations WHERE verification='PENDING'"); }
    public int pendingWigs() throws SQLException { return count("SELECT COUNT(*) FROM wig_requests WHERE status='PENDING'"); }
    public int bills() throws SQLException { return count("SELECT COUNT(*) FROM bills"); }
    public int freeSlotsOn(LocalDate d) throws SQLException {
        return doctors() * 8 - appointmentsOn(d);
    }
}
