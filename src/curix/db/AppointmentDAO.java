package curix.db;

import curix.exceptions.SlotUnavailableException;
import curix.model.Appointment;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class AppointmentDAO {
    private static final String SELECT =
        "SELECT a.id, a.doctor_id, d.full_name, a.patient_id, p.full_name, a.slot_date, a.slot_time, a.booked_by, a.appt_type"
        + " FROM appointments a JOIN users d ON d.id=a.doctor_id JOIN users p ON p.id=a.patient_id ";

    /** Books a slot or throws SlotUnavailableException if already occupied. */
    public void book(int doctorId, int patientId, String date, String time, String bookedBy)
            throws SQLException, SlotUnavailableException {
        book(doctorId, patientId, date, time, bookedBy, "Consultation");
    }

    /** Overload with appointment type (Consultation, Follow-up, Chemotherapy consultation). */
    public void book(int doctorId, int patientId, String date, String time, String bookedBy, String type)
            throws SQLException, SlotUnavailableException {
        try (Connection c = Database.get()) {
            String chk = "SELECT 1 FROM appointments WHERE doctor_id=? AND slot_date=? AND slot_time=?";
            try (PreparedStatement ps = c.prepareStatement(chk)) {
                ps.setInt(1, doctorId); ps.setString(2, date); ps.setString(3, time);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) throw new SlotUnavailableException(
                        "That doctor is already booked on " + date + " at " + time);
                }
            }
            String ins = "INSERT INTO appointments(doctor_id,patient_id,slot_date,slot_time,booked_by,appt_type) VALUES(?,?,?,?,?,?)";
            try (PreparedStatement ps = c.prepareStatement(ins)) {
                ps.setInt(1, doctorId); ps.setInt(2, patientId);
                ps.setString(3, date); ps.setString(4, time); ps.setString(5, bookedBy); ps.setString(6, type);
                ps.executeUpdate();
            } catch (SQLException e) { // UNIQUE constraint = race condition guard
                if (e.getMessage() != null && e.getMessage().contains("UNIQUE"))
                    throw new SlotUnavailableException("That slot was just taken. Pick another.");
                throw e;
            }
        }
    }

    /** Slots already taken for one doctor on one date (used to disable slots in the UI). */
    public java.util.Set<String> bookedSlots(int doctorId, String date) throws SQLException {
        java.util.Set<String> out = new java.util.HashSet<>();
        try (Connection c = Database.get(); PreparedStatement ps = c.prepareStatement(
                "SELECT slot_time FROM appointments WHERE doctor_id=? AND slot_date=?")) {
            ps.setInt(1, doctorId); ps.setString(2, date);
            try (ResultSet rs = ps.executeQuery()) { while (rs.next()) out.add(rs.getString(1)); }
        }
        return out;
    }

    /** Move an appointment; the UNIQUE constraint + check prevent double booking. */
    public void reschedule(int id, String date, String time) throws SQLException, SlotUnavailableException {
        try (Connection c = Database.get()) {
            int doctorId;
            try (PreparedStatement ps = c.prepareStatement("SELECT doctor_id FROM appointments WHERE id=?")) {
                ps.setInt(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) throw new IllegalArgumentException("Appointment no longer exists");
                    doctorId = rs.getInt(1);
                }
            }
            try (PreparedStatement ps = c.prepareStatement(
                    "UPDATE appointments SET slot_date=?, slot_time=? WHERE id=?")) {
                ps.setString(1, date); ps.setString(2, time); ps.setInt(3, id); ps.executeUpdate();
            } catch (SQLException e) {
                if (e.getMessage() != null && e.getMessage().contains("UNIQUE"))
                    throw new SlotUnavailableException("That doctor is already booked on " + date + " at " + time);
                throw e;
            }
        }
    }

    /** Cancel with an ownership check: a patient may only cancel their own; staff (patientId<=0) any. */
    public void cancel(int id, int onlyPatientId) throws SQLException {
        String sql = "DELETE FROM appointments WHERE id=?" + (onlyPatientId > 0 ? " AND patient_id=?" : "");
        try (Connection c = Database.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id); if (onlyPatientId > 0) ps.setInt(2, onlyPatientId);
            if (ps.executeUpdate() == 0) throw new IllegalArgumentException("Not allowed or appointment not found");
        }
    }

    public void cancel(int id) throws SQLException {
        try (Connection c = Database.get(); PreparedStatement ps =
                c.prepareStatement("DELETE FROM appointments WHERE id=?")) {
            ps.setInt(1, id); ps.executeUpdate();
        }
    }

    /** column: null = all, "doctor_id" or "patient_id" to filter. */
    public List<Appointment> list(String column, int userId) throws SQLException {
        String sql = SELECT + (column == null ? "" : "WHERE a." + column + "=? ")
                + "ORDER BY a.slot_date, a.slot_time";
        List<Appointment> out = new ArrayList<>();
        try (Connection c = Database.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            if (column != null) ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) out.add(new Appointment(rs.getInt(1), rs.getInt(2), rs.getString(3),
                    rs.getInt(4), rs.getString(5), rs.getString(6), rs.getString(7), rs.getString(8), rs.getString(9)));
            }
        }
        return out;
    }

    public List<Appointment> listAll() throws SQLException { return list(null, 0); }
    public List<Appointment> listForDoctor(int id) throws SQLException { return list("doctor_id", id); }
    public List<Appointment> listForPatient(int id) throws SQLException { return list("patient_id", id); }
}
