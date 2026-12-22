package curix.exceptions;

/** Thrown when a bill line cannot be dispensed (not enough stock or expired batch). */
public class InsufficientStockException extends Exception {
    public InsufficientStockException(String message) { super(message); }
}
