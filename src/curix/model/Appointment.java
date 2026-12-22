package curix.model;

/** One booked slot: doctor, patient, date, time, type and who booked it. Immutable data holder. */
public class Appointment {
    private final int id;
    private final int doctorId, patientId;
    private final String doctorName, patientName, date, time, bookedBy, type;

    public Appointment(int id, int doctorId, String doctorName, int patientId, String patientName,
                       String date, String time, String bookedBy, String type) {
        this.id = id; this.doctorId = doctorId; this.doctorName = doctorName;
        this.patientId = patientId; this.patientName = patientName;
        this.date = date; this.time = time; this.bookedBy = bookedBy; this.type = type == null ? "Consultation" : type;
    }
    public int getId() { return id; }
    public int getDoctorId() { return doctorId; }
    public int getPatientId() { return patientId; }
    public String getDoctorName() { return doctorName; }
    public String getPatientName() { return patientName; }
    public String getDate() { return date; }
    public String getTime() { return time; }
    public String getBookedBy() { return bookedBy; }
    public String getType() { return type; }
}
