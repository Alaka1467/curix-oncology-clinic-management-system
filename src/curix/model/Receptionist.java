package curix.model;

/** Receptionist role: books slots, manages inventory, billing, donations and wig requests. */
public class Receptionist extends User {
    public Receptionist(int id, String username, String fullName) { super(id, username, fullName); }
    @Override public String getRole() { return "RECEPTIONIST"; }
}
