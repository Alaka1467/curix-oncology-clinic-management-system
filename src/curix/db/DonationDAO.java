package curix.db;

import curix.exceptions.InvalidDonationException;
import curix.notify.Notifier;
import curix.notify.SimulatedSmsGateway;
import curix.notify.SmsNotifierAdapter;
import curix.util.ClinicConfig;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Hair donation + wig request registry, with donor-to-patient matching. register(...) is overloaded (polymorphism). */
public class DonationDAO {
    public static final double MIN_LENGTH_INCHES = ClinicConfig.getInstance().getMinHairLengthInches();   // Singleton
    public static final String REQUIRED_STATUS = "Clean and Dry";
    public static final String[] HAIR_TYPES = {"Straight", "Wavy", "Curly", "Coily"};
    public static final String[] HAIR_STYLES = {"One-length", "Layered", "Bob / short cut"};
    public static final String[] COLOURS = {"Black", "Dark brown", "Brown", "Grey / white"};
    /** Program code depends only on the Notifier interface; the Adapter hides the gateway. */
    private final Notifier notifier = new SmsNotifierAdapter(new SimulatedSmsGateway());
    private static final String PHONE_RE = "^\\+91[6-9]\\d{9}$";
    private static final String EMAIL_RE = "^[A-Za-z0-9._%+-]+@gmail\\.com$";

    // ------------------------------------------------------------ rules
    /** "" = form not complete yet, null = eligible, otherwise the reason donation is not possible. */
    public static String eligibilityProblem(int lengthInches, Boolean cleanDry, Boolean gel, Boolean coloured,
                                            Boolean treated, boolean tied) {
        if (lengthInches < 0 || cleanDry == null || gel == null || coloured == null || treated == null) return "";
        if (lengthInches < MIN_LENGTH_INCHES) return "Hair must be at least " + (int) MIN_LENGTH_INCHES + " inches long.";
        if (!cleanDry) return "Hair must be clean and dry.";
        if (gel) return "Hair with styling gel or products cannot be accepted.";
        if (coloured) return "Coloured or dyed hair cannot be accepted.";
        if (treated) return "Chemically treated hair (rebonded, permed, relaxed) cannot be accepted.";
        if (!tied) return "Please tie or secure your hair before cutting.";
        return null;
    }

    public static boolean validPhone(String p) { return p != null && p.replaceAll("\\s", "").matches(PHONE_RE); }

    // ------------------------------------------------------------ donations
    /** Overload 1: minimal form (assumes status = Clean and Dry, no contact). */
    public void register(String donor, double lengthInches) throws SQLException, InvalidDonationException {
        register(donor, lengthInches, REQUIRED_STATUS, "");
    }

    /** Overload 2: full form with status and contact. */
    public void register(String donor, double lengthInches, String status, String contact)
            throws SQLException, InvalidDonationException {
        validate(donor, lengthInches, status);
        insert(donor, lengthInches, contact, "", "", "");
    }

    /** Overload 3: accepts raw text length from a GUI field. */
    public void register(String donor, String lengthText, String status, String contact)
            throws SQLException, InvalidDonationException {
        double len;
        try { len = Double.parseDouble(lengthText.trim()); }
        catch (NumberFormatException e) { throw new InvalidDonationException("Length must be a number (inches)"); }
        register(donor, len, status, contact);
    }

    /** Stored as PENDING: staff verify before acceptance. Returns the reference number. */
    private String insert(String donor, double len, String contact, String type, String style, String colour)
            throws SQLException {
        String ref = "DON-" + LocalDate.now().toString().replace("-", "") + "-" + (int) (Math.random() * 9000 + 1000);
        String sql = "INSERT INTO hair_donations(donor_name,length_inches,hair_status,contact,created_on,reference,verification,"
                + "hair_type,hair_style,hair_colour) VALUES(?,?,?,?,?,?,'PENDING',?,?,?)";
        try (Connection c = Database.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, donor.trim()); ps.setDouble(2, len); ps.setString(3, REQUIRED_STATUS); ps.setString(4, contact);
            ps.setString(5, LocalDate.now().toString()); ps.setString(6, ref);
            ps.setString(7, type); ps.setString(8, style); ps.setString(9, colour);
            ps.executeUpdate();
        }
        return ref;
    }

    /** Donor form (public portal or receptionist). Validates everything, returns the reference number. */
    public String submit(String name, String email, String phone, int lengthInches, String type, String style,
                         String colour, Boolean cleanDry, Boolean gel, Boolean coloured, Boolean treated,
                         boolean tied, boolean consent, String extra) throws SQLException, InvalidDonationException {
        if (name == null || name.isBlank()) throw new InvalidDonationException("Full name is required");
        if (email == null || !email.trim().matches(EMAIL_RE))
            throw new InvalidDonationException("Email must be in the format name@gmail.com");
        if (!validPhone(phone))
            throw new InvalidDonationException("Phone must be +91 followed by 10 digits starting with 6, 7, 8 or 9");
        if (type == null || style == null || colour == null)
            throw new InvalidDonationException("Choose hair type, hairstyle and natural colour");
        String p = eligibilityProblem(lengthInches, cleanDry, gel, coloured, treated, tied);
        if (p != null) throw new InvalidDonationException(p.isEmpty() ? "Please answer every hair question" : p);
        if (!consent) throw new InvalidDonationException("Please accept the privacy notice");
        return insert(name, lengthInches, email.trim() + " | " + phone.replaceAll("\\s", "")
                + (extra == null || extra.isBlank() ? "" : " | " + extra.trim()), type, style, colour);
    }

    /** Donor status check: needs the reference AND the email/phone used, so references can't be guessed. */
    public String donorStatus(String reference, String contactPart) throws SQLException {
        String none = "No donation found for that reference and contact detail.";
        if (reference == null || reference.isBlank()) return none;
        try (Connection c = Database.get(); PreparedStatement ps = c.prepareStatement(
                "SELECT verification,reject_reason,contact FROM hair_donations WHERE reference=?")) {
            ps.setString(1, reference.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next() || contactPart == null || contactPart.isBlank()
                        || !rs.getString(3).toLowerCase().contains(contactPart.trim().toLowerCase())) return none;
                String st = rs.getString(1);
                return "Status: " + st + ("REJECTED".equals(st) ? " - " + rs.getString(2) : "");
            }
        }
    }

    /** Staff action. A rejection needs a reason. Returns the notification text that was sent to the donor ("" if none). */
    public String setVerification(int id, String status, String reason) throws SQLException {
        if (!status.equals("PENDING") && !status.equals("ACCEPTED") && !status.equals("REJECTED"))
            throw new IllegalArgumentException("Unknown status");
        if (status.equals("REJECTED") && (reason == null || reason.isBlank()))
            throw new IllegalArgumentException("Give a reason when rejecting a donation");
        try (Connection c = Database.get(); PreparedStatement ps = c.prepareStatement(
                "UPDATE hair_donations SET verification=?, reject_reason=? WHERE id=?")) {
            ps.setString(1, status); ps.setString(2, reason == null ? "" : reason); ps.setInt(3, id); ps.executeUpdate();
        }
        try (Connection c = Database.get(); PreparedStatement ps = c.prepareStatement(
                "SELECT contact,reference FROM hair_donations WHERE id=?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return "";
                String to = lastPart(rs.getString(1), "+91");
                String text = "CURIX: your hair donation " + rs.getString(2) + " is now " + status
                        + ("REJECTED".equals(status) ? " (" + reason + ")" : "") + ".";
                notifier.notifyPerson(to, text);
                return to.isEmpty() ? "" : "To " + to + ": " + text;
            }
        }
    }

    /** Pulls the +91 phone number out of "email | +91xxxxxxxxxx | logistics". */
    private static String lastPart(String contact, String prefix) {
        if (contact == null) return "";
        for (String part : contact.split("\\|")) if (part.trim().startsWith(prefix)) return part.trim();
        return "";
    }

    private void validate(String donor, double len, String status) throws InvalidDonationException {
        if (donor == null || donor.isBlank()) throw new InvalidDonationException("Donor name is required");
        if (len < MIN_LENGTH_INCHES)
            throw new InvalidDonationException("Hair must be at least " + (int) MIN_LENGTH_INCHES + " inches long");
        if (!REQUIRED_STATUS.equalsIgnoreCase(status))
            throw new InvalidDonationException("Hair must be '" + REQUIRED_STATUS + "'");
    }

    public List<Object[]> donations() throws SQLException {
        List<Object[]> out = new ArrayList<>();
        try (Connection c = Database.get(); Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT id,reference,donor_name,length_inches,hair_type,hair_style,hair_colour,"
                     + "verification,created_on FROM hair_donations ORDER BY id DESC")) {
            while (rs.next()) out.add(new Object[]{rs.getInt(1), rs.getString(2), rs.getString(3), rs.getDouble(4),
                rs.getString(5), rs.getString(6), rs.getString(7), rs.getString(8), rs.getString(9)});
        }
        return out;
    }

    // ------------------------------------------------------------ wig requests
    /** Patient wig request. Phone and every preference are required. Returns the tracking reference. */
    public String requestWig(int patientId, String phone, int lengthInches, String type, String style,
                             String colour, String notes) throws SQLException, InvalidDonationException {
        if (!validPhone(phone))
            throw new InvalidDonationException("Phone must be +91 followed by 10 digits starting with 6, 7, 8 or 9");
        if (lengthInches <= 0 || type == null || style == null || colour == null)
            throw new InvalidDonationException("Choose wig length, hair type, hairstyle and colour");
        String ref = "WIG-" + LocalDate.now().toString().replace("-", "") + "-" + (int) (Math.random() * 9000 + 1000);
        String sql = "INSERT INTO wig_requests(patient_id,notes,status,created_on,reference,phone,hair_length,hair_type,"
                + "hair_style,hair_colour) VALUES(?,?,?,?,?,?,?,?,?,?)";
        try (Connection c = Database.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, patientId); ps.setString(2, notes == null ? "" : notes); ps.setString(3, "PENDING");
            ps.setString(4, LocalDate.now().toString()); ps.setString(5, ref); ps.setString(6, phone.replaceAll("\\s", ""));
            ps.setInt(7, lengthInches); ps.setString(8, type); ps.setString(9, style); ps.setString(10, colour);
            ps.executeUpdate();
        }
        return ref;
    }

    /** Returns the notification text sent to the patient ("" if none). */
    public String setWigStatus(int id, String status) throws SQLException {
        try (Connection c = Database.get(); PreparedStatement ps =
                c.prepareStatement("UPDATE wig_requests SET status=? WHERE id=?")) {
            ps.setString(1, status); ps.setInt(2, id); ps.executeUpdate();
        }
        try (Connection c = Database.get(); PreparedStatement ps = c.prepareStatement(
                "SELECT phone,reference FROM wig_requests WHERE id=?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return "";
                String text = "CURIX: your wig request " + rs.getString(2) + " is now " + status + ".";
                notifier.notifyPerson(rs.getString(1), text);
                return "To " + rs.getString(1) + ": " + text;
            }
        }
    }

    /** patientId <= 0 returns all requests. */
    public List<Object[]> wigRequests(int patientId) throws SQLException {
        List<Object[]> out = new ArrayList<>();
        String sql = "SELECT w.id,w.reference,u.full_name,w.phone,w.hair_length,w.hair_type,w.hair_style,w.hair_colour,w.status,w.created_on"
                + " FROM wig_requests w JOIN users u ON u.id=w.patient_id"
                + (patientId > 0 ? " WHERE w.patient_id=?" : "") + " ORDER BY w.id DESC";
        try (Connection c = Database.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            if (patientId > 0) ps.setInt(1, patientId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) out.add(new Object[]{rs.getInt(1), rs.getString(2), rs.getString(3), rs.getString(4),
                    rs.getInt(5), rs.getString(6), rs.getString(7), rs.getString(8), rs.getString(9), rs.getString(10)});
            }
        }
        return out;
    }

    // ------------------------------------------------------------ matching
    /**
     * ACCEPTED donations that suit a wig request. Must have the same hair type and be at least as long as
     * the wig length wanted. Same colour and same hairstyle make it a better match.
     * Rows: {reference, donor, length, type, style, colour, match level}.
     */
    public List<Object[]> matchesFor(int wigId) throws SQLException {
        List<Object[]> out = new ArrayList<>();
        try (Connection c = Database.get()) {
            int want; String type, style, colour;
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT hair_length,hair_type,hair_style,hair_colour FROM wig_requests WHERE id=?")) {
                ps.setInt(1, wigId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) return out;
                    want = rs.getInt(1); type = rs.getString(2); style = rs.getString(3); colour = rs.getString(4);
                }
            }
            List<Object[]> scored = new ArrayList<>();
            try (Statement s = c.createStatement(); ResultSet rs = s.executeQuery(
                    "SELECT reference,donor_name,length_inches,hair_type,hair_style,hair_colour FROM hair_donations WHERE verification='ACCEPTED'")) {
                while (rs.next()) {
                    if (type == null || !type.equals(rs.getString(4)) || rs.getDouble(3) < want) continue;
                    int score = (colour != null && colour.equals(rs.getString(6)) ? 2 : 0) + (style != null && style.equals(rs.getString(5)) ? 1 : 0);
                    String level = score == 3 ? "PERFECT MATCH" : score == 2 ? "GREAT MATCH (colour)" : score == 1 ? "GOOD (style, different colour)" : "POSSIBLE (type and length only)";
                    scored.add(new Object[]{score, new Object[]{rs.getString(1), rs.getString(2), rs.getDouble(3), rs.getString(4),
                        rs.getString(5), rs.getString(6), level}});
                }
            }
            scored.sort((a, b) -> (Integer) b[0] - (Integer) a[0]);
            for (Object[] x : scored) out.add((Object[]) x[1]);
        }
        return out;
    }
}
