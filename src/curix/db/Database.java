package curix.db;

import java.security.MessageDigest;
import java.sql.*;

/** Connection controller + schema creation/migration + clearly-labelled demo seed data. */
public final class Database {
    private static final String URL = "jdbc:sqlite:curix.db";

    private Database() {}

    public static Connection get() throws SQLException {
        Connection c = DriverManager.getConnection(URL);
        try (Statement s = c.createStatement()) { s.execute("PRAGMA foreign_keys = ON"); s.execute("PRAGMA busy_timeout = 5000"); }
        return c;
    }

    public static String hash(String pw) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-256").digest(pw.getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            for (byte b : d) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) { throw new RuntimeException(e); }
    }

    public static void init() throws SQLException {
        try (Connection c = get(); Statement s = c.createStatement()) {
            s.execute("CREATE TABLE IF NOT EXISTS users (id INTEGER PRIMARY KEY AUTOINCREMENT,"
                    + " username TEXT UNIQUE NOT NULL, password TEXT NOT NULL,"
                    + " full_name TEXT NOT NULL, role TEXT NOT NULL)");
            s.execute("CREATE TABLE IF NOT EXISTS appointments (id INTEGER PRIMARY KEY AUTOINCREMENT,"
                    + " doctor_id INTEGER NOT NULL, patient_id INTEGER NOT NULL,"
                    + " slot_date TEXT NOT NULL, slot_time TEXT NOT NULL, booked_by TEXT NOT NULL,"
                    + " UNIQUE(doctor_id, slot_date, slot_time),"
                    + " FOREIGN KEY(doctor_id) REFERENCES users(id),"
                    + " FOREIGN KEY(patient_id) REFERENCES users(id))");
            s.execute("CREATE TABLE IF NOT EXISTS medicines (id INTEGER PRIMARY KEY AUTOINCREMENT,"
                    + " name TEXT NOT NULL, mrp REAL NOT NULL, cost_price REAL NOT NULL)");
            s.execute("CREATE TABLE IF NOT EXISTS hair_donations (id INTEGER PRIMARY KEY AUTOINCREMENT,"
                    + " donor_name TEXT NOT NULL, length_inches REAL NOT NULL, hair_status TEXT NOT NULL,"
                    + " contact TEXT, created_on TEXT NOT NULL)");
            s.execute("CREATE TABLE IF NOT EXISTS wig_requests (id INTEGER PRIMARY KEY AUTOINCREMENT,"
                    + " patient_id INTEGER NOT NULL, notes TEXT, status TEXT NOT NULL,"
                    + " created_on TEXT NOT NULL, FOREIGN KEY(patient_id) REFERENCES users(id))");

            // New tables
            s.execute("CREATE TABLE IF NOT EXISTS doctor_profiles (user_id INTEGER PRIMARY KEY,"
                    + " specialty TEXT, department TEXT, bio TEXT, is_demo INTEGER DEFAULT 1,"
                    + " FOREIGN KEY(user_id) REFERENCES users(id))");
            s.execute("CREATE TABLE IF NOT EXISTS stock_movements (id INTEGER PRIMARY KEY AUTOINCREMENT,"
                    + " medicine_id INTEGER NOT NULL, delta INTEGER NOT NULL, reason TEXT NOT NULL,"
                    + " by_user TEXT NOT NULL, created_on TEXT NOT NULL,"
                    + " FOREIGN KEY(medicine_id) REFERENCES medicines(id))");
            s.execute("CREATE TABLE IF NOT EXISTS bills (id INTEGER PRIMARY KEY AUTOINCREMENT,"
                    + " invoice_no TEXT UNIQUE NOT NULL, patient_id INTEGER NOT NULL, scheme TEXT NOT NULL,"
                    + " retail_total REAL NOT NULL, net_total REAL NOT NULL, status TEXT NOT NULL,"
                    + " created_by TEXT NOT NULL, created_on TEXT NOT NULL,"
                    + " FOREIGN KEY(patient_id) REFERENCES users(id))");
            s.execute("CREATE TABLE IF NOT EXISTS bill_items (id INTEGER PRIMARY KEY AUTOINCREMENT,"
                    + " bill_id INTEGER NOT NULL, medicine_id INTEGER NOT NULL, qty INTEGER NOT NULL,"
                    + " unit_price REAL NOT NULL,"
                    + " FOREIGN KEY(bill_id) REFERENCES bills(id), FOREIGN KEY(medicine_id) REFERENCES medicines(id))");

            // Migrations: add columns to tables created by the original version (no-op if present)
            addColumn(c, "medicines", "generic_name", "TEXT DEFAULT ''");
            addColumn(c, "medicines", "category", "TEXT DEFAULT 'General'");
            addColumn(c, "medicines", "dosage_form", "TEXT DEFAULT ''");
            addColumn(c, "medicines", "strength", "TEXT DEFAULT ''");
            addColumn(c, "medicines", "manufacturer", "TEXT DEFAULT ''");
            addColumn(c, "medicines", "batch_no", "TEXT DEFAULT ''");
            addColumn(c, "medicines", "expiry_date", "TEXT DEFAULT ''");
            addColumn(c, "medicines", "stock", "INTEGER DEFAULT 0");
            addColumn(c, "medicines", "min_stock", "INTEGER DEFAULT 10");
            addColumn(c, "medicines", "supplier", "TEXT DEFAULT ''");
            addColumn(c, "medicines", "rx_required", "INTEGER DEFAULT 1");
            addColumn(c, "appointments", "appt_type", "TEXT DEFAULT 'Consultation'");
            addColumn(c, "hair_donations", "reference", "TEXT DEFAULT ''");
            addColumn(c, "hair_donations", "verification", "TEXT DEFAULT 'PENDING'");
            addColumn(c, "hair_donations", "reject_reason", "TEXT DEFAULT ''");
            addColumn(c, "wig_requests", "reference", "TEXT DEFAULT ''");
            addColumn(c, "wig_requests", "phone", "TEXT DEFAULT ''");
            addColumn(c, "wig_requests", "hair_length", "INTEGER DEFAULT 0");
            addColumn(c, "wig_requests", "hair_type", "TEXT DEFAULT ''");
            addColumn(c, "wig_requests", "hair_style", "TEXT DEFAULT ''");
            addColumn(c, "wig_requests", "hair_colour", "TEXT DEFAULT ''");
            addColumn(c, "hair_donations", "hair_type", "TEXT DEFAULT ''");
            addColumn(c, "hair_donations", "hair_style", "TEXT DEFAULT ''");
            addColumn(c, "hair_donations", "hair_colour", "TEXT DEFAULT ''");
            addColumn(c, "users", "age", "INTEGER DEFAULT 0");
            addColumn(c, "users", "gender", "TEXT DEFAULT ''");
            s.execute("CREATE UNIQUE INDEX IF NOT EXISTS ux_med_batch ON medicines(name, batch_no)");
        }
        Seed.run();
    }

    private static void addColumn(Connection c, String table, String col, String def) throws SQLException {
        try (ResultSet rs = c.createStatement().executeQuery("PRAGMA table_info(" + table + ")")) {
            while (rs.next()) if (col.equalsIgnoreCase(rs.getString("name"))) return;
        }
        c.createStatement().execute("ALTER TABLE " + table + " ADD COLUMN " + col + " " + def);
    }
}
