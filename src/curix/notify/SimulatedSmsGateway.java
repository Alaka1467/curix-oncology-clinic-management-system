package curix.notify;

import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.time.LocalDateTime;

/**
 * Stand-in for an existing / third-party SMS library whose method names do not match our Notifier interface
 * (the "adaptee"). No real SMS is sent: each message is printed to the console and appended to
 * the file notifications.log in the project folder, so it can be shown as proof.
 */
public class SimulatedSmsGateway {
    public static final String LOG_FILE = "notifications.log";

    public void sendText(String mobileNumber, String body) {
        String line = LocalDateTime.now().withNano(0) + "  SIMULATED SMS to " + mobileNumber + ": " + body;
        System.out.println("[" + line + "]");
        try (PrintWriter out = new PrintWriter(new FileWriter(LOG_FILE, true))) {
            out.println(line);
        } catch (IOException e) {
            System.err.println("Could not write " + LOG_FILE + ": " + e.getMessage());
        }
    }
}
