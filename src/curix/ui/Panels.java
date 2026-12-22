package curix.ui;

import curix.db.*;
import curix.exceptions.*;
import curix.model.*;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.event.PopupMenuEvent;
import javax.swing.event.PopupMenuListener;
import javax.swing.table.TableRowSorter;

/** Reusable pages shared across role dashboards. */
final class Panels {
    private Panels() {}

    /** Live text filter over every column of a table. */
    static JTextField searchBox(JTable t, String hint) {
        JTextField f = new JTextField(18);
        f.setToolTipText(hint);
        f.getDocument().addDocumentListener(new DocumentListener() {
            void go() {
                @SuppressWarnings("unchecked") TableRowSorter<javax.swing.table.TableModel> s =
                        (TableRowSorter<javax.swing.table.TableModel>) t.getRowSorter();
                String q = f.getText().trim();
                s.setRowFilter(q.isEmpty() ? null : RowFilter.regexFilter("(?i)" + java.util.regex.Pattern.quote(q)));
            }
            public void insertUpdate(DocumentEvent e) { go(); }
            public void removeUpdate(DocumentEvent e) { go(); }
            public void changedUpdate(DocumentEvent e) { go(); }
        });
        return f;
    }

    static JPanel toolbar(Component... items) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4)); p.setOpaque(false);
        for (Component c : items) p.add(c);
        return p;
    }

    static JPanel page(JComponent top, JComponent center, JComponent bottom) {
        JPanel p = new JPanel(new BorderLayout(0, 8)); p.setOpaque(false);
        if (top != null) p.add(top, BorderLayout.NORTH);
        p.add(center, BorderLayout.CENTER);
        if (bottom != null) p.add(bottom, BorderLayout.SOUTH);
        return p;
    }

    static JScrollPane scroll(JTable t) {
        JScrollPane s = new JScrollPane(t);
        s.setBorder(BorderFactory.createLineBorder(Ui.BORDER));
        s.getViewport().setBackground(Ui.CARD);
        return s;
    }

    private static int modelRow(JTable t) {
        int r = t.getSelectedRow();
        return r < 0 ? -1 : t.convertRowIndexToModel(r);
    }
    private static Object cell(JTable t, int col) { return t.getModel().getValueAt(modelRow(t), col); }

    // ---------------------------------------------------------------- appointments
    /** mode: ALL, DOCTOR, PATIENT. staffActions: reschedule + cancel (staff) ; patient may cancel own. */
    static JPanel appointments(User u, String mode, boolean canCancel, Consumer<Runnable> reg) {
        AppointmentDAO dao = new AppointmentDAO();
        JTable t = Ui.table("ID", "Date", "Time", "Type", "Doctor", "Patient", "Booked by");
        Runnable refresh = () -> {
            try {
                List<Appointment> list = mode.equals("DOCTOR") ? dao.listForDoctor(u.getId())
                        : mode.equals("PATIENT") ? dao.listForPatient(u.getId()) : dao.listAll();
                List<Object[]> rows = new ArrayList<>();
                for (Appointment a : list)
                    rows.add(new Object[]{a.getId(), a.getDate(), a.getTime(), a.getType(), a.getDoctorName(), a.getPatientName(), a.getBookedBy()});
                Ui.fill(t, rows);
            } catch (Exception e) { System.err.println("Appointments refresh failed: " + e.getMessage()); }
        };
        reg.accept(refresh);
        JPanel bar = toolbar(new JLabel("Search"), searchBox(t, "Filter by date, doctor, patient, type"));
        JPanel p = page(bar, scroll(t), null);
        if (canCancel) {
            JButton resched = Ui.secondary("Reschedule"), cancel = Ui.secondary("Cancel appointment");
            cancel.setForeground(Ui.URGENT);
            resched.addActionListener(e -> {
                if (modelRow(t) < 0) { Ui.error(p, "Select an appointment first"); return; }
                JTextField d = new JTextField(String.valueOf(cell(t, 1)), 10);
                JComboBox<String> s = new JComboBox<>(Ui.SLOTS); s.setSelectedItem(cell(t, 2));
                if (JOptionPane.showConfirmDialog(p, Ui.form(new Object[][]{{"New date (yyyy-MM-dd)", d}, {"New time", s}}),
                        "Reschedule", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
                try {
                    LocalDate day = LocalDate.parse(d.getText().trim());
                    if (day.isBefore(LocalDate.now())) throw new IllegalArgumentException("Date cannot be in the past");
                    dao.reschedule((Integer) cell(t, 0), day.toString(), (String) s.getSelectedItem());
                    refresh.run();
                } catch (DateTimeParseException ex) { Ui.error(p, "Use date format yyyy-MM-dd"); }
                catch (SlotUnavailableException | IllegalArgumentException ex) { Ui.error(p, ex.getMessage()); }
                catch (Exception ex) { Ui.error(p, "Database error: " + ex.getMessage()); }
            });
            cancel.addActionListener(e -> {
                if (modelRow(t) < 0) { Ui.error(p, "Select an appointment first"); return; }
                if (!Ui.confirm(p, "Cancel this appointment? This cannot be undone.")) return;
                try { dao.cancel((Integer) cell(t, 0), mode.equals("PATIENT") ? u.getId() : 0); refresh.run(); }
                catch (Exception ex) { Ui.error(p, ex.getMessage()); }
            });
            p.add(toolbar(resched, cancel), BorderLayout.SOUTH);
        }
        return p;
    }

    // ---------------------------------------------------------------- walk-in patients
    /** Dialog used by the receptionist to register a walk-in patient. Returns the new patient, or null if cancelled or invalid. */
    static User registerWalkIn(Component parent) {
        JTextField name = new JTextField(14);
        JSpinner age = new JSpinner(new SpinnerNumberModel(30, 1, 120, 1));
        JComboBox<String> gender = new JComboBox<>(Patient.GENDERS);
        JPanel f = Ui.form(new Object[][]{{"Full name", name}, {"Age", age}, {"Gender", gender}});
        if (JOptionPane.showConfirmDialog(parent, new Object[]{"Walk-in patient (no login is created).", f},
                "Register walk-in patient", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return null;
        try {
            User u = new UserDAO().addWalkInPatient(name.getText(), (Integer) age.getValue(), (String) gender.getSelectedItem());
            Ui.info(parent, "Walk-in patient registered: " + u);
            return u;
        } catch (AuthenticationException ex) { Ui.error(parent, ex.getMessage()); }
        catch (Exception ex) { Ui.error(parent, "Database error: " + ex.getMessage()); }
        return null;
    }

    /** Fills a patient dropdown and re-reads the list every time it is opened, so new walk-ins and new sign-ups always appear. */
    static void patientPicker(JComboBox<User> box) {
        Runnable reload = () -> {
            try {
                List<User> now = new UserDAO().listByRole("PATIENT");
                boolean same = now.size() == box.getItemCount();
                for (int i = 0; same && i < now.size(); i++) same = now.get(i).getId() == box.getItemAt(i).getId();
                if (same) return;
                User keep = (User) box.getSelectedItem();
                box.removeAllItems();
                for (User x : now) box.addItem(x);
                if (keep != null) for (int i = 0; i < box.getItemCount(); i++)
                    if (box.getItemAt(i).getId() == keep.getId()) box.setSelectedIndex(i);
            } catch (Exception e) { System.err.println(e.getMessage()); }
        };
        reload.run();
        box.addPopupMenuListener(new PopupMenuListener() {
            public void popupMenuWillBecomeVisible(PopupMenuEvent e) { reload.run(); }
            public void popupMenuWillBecomeInvisible(PopupMenuEvent e) {}
            public void popupMenuCanceled(PopupMenuEvent e) {}
        });
    }

    /** Adds a just-registered patient to a dropdown and selects them. */
    static void addAndSelect(JComboBox<User> box, User u) {
        for (int i = 0; i < box.getItemCount(); i++) if (box.getItemAt(i).getId() == u.getId()) { box.setSelectedIndex(i); return; }
        box.addItem(u); box.setSelectedItem(u);
    }

    // ---------------------------------------------------------------- booking
    /** Booking form with slot grid; booked slots are disabled. fixedPatient != null hides the patient picker. */
    static JPanel booking(User booker, User fixedPatient, Runnable afterBook) {
        UserDAO users = new UserDAO();
        AppointmentDAO dao = new AppointmentDAO();
        JComboBox<User> doctor = new JComboBox<>(), patient = new JComboBox<>();
        try {
            for (User d : users.listByRole("DOCTOR")) doctor.addItem(d);
        } catch (Exception e) { Ui.error(null, e.getMessage()); }
        if (fixedPatient == null) patientPicker(patient);
        JTextField date = new JTextField(LocalDate.now().plusDays(1).toString(), 10);
        JComboBox<String> type = new JComboBox<>(new String[]{"Consultation", "Follow-up", "Chemotherapy consultation"});
        String[] chosen = {null};
        JPanel grid = new JPanel(new GridLayout(2, 4, 8, 8)); grid.setOpaque(false);
        ButtonGroup bg = new ButtonGroup();
        List<JToggleButton> btns = new ArrayList<>();
        for (String sl : Ui.SLOTS) {
            JToggleButton b = new JToggleButton(sl);
            b.addActionListener(e -> chosen[0] = sl);
            bg.add(b); btns.add(b); grid.add(b);
        }
        Runnable slots = () -> {
            chosen[0] = null; bg.clearSelection();
            User d = (User) doctor.getSelectedItem();
            Set<String> taken = new java.util.HashSet<>();
            boolean ok = true;
            try { LocalDate.parse(date.getText().trim()); if (d != null) taken = dao.bookedSlots(d.getId(), date.getText().trim()); }
            catch (Exception ex) { ok = false; }
            for (int i = 0; i < btns.size(); i++) {
                boolean free = ok && !taken.contains(Ui.SLOTS[i]);
                btns.get(i).setEnabled(free);
                btns.get(i).setToolTipText(free ? "Available" : (ok ? "Already booked" : "Enter a valid date"));
            }
        };
        doctor.addActionListener(e -> slots.run());
        date.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { slots.run(); }
            public void removeUpdate(DocumentEvent e) { slots.run(); }
            public void changedUpdate(DocumentEvent e) { slots.run(); }
        });
        slots.run();

        JButton go = Ui.button("Confirm booking");
        JLabel noPatients = new JLabel("No patients yet. Click 'Register walk-in patient' to add one.");
        noPatients.setForeground(Ui.URGENT);
        boolean none = fixedPatient == null && patient.getItemCount() == 0;
        go.setEnabled(!none);
        JButton walkIn = Ui.secondary("Register walk-in patient");
        walkIn.addActionListener(e -> {
            User nu = registerWalkIn(walkIn);
            if (nu == null) return;
            addAndSelect(patient, nu);
            noPatients.setVisible(false); go.setEnabled(true);
            afterBook.run();
        });
        JPanel patientRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0)); patientRow.setOpaque(false);
        patientRow.add(patient); patientRow.add(walkIn);
        List<Object[]> rows = new ArrayList<>();
        rows.add(new Object[]{"Doctor", doctor});
        if (fixedPatient == null) { rows.add(new Object[]{"Patient (name, age, gender)", patientRow}); if (none) rows.add(new Object[]{"", noPatients}); }
        rows.add(new Object[]{"Appointment type", type});
        rows.add(new Object[]{"Date (yyyy-MM-dd)", date});
        JPanel f = Ui.form(rows.toArray(new Object[0][]));
        go.addActionListener(e -> {
            try {
                User d = (User) doctor.getSelectedItem();
                User pt = fixedPatient != null ? fixedPatient : (User) patient.getSelectedItem();
                if (d == null || pt == null) throw new IllegalArgumentException("Choose a doctor and patient");
                LocalDate day = LocalDate.parse(date.getText().trim());
                if (day.isBefore(LocalDate.now())) throw new IllegalArgumentException("Date cannot be in the past");
                if (chosen[0] == null) throw new IllegalArgumentException("Pick an available time slot");
                dao.book(d.getId(), pt.getId(), day.toString(), chosen[0],
                        booker.getRole() + ":" + booker.getFullName(), (String) type.getSelectedItem());
                Ui.info(f, "Appointment confirmed: " + d + ", " + day + " " + chosen[0]);
                slots.run(); afterBook.run();
            } catch (SlotUnavailableException ex) { Ui.error(f, ex.getMessage()); slots.run(); }
            catch (DateTimeParseException ex) { Ui.error(f, "Use date format yyyy-MM-dd"); }
            catch (IllegalArgumentException ex) { Ui.error(f, ex.getMessage()); }
            catch (Exception ex) { Ui.error(f, "Database error: " + ex.getMessage()); }
        });
        JPanel body = new JPanel(new BorderLayout(0, 10)); body.setOpaque(false);
        body.add(f, BorderLayout.NORTH);
        JPanel mid = new JPanel(new BorderLayout(0, 4)); mid.setOpaque(false);
        mid.add(new JLabel("Time slots (greyed-out slots are already booked)"), BorderLayout.NORTH);
        mid.add(grid, BorderLayout.CENTER);
        body.add(mid, BorderLayout.CENTER);
        body.add(toolbar(go), BorderLayout.SOUTH);
        JPanel wrap = new JPanel(new BorderLayout()); wrap.setOpaque(false);
        JPanel card = Ui.card("Book an appointment", body);
        card.setMaximumSize(new Dimension(640, 420));
        wrap.add(card, BorderLayout.NORTH);
        return wrap;
    }

    // ---------------------------------------------------------------- doctors & patients
    static JPanel doctors(Consumer<Runnable> reg) {
        DoctorDAO dao = new DoctorDAO();
        AppointmentDAO appts = new AppointmentDAO();
        DefaultListModel<Object[]> model = new DefaultListModel<>();
        JList<Object[]> list = new JList<>(model);
        list.setFixedCellHeight(52);
        list.setSelectionBackground(Ui.TEAL_LIGHT);
        list.setCellRenderer((l, v, i, sel, foc) -> {
            JPanel row = new JPanel(new BorderLayout(10, 0));
            row.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
            row.setBackground(sel ? Ui.TEAL_LIGHT : Ui.CARD);
            row.add(avatar((String) v[1], 36), BorderLayout.WEST);
            JLabel t = new JLabel("<html><b>" + v[1] + "</b><br><small>" + v[2] + "</small></html>");
            row.add(t, BorderLayout.CENTER);
            return row;
        });
        JPanel detail = new JPanel(new BorderLayout(14, 0));
        detail.setBackground(Ui.CARD);
        detail.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        Runnable show = () -> {
            detail.removeAll();
            Object[] d = list.getSelectedValue();
            if (d == null) { detail.add(new JLabel("Select a doctor to see the profile"), BorderLayout.CENTER); }
            else {
                StringBuilder avail = new StringBuilder();
                try {
                    for (int k = 0; k < 3; k++) {
                        LocalDate day = LocalDate.now().plusDays(k);
                        Set<String> taken = appts.bookedSlots((Integer) d[0], day.toString());
                        avail.append("<br>").append(k == 0 ? "Today" : k == 1 ? "Tomorrow" : day.toString()).append(": ")
                             .append(Ui.SLOTS.length - taken.size()).append(" of ").append(Ui.SLOTS.length).append(" slots free");
                    }
                } catch (Exception e) { avail.append("<br>Availability unavailable"); }
                JLabel info = new JLabel("<html><div style='width:360px'><span style='font-size:18px'><b>" + d[1] + "</b></span><br>"
                    + "<span style='color:#0F766E'><b>" + d[2] + "</b></span><br><br>"
                    + "<b>Department:</b> " + d[3] + "<br><b>About:</b> " + (String.valueOf(d[4]).isBlank() ? "-" : d[4]) + "<br><br>"
                    + "<b>Availability (9:00 - 17:00)</b>" + avail + "<br><br>"
                    + "<i>Demonstration profile. Specialty and bio are sample text, not a real professional's credentials.</i></div></html>");
                detail.add(avatar((String) d[1], 84), BorderLayout.WEST);
                detail.add(info, BorderLayout.CENTER);
            }
            detail.revalidate(); detail.repaint();
        };
        list.addListSelectionListener(e -> { if (!e.getValueIsAdjusting()) show.run(); });
        reg.accept(() -> {
            try {
                Object[] keep = list.getSelectedValue();
                int keepId = keep == null ? -1 : (Integer) keep[0];
                model.clear();
                int sel = 0, i = 0;
                for (Object[] d : dao.directory()) { model.addElement(d); if ((Integer) d[0] == keepId) sel = i; i++; }
                if (!model.isEmpty()) list.setSelectedIndex(sel);
                show.run();
            } catch (Exception e) { System.err.println(e.getMessage()); }
        });
        JScrollPane sp = new JScrollPane(list);
        sp.setBorder(BorderFactory.createLineBorder(Ui.BORDER)); sp.setPreferredSize(new Dimension(280, 100));
        JPanel body = new JPanel(new BorderLayout(12, 0)); body.setOpaque(false);
        body.add(sp, BorderLayout.WEST);
        JPanel right = new JPanel(new BorderLayout()); right.setBorder(BorderFactory.createLineBorder(Ui.BORDER));
        right.add(detail, BorderLayout.NORTH); right.setBackground(Ui.CARD);
        body.add(right, BorderLayout.CENTER);
        return page(null, body, null);
    }

    /** Round avatar with the doctor's initial(s). */
    static JComponent avatar(String fullName, int size) {
        String n = fullName.replace("Dr. ", "").trim();
        String ini = n.isEmpty() ? "?" : n.substring(0, 1).toUpperCase();
        JComponent c = new JComponent() {
            @Override protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(Ui.TEAL); g.fillOval(0, 0, size, size);
                g.setColor(Color.WHITE); g.setFont(Ui.BASE.deriveFont(Font.BOLD, size * 0.45f));
                FontMetrics fm = g.getFontMetrics();
                g.drawString(ini, (size - fm.stringWidth(ini)) / 2, (size + fm.getAscent() - fm.getDescent()) / 2);
                g.dispose();
            }
        };
        c.setPreferredSize(new Dimension(size, size));
        JPanel holder = new JPanel(new BorderLayout()); holder.setOpaque(false);
        holder.add(c, BorderLayout.NORTH);
        holder.setPreferredSize(new Dimension(size, size));
        return holder;
    }

    static JPanel patients(boolean canRegister, Consumer<Runnable> reg) {
        UserDAO dao = new UserDAO();
        JTable t = Ui.table("Patient ID", "Name", "Age", "Gender", "Username", "Upcoming appts", "Bills");
        Runnable refresh = () -> { try { Ui.fill(t, dao.patientRegistry()); } catch (Exception e) { System.err.println(e.getMessage()); } };
        reg.accept(refresh);
        JButton walkIn = Ui.secondary("Register walk-in patient");
        walkIn.addActionListener(e -> { if (registerWalkIn(walkIn) != null) refresh.run(); });
        JPanel bar = canRegister ? toolbar(new JLabel("Search by name or ID"), searchBox(t, "Name or patient ID"), walkIn)
                                 : toolbar(new JLabel("Search by name or ID"), searchBox(t, "Name or patient ID"));
        return page(bar, scroll(t),
                Ui.note("Clinical notes are not shown here. This registry lists administrative details only."));
    }

    // ---------------------------------------------------------------- hair donations (staff)
    static JPanel donations(boolean canRegister, Consumer<Runnable> reg) {
        DonationDAO dao = new DonationDAO();
        JTable t = Ui.table("ID", "Reference", "Donor", "Length (in)", "Hair type", "Hairstyle", "Colour", "Verification", "Date");
        Runnable refresh = () -> { try { Ui.fill(t, dao.donations()); } catch (Exception e) { System.err.println(e.getMessage()); } };
        reg.accept(refresh);
        JPanel p = page(toolbar(new JLabel("Search"), searchBox(t, "Reference, donor, type, status")), scroll(t), null);

        JButton accept = Ui.button("Accept"), reject = Ui.secondary("Reject..."), pending = Ui.secondary("Mark pending");
        reject.setForeground(Ui.URGENT);
        accept.addActionListener(e -> setStatus(p, t, dao, "ACCEPTED", null, refresh));
        pending.addActionListener(e -> setStatus(p, t, dao, "PENDING", null, refresh));
        reject.addActionListener(e -> {
            if (modelRow(t) < 0) { Ui.error(p, "Select a donation first"); return; }
            String reason = JOptionPane.showInputDialog(p, "Reason for rejection:", "Reject donation", JOptionPane.PLAIN_MESSAGE);
            if (reason == null) return;
            setStatus(p, t, dao, "REJECTED", reason, refresh);
        });
        JPanel bar = toolbar(accept, reject, pending);
        if (canRegister) {
            JButton walk = Ui.button("New donation (walk-in donor)");
            walk.addActionListener(e -> new PublicPortalFrame().setVisible(true));
            bar.add(walk);
        }
        p.add(bar, BorderLayout.SOUTH);
        return p;
    }

    private static void setStatus(JComponent p, JTable t, DonationDAO dao, String st, String reason, Runnable refresh) {
        if (modelRow(t) < 0) { Ui.error(p, "Select a donation first"); return; }
        try { String msg = dao.setVerification((Integer) cell(t, 0), st, reason); refresh.run();
              if (!msg.isEmpty()) Ui.info(p, "Status updated. Donor notified (simulated SMS, saved in notifications.log):\n" + msg); }
        catch (IllegalArgumentException ex) { Ui.error(p, ex.getMessage()); }
        catch (Exception ex) { Ui.error(p, "Database error: " + ex.getMessage()); }
    }

    // ---------------------------------------------------------------- wig requests
    /** Patient mode: request form (phone + dropdown preferences). Staff mode: approve/reject + find matching donations. */
    static JPanel wigs(int patientId, String patientLabel, boolean staff, Consumer<Runnable> reg) {
        DonationDAO dao = new DonationDAO();
        JTable t = Ui.table("ID", "Reference", "Patient", "Phone", "Wig length (in)", "Hair type", "Hairstyle", "Colour", "Status", "Date");
        Runnable refresh = () -> { try { Ui.fill(t, dao.wigRequests(staff ? 0 : patientId)); } catch (Exception e) { System.err.println(e.getMessage()); } };
        reg.accept(refresh);
        JPanel p = page(null, scroll(t), null);
        if (!staff) {
            JLabel who = new JLabel(patientLabel); who.setFont(Ui.BASE.deriveFont(Font.BOLD));
            JTextField phone = new JTextField(12);
            JPanel phoneRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0)); phoneRow.setOpaque(false);
            JLabel cc = new JLabel("+91"); cc.setFont(Ui.BASE.deriveFont(Font.BOLD)); phoneRow.add(cc); phoneRow.add(phone);
            String[] lens = new String[]{"Select", "8", "10", "12", "14", "16", "18", "20", "22", "24"};
            JComboBox<String> len = new JComboBox<>(lens);
            JComboBox<String> type = choice(DonationDAO.HAIR_TYPES), style = choice(DonationDAO.HAIR_STYLES), colour = choice(DonationDAO.COLOURS);
            JTextField notes = new JTextField(22);
            JCheckBox consent = new JCheckBox("I agree to the privacy notice (only these details are shared with the wig programme)");
            consent.setOpaque(false);
            JButton b = Ui.button("Submit wig request");
            b.addActionListener(e -> {
                if (!consent.isSelected()) { Ui.error(p, "Please tick the privacy notice first"); return; }
                if (!phone.getText().trim().matches("^[6-9]\\d{9}$")) { Ui.error(p, "Phone: 10 digits starting with 6, 7, 8 or 9 (after +91)"); return; }
                if (len.getSelectedIndex() == 0 || type.getSelectedIndex() == 0 || style.getSelectedIndex() == 0 || colour.getSelectedIndex() == 0) {
                    Ui.error(p, "Please choose wig length, hair type, hairstyle and colour"); return; }
                try {
                    String ref = dao.requestWig(patientId, "+91" + phone.getText().trim(), Integer.parseInt((String) len.getSelectedItem()),
                            (String) type.getSelectedItem(), (String) style.getSelectedItem(), (String) colour.getSelectedItem(), notes.getText().trim());
                    notes.setText(""); consent.setSelected(false);
                    Ui.info(p, "Request submitted (status: PENDING). Tracking reference: " + ref); refresh.run();
                } catch (curix.exceptions.InvalidDonationException ex) { Ui.error(p, ex.getMessage()); }
                catch (Exception ex) { Ui.error(p, "Database error: " + ex.getMessage()); }
            });
            JPanel form = Ui.form(new Object[][]{{"Patient (your account)", who}, {"Phone number", phoneRow},
                {"Wig length wanted (inches)", len}, {"Hair type", type}, {"Hairstyle", style}, {"Hair colour", colour},
                {"Notes (optional)", notes}, {"", consent}});
            JPanel top = new JPanel(new BorderLayout()); top.setOpaque(false);
            top.add(form, BorderLayout.CENTER); top.add(toolbar(b), BorderLayout.SOUTH);
            p.add(Ui.card("Request a wig", top), BorderLayout.NORTH);
        } else {
            JButton approve = Ui.button("Approve"), reject = Ui.secondary("Reject"), done = Ui.secondary("Mark fulfilled"),
                    pend = Ui.secondary("Mark pending"), match = Ui.secondary("Find matching donations");
            reject.setForeground(Ui.URGENT);
            java.util.function.Consumer<String> set = st -> {
                if (modelRow(t) < 0) { Ui.error(p, "Select a request first"); return; }
                try { String msg = dao.setWigStatus((Integer) cell(t, 0), st); refresh.run();
                      if (!msg.isEmpty()) Ui.info(p, "Status updated. Patient notified (simulated SMS, saved in notifications.log):\n" + msg); }
                catch (Exception ex) { Ui.error(p, "Database error: " + ex.getMessage()); }
            };
            approve.addActionListener(e -> set.accept("APPROVED"));
            reject.addActionListener(e -> { if (Ui.confirm(p, "Reject this wig request?")) set.accept("REJECTED"); });
            done.addActionListener(e -> set.accept("FULFILLED"));
            pend.addActionListener(e -> set.accept("PENDING"));
            match.addActionListener(e -> {
                if (modelRow(t) < 0) { Ui.error(p, "Select a request first"); return; }
                try {
                    List<Object[]> m = dao.matchesFor((Integer) cell(t, 0));
                    JTable mt = Ui.table("Donation", "Donor", "Length (in)", "Hair type", "Hairstyle", "Colour", "Match");
                    Ui.fill(mt, m);
                    JScrollPane sp = new JScrollPane(mt); sp.setPreferredSize(new Dimension(760, 240));
                    String head = "Wanted: " + cell(t, 4) + " in, " + cell(t, 5) + ", " + cell(t, 6) + ", " + cell(t, 7)
                            + (m.isEmpty() ? "\nNo accepted donation matches yet (needs same hair type and at least that length)." : "");
                    JOptionPane.showMessageDialog(p, new Object[]{head, sp}, "Matching donations", JOptionPane.PLAIN_MESSAGE);
                } catch (Exception ex) { Ui.error(p, "Database error: " + ex.getMessage()); }
            });
            p.add(toolbar(match, approve, reject, done, pend), BorderLayout.SOUTH);
        }
        return p;
    }

    private static JComboBox<String> choice(String[] items) {
        JComboBox<String> c = new JComboBox<>(); c.addItem("Select");
        for (String i : items) c.addItem(i);
        return c;
    }

    // ---------------------------------------------------------------- user admin
    static JPanel userAdmin(Consumer<Runnable> reg) {
        UserDAO dao = new UserDAO();
        JTable t = Ui.table("ID", "Username", "Name", "Role");
        Runnable refresh = () -> {
            try {
                List<Object[]> rows = new ArrayList<>();
                for (User x : dao.listAll()) rows.add(new Object[]{x.getId(), x.getUsername(), x.getFullName(), x.getRole()});
                Ui.fill(t, rows);
            } catch (Exception e) { System.err.println(e.getMessage()); }
        };
        reg.accept(refresh);
        JTextField un = new JTextField(8), nm = new JTextField(12);
        JPasswordField pw = new JPasswordField(8);
        JComboBox<String> role = new JComboBox<>(new String[]{"DOCTOR", "RECEPTIONIST", "PATIENT", "ADMIN"});
        JButton add = Ui.button("Add user");
        JPanel p = page(toolbar(new JLabel("Username"), un, new JLabel("Password"), pw, new JLabel("Name"), nm, role, add),
                scroll(t), Ui.note("Demo passwords in the README are for classroom use only, never for production."));
        add.addActionListener(e -> {
            try { dao.add(un.getText(), new String(pw.getPassword()), nm.getText(), (String) role.getSelectedItem());
                  un.setText(""); nm.setText(""); pw.setText(""); refresh.run(); }
            catch (AuthenticationException ex) { Ui.error(p, ex.getMessage()); }
            catch (Exception ex) { Ui.error(p, "Database error: " + ex.getMessage()); }
        });
        return p;
    }
}
