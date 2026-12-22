package curix.model;

/** Zero-profit scheme: no retail margin, flat 2% handling fee. */
public class KarunyaSparshamBill extends Bill {
    public static final double HANDLING_FEE = 0.02;
    @Override public double unitPrice(Medicine m) { return m.getCostPrice() * (1 + HANDLING_FEE); }
    @Override public double netPayable() { return schemeTotal(); }
    @Override public String schemeName() { return "Karunya Sparsham (zero-profit: cost + 2% handling fee)"; }
}
