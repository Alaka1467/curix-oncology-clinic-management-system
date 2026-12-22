package curix.ui;

import curix.model.User;

/** Doctors only see their own schedule (role isolation); no billing, inventory or admin pages. */
public class DoctorDashboard extends DashboardFrame {
    public DoctorDashboard(User u) {
        super(u);
        addPage("Overview", OverviewPanel.create("DOCTOR", this::live));
        addPage("My Schedule", Panels.appointments(u, "DOCTOR", false, this::live));
        addPage("Doctors", Panels.doctors(this::live));
    }
}
