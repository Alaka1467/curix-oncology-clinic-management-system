package curix.ui;

import curix.model.User;

/** Receptionist workspace: booking, billing, inventory, donations and wig requests. */
public class ReceptionistDashboard extends DashboardFrame {
    public ReceptionistDashboard(User u) {
        super(u);
        addPage("Overview", OverviewPanel.create("RECEPTIONIST", this::live));
        addPage("Book Slot", Panels.booking(u, null, this::refreshAll));
        addPage("Appointments", Panels.appointments(u, "ALL", true, this::live));
        addPage("Doctors", Panels.doctors(this::live));
        addPage("Patients", Panels.patients(true, this::live));
        addPage("Medicine Inventory", InventoryPanel.create(u.getFullName(), true, this::live));
        addPage("Pharmacy Billing", BillingPanel.create(u, this::live));
        addPage("Hair Donations", Panels.donations(true, this::live));
        addPage("Wig Requests", Panels.wigs(0, "", true, this::live));
    }
}
