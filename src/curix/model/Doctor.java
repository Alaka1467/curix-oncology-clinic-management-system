package curix.model;

/** Doctor role: sees only their own schedule. */
public class Doctor extends User {
    public Doctor(int id, String username, String fullName) { super(id, username, fullName); }
    @Override public String getRole() { return "DOCTOR"; }
}
