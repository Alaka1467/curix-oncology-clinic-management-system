package curix.exceptions;

/** Thrown when a doctor slot is already booked. */
public class SlotUnavailableException extends Exception {
    public SlotUnavailableException(String message) { super(message); }
}
