package curix.ui;

import curix.model.User;

/** Patient workspace: booking, own appointments, doctor directory and wig requests. */
public class PatientDashboard extends DashboardFrame {
    public PatientDashboard(User u) {
        super(u);
        addPage("Book Appointment", Panels.booking(u, u, this::refreshAll));
        addPage("My Appointments", Panels.appointments(u, "PATIENT", true, this::live));
        addPage("Doctors", Panels.doctors(this::live));
        addPage("Wig Request", Panels.wigs(u.getId(), u.getFullName() + " (" + u.getUsername() + ")", false, this::live));
    }
}
