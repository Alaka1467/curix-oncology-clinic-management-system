package curix.model;

/** Abstract parent of all roles (Abstraction + Encapsulation). */
public abstract class User {
    private int id;
    private String username;
    private String fullName;

    protected User(int id, String username, String fullName) {
        this.id = id;
        this.username = username;
        this.fullName = fullName;
    }

    public int getId() { return id; }
    public String getUsername() { return username; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    /** Role name as stored in the database. */
    public abstract String getRole();

    @Override public String toString() { return fullName; }

    /** Factory: builds the right subclass from a DB role string. */
    public static User create(int id, String username, String fullName, String role) {
        return create(id, username, fullName, role, 0, "");
    }

    /** Overload that also carries the patient's age and gender (ignored for staff roles). */
    public static User create(int id, String username, String fullName, String role, int age, String gender) {
        switch (role) {
            case "ADMIN":        return new Admin(id, username, fullName);
            case "DOCTOR":       return new Doctor(id, username, fullName);
            case "RECEPTIONIST": return new Receptionist(id, username, fullName);
            default:             return new Patient(id, username, fullName, age, gender);
        }
    }
}
