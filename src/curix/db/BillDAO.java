package curix.db;

import curix.exceptions.InsufficientStockException;
import curix.model.Bill;
import curix.model.Medicine;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Saves a bill and deducts stock in ONE transaction (all-or-nothing). */
public class BillDAO {

    /** @return invoice number */
    public String checkout(Bill bill, int patientId, String byUser) throws SQLException, InsufficientStockException {
        if (bill.getLines().isEmpty()) throw new IllegalArgumentException("Add at least one item");
        try (Connection c = Database.get()) {
            c.setAutoCommit(false);
            try {
                // Re-check against the live database inside the transaction
                for (Bill.Line l : bill.getLines()) {
                    Medicine m = fresh(c, l.getMedicine().getId());
                    if (m == null) throw new InsufficientStockException("Medicine no longer exists: " + l.getMedicine().getName());
                    if (m.isExpired()) throw new InsufficientStockException(m.getName() + " (batch " + m.getBatch() + ") is expired and cannot be dispensed");
                }
                String invoice = "INV-" + LocalDate.now().toString().replace("-", "") + "-" + System.nanoTime() % 1000000;
                long billId;
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO bills(invoice_no,patient_id,scheme,retail_total,net_total,status,created_by,created_on) VALUES(?,?,?,?,?,?,?,?)",
                        Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, invoice); ps.setInt(2, patientId); ps.setString(3, bill.schemeName());
                    ps.setDouble(4, bill.getRetailTotal()); ps.setDouble(5, bill.netPayable());
                    ps.setString(6, "PAID"); ps.setString(7, byUser); ps.setString(8, LocalDate.now().toString());
                    ps.executeUpdate();
                    try (ResultSet k = ps.getGeneratedKeys()) { k.next(); billId = k.getLong(1); }
                }
                for (Bill.Line l : bill.getLines()) {
                    try (PreparedStatement ps = c.prepareStatement(
                            "UPDATE medicines SET stock = stock - ? WHERE id=? AND stock >= ?")) {
                        ps.setInt(1, l.getQty()); ps.setInt(2, l.getMedicine().getId()); ps.setInt(3, l.getQty());
                        if (ps.executeUpdate() == 0)
                            throw new InsufficientStockException("Only " + fresh(c, l.getMedicine().getId()).getStock()
                                    + " unit(s) of " + l.getMedicine().getName() + " in stock");
                    }
                    try (PreparedStatement ps = c.prepareStatement(
                            "INSERT INTO bill_items(bill_id,medicine_id,qty,unit_price) VALUES(?,?,?,?)")) {
                        ps.setLong(1, billId); ps.setInt(2, l.getMedicine().getId()); ps.setInt(3, l.getQty());
                        ps.setDouble(4, bill.unitPrice(l.getMedicine())); ps.executeUpdate();
                    }
                    MedicineDAO.movement(c, l.getMedicine().getId(), -l.getQty(), "Dispensed on " + invoice, byUser);
                }
                c.commit();
                return invoice;
            } catch (SQLException | RuntimeException | InsufficientStockException e) { c.rollback(); throw e; }
        }
    }

    private Medicine fresh(Connection c, int id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT id,name,mrp,cost_price,generic_name,category,dosage_form,strength,manufacturer,batch_no,expiry_date,"
                + "stock,min_stock,supplier,rx_required FROM medicines WHERE id=?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                String exp = rs.getString(11);
                return new Medicine(rs.getInt(1), rs.getString(2), rs.getDouble(3), rs.getDouble(4), "", "", "", "", "",
                        rs.getString(10) == null ? "" : rs.getString(10), exp == null ? "" : exp,
                        rs.getInt(12), rs.getInt(13), "", true);
            }
        }
    }

    /** patientId <= 0 returns all. */
    public List<Object[]> history(int patientId) throws SQLException {
        List<Object[]> out = new ArrayList<>();
        String sql = "SELECT b.invoice_no,b.created_on,u.full_name,b.retail_total,b.net_total,b.status FROM bills b"
                + " JOIN users u ON u.id=b.patient_id" + (patientId > 0 ? " WHERE b.patient_id=?" : "") + " ORDER BY b.id DESC";
        try (Connection c = Database.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            if (patientId > 0) ps.setInt(1, patientId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) out.add(new Object[]{rs.getString(1), rs.getString(2), rs.getString(3),
                    String.format("%.2f", rs.getDouble(4)), String.format("%.2f", rs.getDouble(5)), rs.getString(6)});
            }
        }
        return out;
    }

    public String invoiceText(String invoiceNo) throws SQLException {
        StringBuilder sb = new StringBuilder();
        try (Connection c = Database.get(); PreparedStatement ps = c.prepareStatement(
                "SELECT b.id,b.invoice_no,b.created_on,b.patient_id,u.full_name,b.scheme,b.retail_total,b.net_total,b.status"
                + " FROM bills b JOIN users u ON u.id=b.patient_id WHERE b.invoice_no=?")) {
            ps.setString(1, invoiceNo);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return "Invoice not found";
                sb.append("CURIX ONCOLOGY CLINIC - INVOICE\n").append("Invoice: ").append(rs.getString(2))
                  .append("   Date: ").append(rs.getString(3)).append("\nPatient ID: ").append(rs.getInt(4))
                  .append("   Name: ").append(rs.getString(5)).append("\nScheme: ").append(rs.getString(6)).append("\n\n");
                long id = rs.getLong(1); double retail = rs.getDouble(7), net = rs.getDouble(8); String st = rs.getString(9);
                try (PreparedStatement p2 = c.prepareStatement(
                        "SELECT m.name,i.qty,i.unit_price FROM bill_items i JOIN medicines m ON m.id=i.medicine_id WHERE i.bill_id=?")) {
                    p2.setLong(1, id);
                    try (ResultSet r2 = p2.executeQuery()) {
                        while (r2.next()) sb.append(String.format("%-48s x%-4d @ %10.2f = %12.2f%n",
                            r2.getString(1), r2.getInt(2), r2.getDouble(3), r2.getInt(2) * r2.getDouble(3)));
                    }
                }
                sb.append(String.format("%nMarket total (MRP): Rs %.2f%nPatient pays:       Rs %.2f%nPayment status: %s%n", retail, net, st));
            }
        }
        return sb.toString();
    }
}
