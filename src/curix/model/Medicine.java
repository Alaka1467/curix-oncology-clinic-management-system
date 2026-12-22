package curix.model;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public class Medicine {
    private final int id;
    private final String name;
    private final double mrp;        // retail price
    private final double costPrice;  // price without retail margin
    private String generic = "", category = "General", form = "", strength = "",
            manufacturer = "", batch = "", expiry = "", supplier = "";
    private int stock, minStock;
    private boolean rxRequired = true;

    public Medicine(int id, String name, double mrp, double costPrice) {
        this.id = id; this.name = name; this.mrp = mrp; this.costPrice = costPrice;
    }

    /** Full inventory record. */
    public Medicine(int id, String name, double mrp, double costPrice, String generic, String category,
                    String form, String strength, String manufacturer, String batch, String expiry,
                    int stock, int minStock, String supplier, boolean rx) {
        this(id, name, mrp, costPrice);
        this.generic = generic; this.category = category; this.form = form; this.strength = strength;
        this.manufacturer = manufacturer; this.batch = batch; this.expiry = expiry;
        this.stock = stock; this.minStock = minStock; this.supplier = supplier; this.rxRequired = rx;
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public double getMrp() { return mrp; }
    public double getCostPrice() { return costPrice; }
    public String getGeneric() { return generic; }
    public String getCategory() { return category; }
    public String getForm() { return form; }
    public String getStrength() { return strength; }
    public String getManufacturer() { return manufacturer; }
    public String getBatch() { return batch; }
    public String getExpiry() { return expiry; }
    public int getStock() { return stock; }
    public int getMinStock() { return minStock; }
    public String getSupplier() { return supplier; }
    public boolean isRxRequired() { return rxRequired; }

    public boolean isExpired() {
        return !expiry.isEmpty() && LocalDate.parse(expiry).isBefore(LocalDate.now());
    }
    public boolean isExpiringSoon() {
        if (expiry.isEmpty() || isExpired()) return false;
        return ChronoUnit.DAYS.between(LocalDate.now(), LocalDate.parse(expiry)) <= 90;
    }
    /** OUT OF STOCK / LOW / OK */
    public String stockStatus() {
        if (stock <= 0) return "OUT OF STOCK";
        return stock <= minStock ? "LOW" : "OK";
    }
    /** EXPIRED / EXPIRING SOON / OK */
    public String expiryStatus() { return isExpired() ? "EXPIRED" : isExpiringSoon() ? "EXPIRING SOON" : "OK"; }

    @Override public String toString() { return name + " (MRP Rs " + mrp + ")"; }
}
