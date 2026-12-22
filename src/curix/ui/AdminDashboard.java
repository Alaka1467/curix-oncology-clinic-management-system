package curix.ui;

import curix.model.User;

/** Administrator workspace: staff pages plus user management. */
public class AdminDashboard extends DashboardFrame {
    public AdminDashboard(User u) {
        super(u);
        addPage("Overview", OverviewPanel.create("ADMIN", this::live));
        addPage("Appointments", Panels.appointments(u, "ALL", true, this::live));
        addPage("Doctors", Panels.doctors(this::live));
        addPage("Patients", Panels.patients(false, this::live));
        addPage("Medicine Inventory", InventoryPanel.create(u.getFullName(), true, this::live));
        addPage("Hair Donations", Panels.donations(false, this::live));
        addPage("Wig Requests", Panels.wigs(0, "", true, this::live));
        addPage("Users", Panels.userAdmin(this::live));
    }
}
