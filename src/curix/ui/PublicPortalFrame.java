package curix.ui;

import curix.db.DonationDAO;
import curix.exceptions.InvalidDonationException;
import java.awt.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/** Public hair-donation portal: dropdowns + ticks with a live "can I donate?" check. No staff login needed. */
public class PublicPortalFrame extends JFrame {
    private final DonationDAO dao = new DonationDAO();
    private final CardLayout steps = new CardLayout();
    private final JPanel stepPanel = new JPanel(steps);
    private final JLabel progress = new JLabel();

    private final JTextField name = new JTextField(20), email = new JTextField(20), phone = new JTextField(12);
    private final JComboBox<String> length = new JComboBox<>();
    private final JComboBox<String> hairType = pick(DonationDAO.HAIR_TYPES);
    private final JComboBox<String> hairStyle = pick(DonationDAO.HAIR_STYLES);
    private final JComboBox<String> colour = pick(DonationDAO.COLOURS);
    private final JComboBox<String> cleanDry = yesNo(), gel = yesNo(), coloured = yesNo(), treated = yesNo();
    private final JCheckBox tied = new JCheckBox("My hair is tied/secured (ponytail or braid) before cutting");
    private final JLabel verdict = new JLabel(" ");
    private final JComboBox<String> method = new JComboBox<>(new String[]{"Drop-off at the clinic", "Pickup from my home", "Courier / post"});
    private final JTextField address = new JTextField(20);
    private final JComboBox<String> when = new JComboBox<>(new String[]{"Morning (9-12)", "Afternoon (12-4)", "Evening (4-7)"});
    private final JCheckBox consent = new JCheckBox("I agree to the privacy notice (my details are used only for this donation)");
    private final JLabel err = new JLabel(" ");
    private final JTextArea done = new JTextArea();
    private final JButton nextBtn = Ui.button("Start"), backBtn = Ui.secondary("Back");
    private int step = 0;

    public PublicPortalFrame() {
        super("CURIX - Donate Hair");
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(780, 700); setLocationRelativeTo(null);
        getContentPane().setBackground(Ui.BG);

        JPanel head = new JPanel(new GridLayout(2, 1)); head.setBackground(Ui.TEAL);
        head.setBorder(new EmptyBorder(14, 18, 14, 18));
        JLabel h = new JLabel("Your hair can help someone feel like themselves again.");
        h.setFont(Ui.BASE.deriveFont(Font.BOLD, 18f)); h.setForeground(Color.WHITE);
        JLabel s = new JLabel("Hair donation for wigs for people undergoing cancer treatment");
        s.setForeground(new Color(0xCCFBF1)); head.add(h); head.add(s);

        length.addItem("Select length");
        for (int i = 4; i <= 30; i++) length.addItem(i + " inches");
        phone.setToolTipText("10 digits, starting with 6, 7, 8 or 9");
        email.setToolTipText("Example: name@gmail.com");
        JPanel phoneRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0)); phoneRow.setOpaque(false);
        JLabel cc = new JLabel("+91"); cc.setFont(Ui.BASE.deriveFont(Font.BOLD)); phoneRow.add(cc); phoneRow.add(phone);

        stepPanel.setOpaque(false);
        stepPanel.add(wrap(rules()), "0");
        stepPanel.add(wrap(Ui.form(new Object[][]{{"Full name", name}, {"Email (name@gmail.com)", email}, {"Phone number", phoneRow}})), "1");
        JPanel hairForm = Ui.form(new Object[][]{{"Hair length", length}, {"Hair type", hairType}, {"Hairstyle", hairStyle},
            {"Natural hair colour", colour}, {"Is your hair clean and dry?", cleanDry},
            {"Any styling gel or products?", gel}, {"Is it coloured / dyed?", coloured},
            {"Chemically treated? (rebonded, permed, relaxed)", treated}, {"", tied}});
        JPanel hair = new JPanel(new BorderLayout(0, 8)); hair.setOpaque(false);
        hair.add(hairForm, BorderLayout.NORTH);
        verdict.setFont(Ui.BASE.deriveFont(Font.BOLD, 14f)); verdict.setBorder(new EmptyBorder(8, 8, 0, 8));
        hair.add(verdict, BorderLayout.CENTER);
        stepPanel.add(wrap(hair), "2");
        stepPanel.add(wrap(Ui.form(new Object[][]{{"How will you donate?", method}, {"Pickup address", address},
            {"Best time to contact", when}, {"", consent}})), "3");
        done.setEditable(false); done.setOpaque(false); done.setLineWrap(true); done.setWrapStyleWord(true);
        done.setFont(Ui.BASE.deriveFont(14f));
        stepPanel.add(wrap(done), "4");

        for (JComboBox<String> c : java.util.List.of(length, cleanDry, gel, coloured, treated)) c.addActionListener(e -> check());
        tied.addActionListener(e -> check());
        method.addActionListener(e -> address.setEnabled(method.getSelectedIndex() == 1));
        address.setEnabled(false);
        check();

        JButton status = Ui.secondary("Check donation status");
        backBtn.addActionListener(e -> go(step - 1));
        nextBtn.addActionListener(e -> next());
        status.addActionListener(e -> status());
        err.setForeground(Ui.URGENT);
        JPanel south = new JPanel(new BorderLayout()); south.setOpaque(false);
        south.setBorder(new EmptyBorder(6, 16, 12, 16));
        JPanel b = new JPanel(new FlowLayout(FlowLayout.RIGHT)); b.setOpaque(false);
        b.add(status); b.add(backBtn); b.add(nextBtn);
        south.add(err, BorderLayout.NORTH); south.add(b, BorderLayout.CENTER);
        progress.setBorder(new EmptyBorder(8, 18, 0, 18)); progress.setForeground(Ui.MUTED);
        JPanel mid = new JPanel(new BorderLayout()); mid.setOpaque(false);
        mid.add(progress, BorderLayout.NORTH); mid.add(stepPanel, BorderLayout.CENTER);
        add(head, BorderLayout.NORTH); add(mid, BorderLayout.CENTER); add(south, BorderLayout.SOUTH);
        go(0);
    }

    private int lengthValue() {
        String t = (String) length.getSelectedItem();
        return length.getSelectedIndex() <= 0 ? -1 : Integer.parseInt(t.split(" ")[0]);
    }

    private static JComboBox<String> yesNo() { return pick(new String[]{"No", "Yes"}); }
    private static JComboBox<String> pick(String[] items) {
        JComboBox<String> c = new JComboBox<>(); c.addItem("Select");
        for (String i : items) c.addItem(i);
        return c;
    }
    private static Boolean yes(JComboBox<String> c) { return c.getSelectedIndex() <= 0 ? null : "Yes".equals(c.getSelectedItem()); }
    private static String val(JComboBox<String> c) { return c.getSelectedIndex() <= 0 ? null : (String) c.getSelectedItem(); }

    /** null = eligible, "" = incomplete, otherwise the reason it is not possible. */
    private String problem() {
        return DonationDAO.eligibilityProblem(lengthValue(), yes(cleanDry), yes(gel), yes(coloured), yes(treated), tied.isSelected());
    }

    private void check() {
        String p = problem();
        if (p == null) { verdict.setForeground(Ui.OK); verdict.setText("\u2714 Great news, you can donate your hair!"); }
        else if (p.isEmpty()) { verdict.setForeground(Ui.MUTED); verdict.setText("Answer the questions above to see if you can donate."); }
        else { verdict.setForeground(p.startsWith("Please tie") ? Ui.WARN : Ui.URGENT); verdict.setText("\u2716 Not possible to donate: " + p); }
    }

    private JComponent rules() {
        JTextArea t = new JTextArea("Can I donate?\n\n"
            + "\u2022 Hair length: at least " + (int) DonationDAO.MIN_LENGTH_INCHES + " inches.\n"
            + "\u2022 Hair must be clean and dry, with no styling gel or products.\n"
            + "\u2022 No coloured or dyed hair, and no chemically treated hair (rebonded, permed, relaxed).\n"
            + "\u2022 Hair tied or secured in a ponytail/braid before cutting.\n\n"
            + "You will see straight away whether donation is possible. A submitted donation is not accepted automatically: "
            + "staff verify it first and it stays PENDING until then.\n\n"
            + "You will get a reference number. Use it with your email or phone to check your donation status later. "
            + "No medical records can be reached from this portal.");
        t.setEditable(false); t.setOpaque(false); t.setLineWrap(true); t.setWrapStyleWord(true);
        t.setFont(Ui.BASE.deriveFont(14f));
        return t;
    }

    private JPanel wrap(JComponent c) {
        JPanel p = new JPanel(new BorderLayout()); p.setOpaque(false);
        JPanel in = new JPanel(new BorderLayout()); in.setBackground(Ui.CARD);
        in.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(Ui.BORDER), new EmptyBorder(14, 16, 14, 16)));
        in.add(c, BorderLayout.NORTH);
        p.setBorder(new EmptyBorder(8, 16, 8, 16)); p.add(in, BorderLayout.CENTER);
        return p;
    }

    private void next() {
        err.setText(" ");
        if (step == 4) { dispose(); return; }
        if (step == 1) {
            if (name.getText().isBlank()) { err.setText("Please enter your full name."); return; }
            if (!email.getText().trim().matches("^[A-Za-z0-9._%+-]+@gmail\\.com$")) { err.setText("Email must look like name@gmail.com"); return; }
            if (!phone.getText().trim().matches("^[6-9]\\d{9}$")) { err.setText("Phone: 10 digits starting with 6, 7, 8 or 9 (after +91)."); return; }
        }
        if (step == 2) {
            String p = problem();
            if (hairType.getSelectedIndex() <= 0 || hairStyle.getSelectedIndex() <= 0 || colour.getSelectedIndex() <= 0) {
                err.setText("Please choose hair type, hairstyle and natural colour."); return; }
            if (p != null) { err.setText(p.isEmpty() ? "Please answer every hair question." : p); return; }
        }
        if (step == 3) { submit(); return; }
        go(step + 1);
    }

    private void go(int to) {
        step = Math.max(0, Math.min(4, to));
        steps.show(stepPanel, String.valueOf(step));
        String[] n = {"Eligibility", "Step 1 of 3: Your details", "Step 2 of 3: Your hair", "Step 3 of 3: Logistics and consent", "Confirmation"};
        progress.setText(n[step]);
        backBtn.setVisible(step > 0 && step < 4);
        nextBtn.setText(step == 0 ? "Start" : step == 3 ? "Submit donation" : step == 4 ? "Close" : "Next");
    }

    private void submit() {
        try {
            String extra = method.getSelectedItem() + (method.getSelectedIndex() == 1 && !address.getText().isBlank() ? " (" + address.getText().trim() + ")" : "")
                    + ", contact: " + when.getSelectedItem();
            String ref = dao.submit(name.getText(), email.getText(), "+91" + phone.getText().trim(), lengthValue(),
                    val(hairType), val(hairStyle), val(colour), yes(cleanDry), yes(gel), yes(coloured), yes(treated),
                    tied.isSelected(), consent.isSelected(), extra);
            done.setText("Thank you, " + name.getText().trim() + "!\n\nYour donation reference:  " + ref
                + "\n\nStatus: PENDING VERIFICATION. Staff will verify your donation before it is accepted and will contact you.\n\n"
                + "Check progress any time with 'Check donation status' using this reference and your email or phone.");
            go(4);
        } catch (InvalidDonationException ex) { err.setText(ex.getMessage()); }
        catch (Exception ex) { err.setText("Could not save your donation. Nothing was submitted. (" + ex.getMessage() + ")"); }
    }

    private void status() {
        JTextField ref = new JTextField(16), who = new JTextField(16);
        if (JOptionPane.showConfirmDialog(this, Ui.form(new Object[][]{{"Reference", ref}, {"Email or phone used", who}}),
                "Check donation status", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
        try { Ui.info(this, dao.donorStatus(ref.getText(), who.getText())); }
        catch (Exception ex) { Ui.error(this, "Could not check status: " + ex.getMessage()); }
    }
}
