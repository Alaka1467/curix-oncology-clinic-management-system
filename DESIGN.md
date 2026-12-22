# CURIX - Design Document

Oncology Clinic Management System (Java 17+, Swing, JDBC, SQLite). KTU S3 Object Oriented Programming project (PBCST304).

## 1. Architecture (packages)
| Package | Purpose | Syllabus topic |
|---|---|---|
| `curix` | `Main` entry point | Structure of a Java program |
| `curix.model` | Entities: users, bill, medicine, appointment | Classes, inheritance, abstraction |
| `curix.db` | JDBC data-access classes (DAO), schema, demo seed | JDBC, SQL CRUD |
| `curix.ui` | Swing screens | Swing, event handling, layout managers |
| `curix.exceptions` | Custom checked exceptions | Exception handling |
| `curix.util` | `ClinicConfig` | Singleton pattern |
| `curix.notify` | `Notifier`, `SmsNotifierAdapter`, `SimulatedSmsGateway` | Interfaces, Adapter pattern |

UI, business rules and data access are kept in separate packages (ui / model+db).

## 2. Class diagram
```mermaid
classDiagram
    class User { <<abstract>> -int id -String username -String fullName +getRole()* String +create(...)$ User }
    User <|-- Admin
    User <|-- Doctor
    User <|-- Receptionist
    User <|-- Patient
    class Bill { <<abstract>> -List~Line~ lines +addItem(Medicine,int) +addItem(Medicine) +getRetailTotal() +unitPrice(Medicine)* +netPayable()* +schemeName()* }
    Bill <|-- KarunyaSparshamBill
    Bill *-- Line
    Line --> Medicine
    class Notifier { <<interface>> +notifyPerson(String,String) }
    Notifier <|.. SmsNotifierAdapter
    SmsNotifierAdapter --> SimulatedSmsGateway : adapts
    DonationDAO --> Notifier
    DonationDAO ..> ClinicConfig : reads rules
    DashboardFrame <|-- AdminDashboard
    DashboardFrame <|-- DoctorDashboard
    DashboardFrame <|-- ReceptionistDashboard
    DashboardFrame <|-- PatientDashboard
    BillDAO ..> Bill
    BillDAO ..> InsufficientStockException
    AppointmentDAO ..> SlotUnavailableException
    UserDAO ..> AuthenticationException
    DonationDAO ..> InvalidDonationException
```

## 3. OOP concepts and where they are in the code
| Concept | Evidence |
|---|---|
| Abstraction | abstract `User` (`getRole()`), abstract `Bill` (`unitPrice`, `netPayable`, `schemeName`) |
| Encapsulation | private fields with getters in all model classes, including `Bill.Line` |
| Inheritance | `Admin`, `Doctor`, `Receptionist`, `Patient` extend `User`; `KarunyaSparshamBill` extends `Bill`; the four dashboards extend `DashboardFrame` |
| Method overloading | `Bill.addItem(Medicine,int)` / `addItem(Medicine)`; `DonationDAO.register(...)` has three forms; `AppointmentDAO.book(...)` has two |
| Method overriding / dynamic dispatch | `Bill b = new KarunyaSparshamBill();` then `b.unitPrice(m)` runs the subclass version |
| Interface | `Notifier` |
| Packages / access control | seven packages; `Seed` and `Charts` are package-private |
| Static members, final | `HANDLING_FEE`, `MIN_LENGTH_INCHES`, `User.create` factory |
| Inner class | `Bill.Line` (static nested), anonymous classes in the Swing code |
| Exception handling | `AuthenticationException`, `SlotUnavailableException`, `InsufficientStockException`, `InvalidDonationException`; try/catch/finally and try-with-resources in all DAOs |
| Singleton | `ClinicConfig.getInstance()`: one shared configuration object |
| Adapter | `SmsNotifierAdapter` adapts `SimulatedSmsGateway.sendText(...)` to `Notifier.notifyPerson(...)` |
| Swing + events | `JFrame`, `JTable`, `JComboBox`, `JTabbedPane`, `CardLayout`, `BorderLayout`, `GridBagLayout`; `ActionListener`, `DocumentListener`, `MouseAdapter` |
| JDBC | `DriverManager`, `PreparedStatement`, `ResultSet`, transactions (`setAutoCommit(false)`, `commit`, `rollback`) |

SOLID (as discussed in the course): single responsibility (UI / DAO / model split), open-closed and Liskov (a new `Bill` subclass can be added without changing `BillDAO`), dependency inversion (`DonationDAO` depends on `Notifier`, not on the SMS gateway).

## 4. Database tables (SQLite)
`users`, `doctor_profiles`, `appointments` (UNIQUE doctor+date+time), `medicines` (UNIQUE name+batch), `stock_movements`, `bills`, `bill_items`, `hair_donations`, `wig_requests`.

## 5. Main rules
* **Double booking**: `AppointmentDAO` checks the slot and the UNIQUE constraint rejects duplicates, raising `SlotUnavailableException`.
* **Karunya Sparsham billing**: patient pays `cost price x 1.02` per unit (cost + 2% handling fee). Example: MRP 1000, cost 400, quantity 2 -> unit 408.00, patient pays 816.00, market total 2000.00.
* **Walk-in patients**: the receptionist registers a patient who has no account (name, age, gender). `UserDAO.addWalkInPatient` validates the details, stores a PATIENT row with a placeholder username (`walkin-xxxxxxxx`) and a random password nobody knows, so there is no login, and returns the new `Patient`. The patient dropdowns (`Panels.patientPicker`) re-read the list whenever they are opened, so new walk-ins and new sign-ups appear at once.
* **Checkout**: one transaction: re-check stock and expiry, save invoice + items, deduct stock, log movement. Any failure rolls everything back.
* **Donation eligibility**: at least 12 inches, clean and dry, no styling gel, not coloured, not chemically treated, tied. New donations are PENDING until staff accept or reject (reason required).
* **Wig matching**: accepted donations with the same hair type and at least the wanted length; same colour and hairstyle rank higher.
* **Contact validation**: email `name@gmail.com` format; phone `+91` then 10 digits starting 6-9. Format check only, nothing is sent.
* **Notifications**: accepting/rejecting a donation or changing a wig request shows the message and appends it to `notifications.log` (simulated SMS, nothing is sent).

## 6. Roles
Admin: users, appointments, doctors, patients (administrative view), inventory, donations, wig requests. Receptionist: booking, appointments, patients (including walk-in patient registration),  inventory, billing, donations (including walk-in), wig requests. Doctor: own schedule and the doctor directory. Patient: own appointments and bookings, doctor directory, own wig requests. Public donor: donation portal only.

## 7. Known limitations
No clinical notes, prescriptions or chemotherapy tracking are modelled (patient registry is administrative only). Passwords use unsalted SHA-256 (classroom project). SMS is simulated. 
