package curix.model;

import java.util.ArrayList;
import java.util.List;

/** Abstract bill; subclasses override unitPrice/netPayable (runtime polymorphism). */
public abstract class Bill {
    public static class Line {
        private final Medicine medicine;
        private final int qty;
        public Line(Medicine m, int qty) { this.medicine = m; this.qty = qty; }
        public Medicine getMedicine() { return medicine; }
        public int getQty() { return qty; }
    }

    private final List<Line> lines = new ArrayList<>();

    /** Overloaded: add by medicine+qty ... */
    public void addItem(Medicine m, int qty) {
        if (qty <= 0) throw new IllegalArgumentException("Quantity must be positive");
        lines.add(new Line(m, qty));
    }
    /** ... or add a single unit. */
    public void addItem(Medicine m) { addItem(m, 1); }

    public List<Line> getLines() { return lines; }

    public double getRetailTotal() {
        double t = 0;
        for (Line l : lines) t += l.getMedicine().getMrp() * l.getQty();
        return t;
    }

    /** Price of one unit of the medicine under this scheme. */
    public abstract double unitPrice(Medicine m);
    /** Amount the patient actually pays. */
    public abstract double netPayable();
    public abstract String schemeName();

    /** Total at scheme prices, before any cap. */
    public double schemeTotal() {
        double t = 0;
        for (Line l : lines) t += unitPrice(l.getMedicine()) * l.getQty();
        return t;
    }
}
