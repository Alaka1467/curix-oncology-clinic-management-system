package curix.ui;

import curix.model.User;
import java.awt.*;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.*;
import javax.swing.border.*;

/** App shell: left sidebar navigation, top bar with role badge + logout, 5-second live refresh. */
public abstract class DashboardFrame extends JFrame {
    protected final User current;
    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final JPanel sidebar = new JPanel();
    private final JLabel crumb = new JLabel();
    private final Map<String, JButton> navButtons = new LinkedHashMap<>();
    private final List<Runnable> refreshers = new ArrayList<>();
    private boolean sidebarOpen = true;

    protected DashboardFrame(User u) {
        super("CURIX - " + u.getRole() + ": " + u.getFullName());
        this.current = u;
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1120, 700); setMinimumSize(new Dimension(800, 520)); setLocationRelativeTo(null);
        getContentPane().setBackground(Ui.BG);

        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBackground(Ui.NAVY);
        sidebar.setBorder(new EmptyBorder(14, 10, 14, 10));
        JLabel brand = new JLabel("CURIX");
        brand.setFont(Ui.BASE.deriveFont(Font.BOLD, 22f)); brand.setForeground(Color.WHITE);
        brand.setAlignmentX(LEFT_ALIGNMENT);
        JLabel sub = new JLabel("Oncology Clinic");
        sub.setForeground(new Color(0x9FB4C8)); sub.setAlignmentX(LEFT_ALIGNMENT);
        sidebar.add(brand); sidebar.add(sub); sidebar.add(Box.createVerticalStrut(18));
        sidebar.setPreferredSize(new Dimension(210, 0));

        JPanel top = new JPanel(new BorderLayout());
        top.setBackground(Ui.CARD);
        top.setBorder(new CompoundBorder(new MatteBorder(0, 0, 1, 0, Ui.BORDER), new EmptyBorder(8, 12, 8, 12)));
        JButton burger = Ui.secondary("\u2630");
        burger.setToolTipText("Collapse / expand menu");
        burger.addActionListener(e -> { sidebarOpen = !sidebarOpen; sidebar.setVisible(sidebarOpen); revalidate(); });
        crumb.setFont(Ui.BASE.deriveFont(Font.BOLD, 15f)); crumb.setForeground(Ui.NAVY);
        crumb.setBorder(new EmptyBorder(0, 12, 0, 0));
        JLabel badge = new JLabel(" " + u.getRole() + " ");
        badge.setOpaque(true); badge.setBackground(Ui.TEAL_LIGHT); badge.setForeground(Ui.TEAL);
        badge.setFont(Ui.BASE.deriveFont(Font.BOLD, 11f));
        JLabel who = new JLabel("  " + u.getFullName() + "  ");
        JButton out = Ui.secondary("Log out");
        out.addActionListener(e -> { dispose(); new LoginFrame().setVisible(true); });
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0)); right.setOpaque(false);
        right.add(badge); right.add(who); right.add(out);
        JPanel left = new JPanel(new BorderLayout()); left.setOpaque(false);
        left.add(burger, BorderLayout.WEST); left.add(crumb, BorderLayout.CENTER);
        top.add(left, BorderLayout.CENTER); top.add(right, BorderLayout.EAST);

        content.setBackground(Ui.BG);
        add(sidebar, BorderLayout.WEST);
        JPanel main = new JPanel(new BorderLayout()); main.setOpaque(false);
        main.add(top, BorderLayout.NORTH); main.add(content, BorderLayout.CENTER);
        add(main, BorderLayout.CENTER);

        new Timer(5000, e -> refreshAll()).start();
    }

    /** Adds a sidebar item + page. Only pages the role is given are ever created (role isolation). */
    protected void addPage(String title, JComponent page) {
        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setBackground(Ui.BG); wrap.setBorder(new EmptyBorder(14, 16, 14, 16));
        wrap.add(page, BorderLayout.CENTER);
        content.add(wrap, title);
        JButton b = new JButton(title);
        b.setAlignmentX(LEFT_ALIGNMENT); b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        b.setHorizontalAlignment(SwingConstants.LEFT);
        b.setForeground(Color.WHITE); b.setBackground(Ui.NAVY); b.setOpaque(true);
        b.setBorderPainted(false); b.setFocusPainted(false);
        b.setBorder(new EmptyBorder(6, 10, 6, 10));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.addActionListener(e -> show(title));
        navButtons.put(title, b);
        sidebar.add(b); sidebar.add(Box.createVerticalStrut(2));
        if (navButtons.size() == 1) show(title);
    }

    protected void show(String title) {
        cards.show(content, title);
        crumb.setText("CURIX  \u203A  " + title);
        navButtons.forEach((k, b) -> b.setBackground(k.equals(title) ? Ui.TEAL : Ui.NAVY));
        refreshAll();
    }

    protected void live(Runnable r) { refreshers.add(r); r.run(); }
    protected void refreshAll() { for (Runnable r : refreshers) r.run(); }
}
