package curix.ui;

import curix.db.MedicineDAO;
import curix.model.Medicine;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import java.util.function.Consumer;
import javax.swing.*;

/** Medicine inventory: search, category/status filters, sorting, add, stock adjust, detail dialog. */
final class InventoryPanel {
    private InventoryPanel() {}

    static JPanel create(String byUser, boolean canEdit, Consumer<Runnable> reg) {
        MedicineDAO dao = new MedicineDAO();
        JTable t = Ui.table("ID", "Medicine", "Generic", "Category", "Form", "Strength", "Batch", "Expiry",
                "Stock", "Min", "Stock status", "Expiry status", "MRP (Rs)", "Rx");
        JTextField search = new JTextField(16);
        JComboBox<String> cat = new JComboBox<>(new String[]{"All categories"});
        JComboBox<String> status = new JComboBox<>(new String[]{"All status", "LOW", "OUT OF STOCK", "EXPIRING SOON", "EXPIRED"});
        JLabel count = new JLabel(" ");
        List<Medicine> all = new ArrayList<>();

        Runnable apply = () -> {
            String q = search.getText().trim().toLowerCase();
            String c = (String) cat.getSelectedItem(), s = (String) status.getSelectedItem();
            List<Object[]> rows = new ArrayList<>();
            for (Medicine m : all) {
                if (!q.isEmpty() && !(m.getName() + " " + m.getGeneric()).toLowerCase().contains(q)) continue;
                if (cat.getSelectedIndex() > 0 && !m.getCategory().equals(c)) continue;
                if (status.getSelectedIndex() > 0 && !(m.stockStatus().equals(s) || m.expiryStatus().equals(s))) continue;
                rows.add(new Object[]{m.getId(), m.getName(), m.getGeneric(), m.getCategory(), m.getForm(), m.getStrength(),
                    m.getBatch(), m.getExpiry(), m.getStock(), m.getMinStock(), m.stockStatus(), m.expiryStatus(),
                    String.format("%.2f", m.getMrp()), m.isRxRequired() ? "Yes" : "No"});
            }
            Ui.fill(t, rows);
            count.setText(rows.size() + " of " + all.size() + " medicines");
        };
        Runnable load = () -> {
            try {
                all.clear(); all.addAll(dao.listAll());
                Object keep = cat.getSelectedItem();
                TreeSet<String> cs = new TreeSet<>(); for (Medicine m : all) cs.add(m.getCategory());
                cat.removeAllItems(); cat.addItem("All categories"); for (String s : cs) cat.addItem(s);
                if (keep != null) cat.setSelectedItem(keep);
                apply.run();
            } catch (Exception e) { System.err.println("Inventory load failed: " + e.getMessage()); }
        };
        search.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { apply.run(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { apply.run(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { apply.run(); }
        });
        cat.addActionListener(e -> apply.run());
        status.addActionListener(e -> apply.run());
        reg.accept(load);

        t.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && t.getSelectedRow() >= 0)
                    details(t, dao, (Integer) t.getValueAt(t.getSelectedRow(), 0));
            }
        });

        JPanel top = Panels.toolbar(new JLabel("Search"), search, cat, status, count);
        JPanel south = new JPanel(new BorderLayout()); south.setOpaque(false);
        JPanel btns = Panels.toolbar();
        JButton view = Ui.secondary("View details");
        view.addActionListener(e -> {
            if (t.getSelectedRow() < 0) { Ui.error(t, "Select a medicine first"); return; }
            details(t, dao, (Integer) t.getValueAt(t.getSelectedRow(), 0));
        });
        btns.add(view);
        if (canEdit) {
            JButton add = Ui.button("Add medicine"), adj = Ui.secondary("Update stock");
            add.addActionListener(e -> addDialog(t, dao, byUser, load));
            adj.addActionListener(e -> {
                if (t.getSelectedRow() < 0) { Ui.error(t, "Select a medicine first"); return; }
                int id = (Integer) t.getValueAt(t.getSelectedRow(), 0);
                JSpinner delta = new JSpinner(new SpinnerNumberModel(10, -100000, 100000, 1));
                JTextField why = new JTextField("Goods received", 18);
                if (JOptionPane.showConfirmDialog(t, Ui.form(new Object[][]{
                        {"Change (+ add / - remove)", delta}, {"Reason", why}}), "Update stock",
                        JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
                try { dao.adjustStock(id, (Integer) delta.getValue(), why.getText(), byUser); load.run(); }
                catch (IllegalArgumentException ex) { Ui.error(t, ex.getMessage()); }
                catch (Exception ex) { Ui.error(t, "Database error: " + ex.getMessage()); }
            });
            btns.add(add); btns.add(adj);
        }
        south.add(btns, BorderLayout.NORTH);
        south.add(Ui.note("Sample catalogue: prices, stock, batches and expiry dates are demonstration values. Verify before real use. "
                + "This list is not a prescribing guide. Click a header to sort."), BorderLayout.SOUTH);
        return Panels.page(top, Panels.scroll(t), south);
    }

    private static void details(Component parent, MedicineDAO dao, int id) {
        try {
            Medicine m = dao.find(id);
            if (m == null) { Ui.error(parent, "Medicine not found"); return; }
            String warn = m.isExpired() ? "\nWARNING: this batch is EXPIRED and must not be dispensed."
                    : m.isExpiringSoon() ? "\nNote: expires within 90 days." : "";
            String text = String.format("%s%nGeneric: %s | Category: %s%nForm: %s | Strength: %s%nManufacturer: %s | Supplier: %s%n"
                    + "Batch: %s | Expiry: %s%nStock: %d (minimum %d) - %s%nMRP: Rs %.2f | Cost: Rs %.2f | Prescription: %s%s%n%nRecent stock movements:%n",
                    m.getName(), m.getGeneric(), m.getCategory(), m.getForm(), m.getStrength(), m.getManufacturer(), m.getSupplier(),
                    m.getBatch(), m.getExpiry(), m.getStock(), m.getMinStock(), m.stockStatus(), m.getMrp(), m.getCostPrice(),
                    m.isRxRequired() ? "required" : "not required", warn);
            StringBuilder sb = new StringBuilder(text);
            int n = 0;
            for (Object[] r : dao.movements(id)) { sb.append(String.format("  %s  %+d  %s (%s)%n", r)); if (++n == 8) break; }
            if (n == 0) sb.append("  none recorded\n");
            JTextArea a = new JTextArea(sb.toString()); a.setEditable(false); a.setFont(new Font("Monospaced", Font.PLAIN, 12));
            JOptionPane.showMessageDialog(parent, new JScrollPane(a) {{ setPreferredSize(new Dimension(520, 320)); }},
                    "Medicine details", JOptionPane.PLAIN_MESSAGE);
        } catch (Exception e) { Ui.error(parent, "Database error: " + e.getMessage()); }
    }

    private static void addDialog(Component parent, MedicineDAO dao, String by, Runnable reload) {
        JTextField name = new JTextField(16), gen = new JTextField(), cat = new JTextField("General"), form = new JTextField(),
                str = new JTextField(), man = new JTextField(), batch = new JTextField(), exp = new JTextField("yyyy-MM-dd"),
                sup = new JTextField(), mrp = new JTextField(), cost = new JTextField();
        JSpinner stock = new JSpinner(new SpinnerNumberModel(0, 0, 1000000, 1)), min = new JSpinner(new SpinnerNumberModel(10, 0, 1000000, 1));
        JCheckBox rx = new JCheckBox("Prescription required", true);
        JPanel f = Ui.form(new Object[][]{{"Medicine name", name}, {"Generic name", gen}, {"Category", cat}, {"Dosage form", form},
            {"Strength", str}, {"Manufacturer", man}, {"Batch number", batch}, {"Expiry (yyyy-MM-dd)", exp}, {"Supplier", sup},
            {"Opening stock", stock}, {"Minimum stock", min}, {"MRP (Rs)", mrp}, {"Cost price (Rs)", cost}, {"", rx}});
        if (JOptionPane.showConfirmDialog(parent, f, "Add medicine", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
        try {
            double m = Double.parseDouble(mrp.getText().trim()), c = Double.parseDouble(cost.getText().trim());
            dao.add(new Medicine(0, name.getText(), m, c, gen.getText().trim(), cat.getText().trim(), form.getText().trim(),
                    str.getText().trim(), man.getText().trim(), batch.getText().trim(), exp.getText().trim(),
                    (Integer) stock.getValue(), (Integer) min.getValue(), sup.getText().trim(), rx.isSelected()), by);
            reload.run();
        } catch (NumberFormatException ex) { Ui.error(parent, "MRP and cost must be numbers"); }
        catch (IllegalArgumentException ex) { Ui.error(parent, ex.getMessage()); }
        catch (Exception ex) { Ui.error(parent, "Database error: " + ex.getMessage()); }
    }
}
