package curix.notify;

/**
 * ADAPTER design pattern: makes the incompatible SimulatedSmsGateway.sendText(...) usable through our
 * Notifier.notifyPerson(...) interface, so the rest of the program never depends on the gateway class.
 */
public class SmsNotifierAdapter implements Notifier {
    private final SimulatedSmsGateway gateway;

    public SmsNotifierAdapter(SimulatedSmsGateway gateway) { this.gateway = gateway; }

    @Override public void notifyPerson(String contact, String message) {
        if (contact == null || contact.isBlank()) return;
        gateway.sendText(contact, message);
    }
}
