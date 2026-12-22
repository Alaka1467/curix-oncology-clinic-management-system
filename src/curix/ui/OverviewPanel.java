package curix.ui;

import curix.db.StatsDAO;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.Locale;
import java.util.function.Consumer;
import javax.swing.*;

/** Overview dashboard. All figures are live database counts; nothing here is invented. */
final class OverviewPanel {
    private OverviewPanel() {}

    static JPanel create(String role, Consumer<Runnable> reg) {
        StatsDAO s = new StatsDAO();
        JPanel tiles = new JPanel(new GridLayout(0, 4, 10, 10)); tiles.setOpaque(false);
        JPanel chartHolder = new JPanel(new BorderLayout()); chartHolder.setOpaque(false);
        Runnable refresh = () -> {
            try {
                tiles.removeAll();
                LocalDate today = LocalDate.now();
                tiles.add(Ui.stat("Appointments today", String.valueOf(s.appointmentsOn(today)), Ui.TEAL));
                tiles.add(Ui.stat("Open slots today", String.valueOf(Math.max(0, s.freeSlotsOn(today))), Ui.TEAL));
                tiles.add(Ui.stat("Registered patients", String.valueOf(s.patients()), Ui.NAVY));
                tiles.add(Ui.stat("Doctors", String.valueOf(s.doctors()), Ui.NAVY));
                if (!role.equals("DOCTOR")) {
                    tiles.add(Ui.stat("Low-stock medicines", String.valueOf(s.lowStock()), Ui.WARN));
                    tiles.add(Ui.stat("Invoices issued", String.valueOf(s.bills()), Ui.OK));
                    tiles.add(Ui.stat("Donations to verify", String.valueOf(s.pendingDonations()), Ui.WARN));
                    tiles.add(Ui.stat("Wig requests pending", String.valueOf(s.pendingWigs()), Ui.WARN));
                }
                String[] labels = new String[7]; int[] vals = new int[7];
                for (int i = 0; i < 7; i++) {
                    LocalDate d = today.plusDays(i);
                    labels[i] = d.getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.ENGLISH);
                    vals[i] = s.appointmentsOn(d);
                }
                chartHolder.removeAll();
                chartHolder.add(Ui.card("Appointments - next 7 days", Charts.bars(labels, vals, Ui.TEAL)));
                tiles.revalidate(); tiles.repaint(); chartHolder.revalidate(); chartHolder.repaint();
            } catch (Exception e) { System.err.println("Overview refresh failed: " + e.getMessage()); }
        };
        reg.accept(refresh);
        JPanel p = new JPanel(new BorderLayout(0, 12)); p.setOpaque(false);
        p.add(tiles, BorderLayout.NORTH); p.add(chartHolder, BorderLayout.CENTER);
        return p;
    }
}
