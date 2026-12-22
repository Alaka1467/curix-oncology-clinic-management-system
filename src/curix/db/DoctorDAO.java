package curix.db;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/** Doctor directory. Profile text is DEMONSTRATION data unless an admin replaces it. */
public class DoctorDAO {
    /** {id, name, specialty, department, bio} */
    public List<Object[]> directory() throws SQLException {
        List<Object[]> out = new ArrayList<>();
        try (Connection c = Database.get(); Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT u.id,u.full_name,COALESCE(p.specialty,'Oncology'),COALESCE(p.department,'Oncology'),"
                + "COALESCE(p.bio,'') FROM users u LEFT JOIN doctor_profiles p ON p.user_id=u.id WHERE u.role='DOCTOR' ORDER BY u.full_name")) {
            while (rs.next()) out.add(new Object[]{rs.getInt(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getString(5)});
        }
        return out;
    }

    public void saveProfile(int userId, String specialty, String dept, String bio) throws SQLException {
        try (Connection c = Database.get(); PreparedStatement ps = c.prepareStatement(
                "INSERT INTO doctor_profiles(user_id,specialty,department,bio,is_demo) VALUES(?,?,?,?,0)"
                + " ON CONFLICT(user_id) DO UPDATE SET specialty=excluded.specialty,department=excluded.department,bio=excluded.bio")) {
            ps.setInt(1, userId); ps.setString(2, specialty); ps.setString(3, dept); ps.setString(4, bio); ps.executeUpdate();
        }
    }
}
