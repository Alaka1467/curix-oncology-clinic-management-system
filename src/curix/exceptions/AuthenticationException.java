package curix.exceptions;

/** Thrown on invalid login or registration problems. */
public class AuthenticationException extends Exception {
    public AuthenticationException(String message) { super(message); }
}
