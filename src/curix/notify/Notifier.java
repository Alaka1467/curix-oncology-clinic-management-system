package curix.notify;

/** Interface the CURIX application codes against (target of the Adapter pattern). */
public interface Notifier {
    /** @param contact phone number or email of the person; @param message text to send */
    void notifyPerson(String contact, String message);
}
