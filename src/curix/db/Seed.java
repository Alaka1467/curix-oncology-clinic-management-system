package curix.db;

import java.sql.*;
import java.time.LocalDate;

/** DEMONSTRATION data only. Idempotent: safe to run on a database created by the older version. */
final class Seed {
    private Seed() {}

    static void run() throws SQLException {
        try (Connection c = Database.get()) {
            c.setAutoCommit(false);
            try {
                users(c); removeOldDemoUsers(c); doctors(c); medicines(c);
                c.commit();
            } catch (SQLException e) { c.rollback(); throw e; }
        }
    }

    private static boolean exists(Connection c, String sql, String arg) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, arg);
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        }
    }

    /** Removes the old demo accounts. Matches username AND original full name, so a real patient who
     *  later registers as e.g. "patient1" is never deleted. */
    private static void removeOldDemoUsers(Connection c) throws SQLException {
        String[][] old = {{"drmenon", "Dr. Menon (Oncologist)"}, {"drnair", "Dr. Nair (Oncologist)"},
                          {"patient1", "Demo Patient"}};
        String who = "(SELECT id FROM users WHERE username=? AND full_name=?)";
        String[] sqls = {
            "DELETE FROM bill_items WHERE bill_id IN (SELECT id FROM bills WHERE patient_id IN " + who + ")",
            "DELETE FROM bills WHERE patient_id IN " + who,
            "DELETE FROM appointments WHERE doctor_id IN " + who + " OR patient_id IN " + who,
            "DELETE FROM wig_requests WHERE patient_id IN " + who,
            "DELETE FROM doctor_profiles WHERE user_id IN " + who,
            "DELETE FROM users WHERE username=? AND full_name=?"};
        for (String[] o : old)
            for (String q : sqls) {
                try (PreparedStatement ps = c.prepareStatement(q)) {
                    int n = q.split("\\?", -1).length - 1;
                    for (int i = 0; i < n; i += 2) { ps.setString(i + 1, o[0]); ps.setString(i + 2, o[1]); }
                    ps.executeUpdate();
                }
            }
    }

    private static void users(Connection c) throws SQLException {
        String[][] u = {
            {"admin", "admin123", "System Admin", "ADMIN"},
            {"drnaina", "doc123", "Dr. Naina", "DOCTOR"},
            {"draditya", "doc123", "Dr. Aditya", "DOCTOR"},
            {"drsidharth", "doc123", "Dr. Sidharth", "DOCTOR"},
            {"drzain", "doc123", "Dr. Zain", "DOCTOR"},
            {"reception", "rec123", "Front Desk", "RECEPTIONIST"}};
        String ins = "INSERT INTO users(username,password,full_name,role) VALUES(?,?,?,?)";
        for (String[] r : u) {
            if (exists(c, "SELECT 1 FROM users WHERE username=?", r[0])) continue;
            try (PreparedStatement ps = c.prepareStatement(ins)) {
                ps.setString(1, r[0]); ps.setString(2, Database.hash(r[1]));
                ps.setString(3, r[2]); ps.setString(4, r[3]); ps.executeUpdate();
            }
        }
    }

    /** Specialties/bios are invented demonstration text, not real credentials. */
    private static void doctors(Connection c) throws SQLException {
        String[][] d = {
            {"drnaina", "Medical Oncology", "Medical Oncology", "Demo profile: systemic therapy and chemotherapy consultations."},
            {"draditya", "Surgical Oncology", "Surgical Oncology", "Demo profile: tumour surgery and post-operative follow-up."},
            {"drsidharth", "Radiation Oncology", "Radiation Oncology", "Demo profile: radiotherapy planning and review."},
            {"drzain", "Haematology-Oncology", "Haematology", "Demo profile: blood cancers and supportive care."}};
        for (String[] r : d) {
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT OR IGNORE INTO doctor_profiles(user_id,specialty,department,bio,is_demo)"
                    + " SELECT id,?,?,?,1 FROM users WHERE username=?")) {
                ps.setString(1, r[1]); ps.setString(2, r[2]); ps.setString(3, r[3]); ps.setString(4, r[0]);
                ps.executeUpdate();
            }
        }
    }

    /** {name, generic, category, form, strength, mrp, cost, stock, min, expiryMonthsFromNow, rx}.
     *  Prices/stock/expiry are SAMPLE values; verify before real use. First five keep original prices. */
    private static void medicines(Connection c) throws SQLException {
        Object[][] m = {
            {"Capecitabine 500mg (10 tabs)", "Capecitabine", "Antimetabolite", "Tablet", "500 mg", 4500.0, 1200.0, 40, 10, 14, 1},
            {"Letrozole 2.5mg (10 tabs)", "Letrozole", "Hormonal therapy", "Tablet", "2.5 mg", 600.0, 90.0, 120, 20, 18, 1},
            {"Tamoxifen 20mg (10 tabs)", "Tamoxifen", "Hormonal therapy", "Tablet", "20 mg", 250.0, 40.0, 8, 20, 12, 1},
            {"Imatinib 400mg (10 tabs)", "Imatinib", "Targeted therapy", "Tablet", "400 mg", 9000.0, 650.0, 30, 10, 20, 1},
            {"Sample high-cost oncology drug (illustrative)", "Illustrative", "Targeted therapy", "Injection", "-", 175000.0, 11659.0, 3, 2, 9, 1},
            {"Ondansetron 4mg", "Ondansetron", "Antiemetic", "Tablet", "4 mg", 90.0, 20.0, 200, 40, 20, 1},
            {"Metoclopramide 10mg", "Metoclopramide", "Antiemetic", "Tablet", "10 mg", 40.0, 8.0, 150, 40, 16, 1},
            {"Dexamethasone 4mg", "Dexamethasone", "Corticosteroid", "Tablet", "4 mg", 30.0, 6.0, 25, 40, 1, 1},
            {"Filgrastim 300mcg", "Filgrastim", "Supportive care", "Injection", "300 mcg", 1800.0, 700.0, 12, 10, 8, 1},
            {"Paclitaxel 100mg", "Paclitaxel", "Taxane", "Injection", "100 mg", 6500.0, 1500.0, 20, 6, 15, 1},
            {"Docetaxel 80mg", "Docetaxel", "Taxane", "Injection", "80 mg", 8000.0, 1900.0, 14, 6, 14, 1},
            {"Carboplatin 450mg", "Carboplatin", "Platinum agent", "Injection", "450 mg", 3500.0, 700.0, 18, 6, 13, 1},
            {"Cisplatin 50mg", "Cisplatin", "Platinum agent", "Injection", "50 mg", 900.0, 160.0, 4, 6, 10, 1},
            {"Methotrexate 2.5mg", "Methotrexate", "Antimetabolite", "Tablet", "2.5 mg", 120.0, 25.0, 90, 30, 17, 1},
            {"Leucovorin 15mg", "Leucovorin", "Supportive care", "Tablet", "15 mg", 350.0, 70.0, 45, 15, 11, 1},
            {"Anastrozole 1mg", "Anastrozole", "Hormonal therapy", "Tablet", "1 mg", 400.0, 60.0, 80, 20, 19, 1},
            {"Cyclophosphamide 500mg", "Cyclophosphamide", "Alkylating agent", "Injection", "500 mg", 450.0, 90.0, 35, 10, 12, 1},
            {"Doxorubicin 50mg", "Doxorubicin", "Anthracycline", "Injection", "50 mg", 2200.0, 450.0, 16, 6, 9, 1},
            {"Etoposide 100mg", "Etoposide", "Topoisomerase inhibitor", "Injection", "100 mg", 700.0, 140.0, 22, 6, 7, 1},
            {"Mesna 400mg", "Mesna", "Supportive care", "Injection", "400 mg", 300.0, 60.0, 28, 10, 6, 1},
            {"Normal saline 0.9% 500ml", "Sodium chloride", "IV fluid", "Infusion", "0.9%", 60.0, 30.0, 300, 60, 24, 0},
            {"Oral rehydration salts", "ORS", "Rehydration", "Sachet", "-", 25.0, 8.0, 0, 50, 22, 0},
            {"Paracetamol 500mg", "Paracetamol", "Analgesic", "Tablet", "500 mg", 20.0, 4.0, 500, 100, 21, 0},
            {"Pantoprazole 40mg", "Pantoprazole", "Gastro-protective", "Tablet", "40 mg", 110.0, 22.0, 140, 40, 18, 1},
            {"Cetirizine 10mg", "Cetirizine", "Antihistamine", "Tablet", "10 mg", 35.0, 7.0, 160, 40, 20, 0}};
        int n = 1;
        for (Object[] r : m) {
            String expiry = LocalDate.now().plusMonths((Integer) r[9]).toString();
            String batch = String.format("DEMO-%03d", n++);
            String name = (String) r[0];
            if (exists(c, "SELECT 1 FROM medicines WHERE name=? AND batch_no<>''", name)) continue;
            if (exists(c, "SELECT 1 FROM medicines WHERE name=?", name)) {     // upgrade a legacy row in place
                try (PreparedStatement ps = c.prepareStatement(
                        "UPDATE medicines SET generic_name=?,category=?,dosage_form=?,strength=?,manufacturer='Sample Manufacturer',"
                        + "batch_no=?,expiry_date=?,stock=?,min_stock=?,supplier='Sample Supplier',rx_required=? WHERE name=?")) {
                    fillCommon(ps, r, batch, expiry); ps.setString(10, name); ps.executeUpdate();
                }
                continue;
            }
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO medicines(generic_name,category,dosage_form,strength,manufacturer,batch_no,expiry_date,"
                    + "stock,min_stock,supplier,rx_required,name,mrp,cost_price) VALUES(?,?,?,?,'Sample Manufacturer',?,?,?,?,'Sample Supplier',?,?,?,?)")) {
                fillCommon(ps, r, batch, expiry);
                ps.setString(10, name); ps.setDouble(11, (Double) r[5]); ps.setDouble(12, (Double) r[6]);
                ps.executeUpdate();
            }
        }
    }

    private static void fillCommon(PreparedStatement ps, Object[] r, String batch, String expiry) throws SQLException {
        ps.setString(1, (String) r[1]); ps.setString(2, (String) r[2]); ps.setString(3, (String) r[3]);
        ps.setString(4, (String) r[4]); ps.setString(5, batch); ps.setString(6, expiry);
        ps.setInt(7, (Integer) r[7]); ps.setInt(8, (Integer) r[8]); ps.setInt(9, (Integer) r[10]);
    }
}
