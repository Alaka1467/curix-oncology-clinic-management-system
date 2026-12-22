package curix.ui;

import curix.db.*;
import curix.exceptions.InsufficientStockException;
import curix.model.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.*;

/** Pharmacy billing. Karunya Sparsham pricing is unchanged (cost price + 2% handling fee). */
final class BillingPanel {
    private BillingPanel() {}

    static JPanel create(User staff, Consumer<Runnable> reg) {
        MedicineDAO mdao = new MedicineDAO();
        BillDAO bdao = new BillDAO();
        JComboBox<User> patient = new JComboBox<>();
        Panels.patientPicker(patient);
        JLabel loadInfo = new JLabel(" ");
        JComboBox<Medicine> med = new JComboBox<>();
        JTextField filter = new JTextField(10);
        List<Medicine> catalogue = new ArrayList<>();
        Runnable loadMeds = () -> {
            try {
                catalogue.clear(); catalogue.addAll(mdao.listAll());
                String q = filter.getText().trim().toLowerCase();
                Medicine keep = (Medicine) med.getSelectedItem();
                med.removeAllItems();
                for (Medicine m : catalogue) if (q.isEmpty() || (m.getName() + m.getGeneric()).toLowerCase().contains(q)) med.addItem(m);
                if (keep != null) for (int i = 0; i < med.getItemCount(); i++)
                    if (med.getItemAt(i).getId() == keep.getId()) { med.setSelectedIndex(i); break; }
                loadInfo.setForeground(Ui.MUTED);
                loadInfo.setText(med.getItemCount() + " medicine(s) available");
            } catch (Exception e) { loadInfo.setForeground(Ui.URGENT); loadInfo.setText("Could not load medicines: " + e.getMessage()); }
        };
        med.setPrototypeDisplayValue(new Medicine(0, "XXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXX", 0, 0));   // keeps the combo a sensible width
        med.setMaximumRowCount(12);
        loadMeds.run();
        filter.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { loadMeds.run(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { loadMeds.run(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { loadMeds.run(); }
        });
        JSpinner qty = new JSpinner(new SpinnerNumberModel(1, 1, 1000, 1));
        JTable t = Ui.table("Medicine", "Qty", "Market price (MRP)", "Karunya unit price", "Discount", "Line total");
        JLabel summary = new JLabel(" ");
        summary.setFont(Ui.BASE.deriveFont(Font.BOLD, 14f));
        List<Medicine> mm = new ArrayList<>(); List<Integer> qq = new ArrayList<>();

        Runnable recompute = () -> {
            Bill bill = new KarunyaSparshamBill();   // abstract Bill reference, overridden pricing
            List<Object[]> rows = new ArrayList<>();
            for (int i = 0; i < mm.size(); i++) {
                Medicine m = mm.get(i);
                bill.addItem(m, qq.get(i));
                double unit = bill.unitPrice(m);
                rows.add(new Object[]{m.getName(), qq.get(i), String.format("%.2f", m.getMrp()),
                        String.format("%.2f", unit), String.format("%.1f%%", (1 - unit / m.getMrp()) * 100),
                        String.format("%.2f", unit * qq.get(i))});
            }
            Ui.fill(t, rows);
            double retail = bill.getRetailTotal(), net = bill.netPayable();
            double pct = retail == 0 ? 0 : (1 - net / retail) * 100;
            summary.setText(String.format("<html>%s<br>Market total: Rs %.2f &nbsp;|&nbsp; Patient pays: Rs %.2f &nbsp;|&nbsp; Saved: %.1f%%</html>",
                    bill.schemeName(), retail, net, pct));
        };

        JButton add = Ui.secondary("Add item"), remove = Ui.secondary("Remove selected"), clear = Ui.secondary("Clear");
        JButton checkout = Ui.button("Checkout & save invoice");
        add.addActionListener(e -> {
            Medicine picked = (Medicine) med.getSelectedItem();
            if (picked == null) { Ui.error(t, "No medicine selected. Clear the 'Find medicine' box or pick one from the list."); return; }
            Medicine m = picked;
            try { Medicine fresh = mdao.find(picked.getId()); if (fresh != null) m = fresh; }   // latest stock and expiry
            catch (Exception ex) { Ui.error(t, "Could not read the medicine: " + ex.getMessage()); return; }
            int want = (Integer) qty.getValue();
            int already = 0;
            for (int i = 0; i < mm.size(); i++) if (mm.get(i).getId() == m.getId()) already += qq.get(i);
            if (m.isExpired()) { Ui.error(t, m.getName() + " (batch " + m.getBatch() + ") is EXPIRED and cannot be dispensed."); return; }
            if (already + want > m.getStock()) {
                Ui.error(t, "Only " + m.getStock() + " unit(s) of " + m.getName() + " in stock"
                        + (already > 0 ? " (" + already + " already on this bill)" : "") + "."); return;
            }
            if (m.isExpiringSoon() && !Ui.confirm(t, m.getName() + " expires on " + m.getExpiry() + ". Dispense anyway?")) return;
            mm.add(m); qq.add(want); recompute.run();
        });
        remove.addActionListener(e -> {
            int r = t.getSelectedRow();
            if (r < 0) return;
            int i = t.convertRowIndexToModel(r); mm.remove(i); qq.remove(i); recompute.run();
        });
        clear.addActionListener(e -> { mm.clear(); qq.clear(); recompute.run(); });
        checkout.addActionListener(e -> {
            User pt = (User) patient.getSelectedItem();
            if (pt == null) { Ui.error(t, "Select a patient"); return; }
            if (mm.isEmpty()) { Ui.error(t, "Add at least one item"); return; }
            checkout.setEnabled(false);              // guards against double-click duplicate billing
            try {
                Bill bill = new KarunyaSparshamBill();
                for (int i = 0; i < mm.size(); i++) bill.addItem(mm.get(i), qq.get(i));
                String inv = bdao.checkout(bill, pt.getId(), staff.getFullName());
                JTextArea a = new JTextArea(bdao.invoiceText(inv)); a.setEditable(false); a.setFont(new Font("Monospaced", Font.PLAIN, 12));
                mm.clear(); qq.clear(); recompute.run(); loadMeds.run();
                JScrollPane sp = new JScrollPane(a); sp.setPreferredSize(new Dimension(640, 300));
                Object[] opts = {"Print", "Close"};
                if (JOptionPane.showOptionDialog(t, sp, "Invoice " + inv, JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE,
                        null, opts, opts[1]) == 0) { try { a.print(); } catch (Exception pe) { Ui.error(t, "Printing failed: " + pe.getMessage()); } }
            } catch (InsufficientStockException ex) { Ui.error(t, ex.getMessage()); loadMeds.run(); }
            catch (Exception ex) { Ui.error(t, "Billing failed, nothing was saved: " + ex.getMessage()); }
            finally { checkout.setEnabled(true); }
        });

        JTable hist = Ui.table("Invoice", "Date", "Patient", "Market total", "Paid", "Status");
        reg.accept(() -> { try { Ui.fill(hist, bdao.history(0)); } catch (Exception e) { System.err.println(e.getMessage()); } });
        recompute.run();

        JPanel top = new JPanel(); top.setOpaque(false); top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.add(Panels.toolbar(new JLabel("Patient (registered patients only)"), patient));
        top.add(Panels.toolbar(new JLabel("Find medicine"), filter, med, new JLabel("Qty"), qty, add, loadInfo));
        JPanel south = new JPanel(new BorderLayout()); south.setOpaque(false);
        south.add(Panels.toolbar(remove, clear, checkout), BorderLayout.NORTH);
        south.add(summary, BorderLayout.CENTER);
        JPanel bill = Panels.page(top, Panels.scroll(t), south);
        JTabbedPane tabs = new JTabbedPane();
        tabs.add("New bill", bill);
        tabs.add("Billing history", Panels.page(null, Panels.scroll(hist), null));
        JPanel p = new JPanel(new BorderLayout()); p.setOpaque(false); p.add(tabs);
        return p;
    }
}
