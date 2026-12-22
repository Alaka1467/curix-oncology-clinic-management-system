package curix.exceptions;

/** Thrown when a hair donation fails NGO validation rules. */
public class InvalidDonationException extends Exception {
    public InvalidDonationException(String message) { super(message); }
}
