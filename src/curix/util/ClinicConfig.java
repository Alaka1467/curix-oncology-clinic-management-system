package curix.util;

/**
 * SINGLETON design pattern: exactly one shared configuration object for the whole application.
 * Holds the donation programme rules, so they are defined in one place and can be changed in one place.
 */
public final class ClinicConfig {
    private static ClinicConfig instance;          // the only instance

    private final double minHairLengthInches = 12.0;
    private final String clinicName = "CURIX Oncology Clinic";

    private ClinicConfig() { }                     // private constructor: nobody else can create one

    /** Lazy, thread-safe access point. */
    public static synchronized ClinicConfig getInstance() {
        if (instance == null) instance = new ClinicConfig();
        return instance;
    }

    public double getMinHairLengthInches() { return minHairLengthInches; }
    public String getClinicName() { return clinicName; }
}
