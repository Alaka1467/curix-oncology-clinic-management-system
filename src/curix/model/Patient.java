package curix.model;

/** Patient role: books appointments and submits wig requests for themselves. Also holds age and gender. */
public class Patient extends User {
    public static final String[] GENDERS = {"Female", "Male", "Other"};
    private final int age;
    private final String gender;

    public Patient(int id, String username, String fullName) { this(id, username, fullName, 0, ""); }

    public Patient(int id, String username, String fullName, int age, String gender) {
        super(id, username, fullName);
        this.age = age;
        this.gender = gender == null ? "" : gender;
    }

    public int getAge() { return age; }
    public String getGender() { return gender; }
    /** True once age and gender have been filled in. */
    public boolean hasDetails() { return age > 0 && !gender.isBlank(); }

    @Override public String getRole() { return "PATIENT"; }

    /** Shown in dropdowns: "Name (age, gender)". */
    @Override public String toString() {
        return hasDetails() ? getFullName() + " (" + age + ", " + gender + ")" : getFullName() + " (details missing)";
    }
}
