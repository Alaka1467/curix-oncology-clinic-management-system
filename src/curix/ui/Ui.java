package curix.ui;

import java.awt.*;
import java.util.List;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;

/** Shared Swing helpers and the light healthcare theme. */
final class Ui {
    static final Color TEAL = new Color(0x0F766E);
    static final Color TEAL_LIGHT = new Color(0xCCFBF1);
    static final Color NAVY = new Color(0x12304F);
    static final Color BG = new Color(0xF3F6F9);
    static final Color CARD = Color.WHITE;
    static final Color BORDER = new Color(0xD9E2EA);
    static final Color TEXT = new Color(0x1E293B);
    static final Color MUTED = new Color(0x64748B);
    static final Color OK = new Color(0x15803D);
    static final Color WARN = new Color(0xB45309);
    static final Color URGENT = new Color(0xB91C1C);
    static final String[] SLOTS = {"09:00","10:00","11:00","12:00","14:00","15:00","16:00","17:00"};
    static final Font BASE = new Font("SansSerif", Font.PLAIN, 13);

    private Ui() {}

    static void installTheme() {
        try { UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName()); } catch (Exception ignored) {}
        UIManager.put("Panel.background", BG);
        UIManager.put("OptionPane.background", BG);
        UIManager.put("TabbedPane.selected", CARD);
        UIManager.put("Label.foreground", TEXT);
        UIManager.put("Label.font", BASE);
        UIManager.put("Button.font", BASE.deriveFont(Font.BOLD));
        UIManager.put("TextField.font", BASE);
        UIManager.put("ComboBox.font", BASE);
        UIManager.put("Table.font", BASE);
        UIManager.put("TableHeader.font", BASE.deriveFont(Font.BOLD));
        UIManager.put("Table.selectionBackground", TEAL_LIGHT);
        UIManager.put("Table.selectionForeground", TEXT);
    }

    static JTable table(String... cols) {
        DefaultTableModel m = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable t = new JTable(m);
        t.setRowHeight(28);
        t.setShowVerticalLines(false);
        t.setGridColor(BORDER);
        t.setAutoCreateRowSorter(true);          // click header to sort
        t.setFillsViewportHeight(true);
        JTableHeader h = t.getTableHeader();
        h.setBackground(NAVY); h.setForeground(Color.WHITE);
        h.setPreferredSize(new Dimension(100, 30));
        h.setReorderingAllowed(false);
        t.setDefaultRenderer(Object.class, new StatusRenderer());
        return t;
    }

    /** Zebra rows + coloured status words (LOW, EXPIRED, PENDING, APPROVED ...). */
    private static class StatusRenderer extends DefaultTableCellRenderer {
        @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foc, int r, int c) {
            JLabel l = (JLabel) super.getTableCellRendererComponent(t, v, sel, foc, r, c);
            l.setBorder(new EmptyBorder(0, 8, 0, 8));
            if (!sel) { l.setBackground(r % 2 == 0 ? CARD : new Color(0xF8FAFC)); l.setForeground(TEXT); }
            String s = v == null ? "" : v.toString();
            if (!sel) {
                if (s.equals("OUT OF STOCK") || s.startsWith("EXPIRED") || s.equals("REJECTED") || s.equals("CANCELLED")) l.setForeground(URGENT);
                else if (s.equals("LOW") || s.startsWith("EXPIRING") || s.equals("PENDING")) l.setForeground(WARN);
                else if (s.equals("OK") || s.equals("APPROVED") || s.equals("FULFILLED") || s.equals("ACCEPTED") || s.equals("PAID")) l.setForeground(OK);
            }
            return l;
        }
    }

    static void fill(JTable t, List<Object[]> rows) {
        DefaultTableModel m = (DefaultTableModel) t.getModel();
        int sel = t.getSelectedRow();
        m.setRowCount(0);
        for (Object[] r : rows) m.addRow(r);
        if (sel >= 0 && sel < m.getRowCount()) t.setRowSelectionInterval(sel, sel);
    }

    static JPanel form(Object[][] labelsAndFields) {
        JPanel p = new JPanel(new GridBagLayout());
        p.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(5, 6, 5, 6);
        g.anchor = GridBagConstraints.WEST;
        int row = 0;
        for (Object[] lf : labelsAndFields) {
            g.gridx = 0; g.gridy = row; g.fill = GridBagConstraints.NONE; g.weightx = 0;
            JLabel lab = new JLabel((String) lf[0]);
            lab.setForeground(MUTED);
            p.add(lab, g);
            g.gridx = 1; g.fill = GridBagConstraints.HORIZONTAL; g.weightx = 1;
            p.add((Component) lf[1], g);
            row++;
        }
        return p;
    }

    static JButton button(String text) {
        JButton b = new JButton(text);
        b.setBackground(TEAL); b.setForeground(Color.WHITE);
        b.setFocusPainted(false); b.setOpaque(true); b.setBorderPainted(false);
        b.setBorder(new EmptyBorder(8, 16, 8, 16));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    static JButton secondary(String text) {
        JButton b = new JButton(text);
        b.setBackground(CARD); b.setForeground(NAVY);
        b.setFocusPainted(false); b.setOpaque(true);
        b.setBorder(new CompoundBorder(new LineBorder(BORDER), new EmptyBorder(7, 14, 7, 14)));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    /** White rounded-looking card with a title. */
    static JPanel card(String title, JComponent body) {
        JPanel p = new JPanel(new BorderLayout(0, 8));
        p.setBackground(CARD);
        p.setBorder(new CompoundBorder(new LineBorder(BORDER), new EmptyBorder(12, 14, 12, 14)));
        JLabel l = new JLabel(title);
        l.setFont(BASE.deriveFont(Font.BOLD, 14f)); l.setForeground(NAVY);
        p.add(l, BorderLayout.NORTH); p.add(body, BorderLayout.CENTER);
        return p;
    }

    /** Stat tile for the overview dashboard. */
    static JPanel stat(String label, String value, Color accent) {
        JPanel p = new JPanel(new GridLayout(2, 1));
        p.setBackground(CARD);
        p.setBorder(new CompoundBorder(new MatteBorder(0, 4, 0, 0, accent),
                new CompoundBorder(new LineBorder(BORDER), new EmptyBorder(10, 12, 10, 12))));
        JLabel v = new JLabel(value); v.setFont(BASE.deriveFont(Font.BOLD, 24f)); v.setForeground(NAVY);
        JLabel l = new JLabel(label); l.setForeground(MUTED);
        p.add(v); p.add(l);
        return p;
    }

    static JLabel note(String text) {
        JLabel l = new JLabel("<html><small>" + text + "</small></html>");
        l.setForeground(MUTED);
        return l;
    }

    static boolean confirm(Component c, String msg) {
        return JOptionPane.showConfirmDialog(c, msg, "CURIX", JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE) == JOptionPane.YES_OPTION;
    }
    static void error(Component c, String msg) {
        JOptionPane.showMessageDialog(c, msg, "CURIX", JOptionPane.ERROR_MESSAGE);
    }
    static void info(Component c, String msg) {
        JOptionPane.showMessageDialog(c, msg, "CURIX", JOptionPane.INFORMATION_MESSAGE);
    }
}
