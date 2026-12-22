package curix.db;

import curix.model.Medicine;
import java.sql.*;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

public class MedicineDAO {
    private static final String COLS = "id,name,mrp,cost_price,generic_name,category,dosage_form,strength,"
            + "manufacturer,batch_no,expiry_date,stock,min_stock,supplier,rx_required";

    private static Medicine map(ResultSet rs) throws SQLException {
        return new Medicine(rs.getInt(1), rs.getString(2), rs.getDouble(3), rs.getDouble(4),
                nz(rs.getString(5)), nz(rs.getString(6)), nz(rs.getString(7)), nz(rs.getString(8)),
                nz(rs.getString(9)), nz(rs.getString(10)), nz(rs.getString(11)),
                rs.getInt(12), rs.getInt(13), nz(rs.getString(14)), rs.getInt(15) == 1);
    }
    private static String nz(String s) { return s == null ? "" : s; }

    public List<Medicine> listAll() throws SQLException {
        List<Medicine> out = new ArrayList<>();
        try (Connection c = Database.get(); Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT " + COLS + " FROM medicines ORDER BY name")) {
            while (rs.next()) out.add(map(rs));
        }
        return out;
    }

    public Medicine find(int id) throws SQLException {
        try (Connection c = Database.get(); PreparedStatement ps =
                c.prepareStatement("SELECT " + COLS + " FROM medicines WHERE id=?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? map(rs) : null; }
        }
    }

    /** Original 3-argument add, kept for compatibility. */
    public void add(String name, double mrp, double cost) throws SQLException {
        try (Connection c = Database.get(); PreparedStatement ps =
                c.prepareStatement("INSERT INTO medicines(name,mrp,cost_price) VALUES(?,?,?)")) {
            ps.setString(1, name); ps.setDouble(2, mrp); ps.setDouble(3, cost); ps.executeUpdate();
        }
    }

    /** Full add with validation. Rejects bad numbers, bad dates and duplicate name+batch. */
    public void add(Medicine m, String byUser) throws SQLException, IllegalArgumentException {
        validate(m);
        try (Connection c = Database.get()) {
            c.setAutoCommit(false);
            try {
                int id;
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO medicines(name,mrp,cost_price,generic_name,category,dosage_form,strength,manufacturer,"
                        + "batch_no,expiry_date,stock,min_stock,supplier,rx_required) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                        Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, m.getName().trim()); ps.setDouble(2, m.getMrp()); ps.setDouble(3, m.getCostPrice());
                    ps.setString(4, m.getGeneric()); ps.setString(5, m.getCategory()); ps.setString(6, m.getForm());
                    ps.setString(7, m.getStrength()); ps.setString(8, m.getManufacturer()); ps.setString(9, m.getBatch());
                    ps.setString(10, m.getExpiry()); ps.setInt(11, m.getStock()); ps.setInt(12, m.getMinStock());
                    ps.setString(13, m.getSupplier()); ps.setInt(14, m.isRxRequired() ? 1 : 0);
                    ps.executeUpdate();
                    try (ResultSet k = ps.getGeneratedKeys()) { k.next(); id = k.getInt(1); }
                } catch (SQLException e) {
                    if (e.getMessage() != null && e.getMessage().contains("UNIQUE"))
                        throw new IllegalArgumentException("A record with this medicine name and batch number already exists");
                    throw e;
                }
                if (m.getStock() > 0) movement(c, id, m.getStock(), "Opening stock", byUser);
                c.commit();
            } catch (SQLException | RuntimeException e) { c.rollback(); throw e; }
        }
    }

    /** Adjust stock by a signed delta and log it; refuses to go below zero. */
    public void adjustStock(int id, int delta, String reason, String byUser) throws SQLException {
        if (delta == 0) throw new IllegalArgumentException("Quantity change cannot be zero");
        if (reason == null || reason.isBlank()) throw new IllegalArgumentException("A reason is required");
        try (Connection c = Database.get()) {
            c.setAutoCommit(false);
            try {
                try (PreparedStatement ps = c.prepareStatement(
                        "UPDATE medicines SET stock = stock + ? WHERE id=? AND stock + ? >= 0")) {
                    ps.setInt(1, delta); ps.setInt(2, id); ps.setInt(3, delta);
                    if (ps.executeUpdate() == 0) throw new IllegalArgumentException("Stock cannot go below zero");
                }
                movement(c, id, delta, reason.trim(), byUser);
                c.commit();
            } catch (SQLException | RuntimeException e) { c.rollback(); throw e; }
        }
    }

    static void movement(Connection c, int medId, int delta, String reason, String by) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO stock_movements(medicine_id,delta,reason,by_user,created_on) VALUES(?,?,?,?,?)")) {
            ps.setInt(1, medId); ps.setInt(2, delta); ps.setString(3, reason);
            ps.setString(4, by); ps.setString(5, LocalDate.now().toString()); ps.executeUpdate();
        }
    }

    public List<Object[]> movements(int medId) throws SQLException {
        List<Object[]> out = new ArrayList<>();
        try (Connection c = Database.get(); PreparedStatement ps = c.prepareStatement(
                "SELECT created_on,delta,reason,by_user FROM stock_movements WHERE medicine_id=? ORDER BY id DESC")) {
            ps.setInt(1, medId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) out.add(new Object[]{rs.getString(1), rs.getInt(2), rs.getString(3), rs.getString(4)});
            }
        }
        return out;
    }

    private static void validate(Medicine m) {
        if (m.getName() == null || m.getName().isBlank()) throw new IllegalArgumentException("Medicine name is required");
        if (m.getMrp() <= 0 || m.getCostPrice() <= 0) throw new IllegalArgumentException("Prices must be greater than zero");
        if (m.getCostPrice() > m.getMrp()) throw new IllegalArgumentException("Cost price cannot exceed MRP");
        if (m.getStock() < 0 || m.getMinStock() < 0) throw new IllegalArgumentException("Quantities cannot be negative");
        if (m.getBatch().isBlank()) throw new IllegalArgumentException("Batch number is required");
        try { LocalDate.parse(m.getExpiry()); }
        catch (DateTimeParseException e) { throw new IllegalArgumentException("Expiry date must be yyyy-MM-dd"); }
    }
}
