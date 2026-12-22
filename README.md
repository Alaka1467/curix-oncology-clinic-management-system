# 🏥 CURIX – Oncology Clinic Management System

**A Java Swing-based desktop application for managing administrative operations in an oncology clinic.**

CURIX is an academic project. Built using **Java, Swing, JDBC and SQLite**, the application brings together appointment scheduling, pharmacy billing, medicine inventory, hair donation management and wig requests in one system.

---


## ✨ Key Features

### 👥 Role-Based Access
- Separate dashboards for Admin, Doctor, Receptionist and Patient.
- Public hair donation portal without requiring an account.
- Role-specific access to application functionalities.

### 📅 Appointment Management
- Book appointments by selecting a doctor, appointment type, date and available time slot.
- View, reschedule and cancel appointments.
- Prevention of double booking.
- Walk-in patient registration.

### 💊 Pharmacy & Medicine Inventory
- Add and manage medicines.
- Update stock quantities.
- Search and filter medicine inventory.
- Track stock movements.
- Prevent dispensing expired medicines or quantities exceeding available stock.

### 🧾 Karunya Sparsham Pharmacy Billing
- Generate pharmacy bills for registered patients.
- Apply Karunya Sparsham pricing.
- Calculate patient pricing using cost price and a 2% handling fee.
- Maintain billing and invoice details.
- Print invoices.

### 💇 Hair Donation Management
- Public hair donation registration.
- Eligibility checks based on hair length and donation conditions.
- Staff review and acceptance or rejection of donations.
- Donation status tracking using a reference number.

### 🎀 Wig Request Management
- Patients can submit wig requests.
- Staff can approve, reject or fulfil requests.
- Match accepted hair donations based on hair type and required length.
- Prioritise matches based on colour and hairstyle.

### 🔔 Notification System
- Simulated SMS notifications for donation and wig-request updates.
- Notification messages are displayed and recorded in `notifications.log`.
- No actual SMS messages are sent.

---

## 🛠️ Technology Stack

| Technology | Purpose |
|---|---|
| Java 17+ | Core programming language |
| Java Swing | Desktop GUI |
| JDBC | Database connectivity |
| SQLite | Database |
| IntelliJ IDEA | Development environment |
| Git & GitHub | Version control |

---

## 🧠 Object-Oriented Programming Concepts

CURIX demonstrates the following OOP concepts:

- **Abstraction** – Abstract `User` and `Bill` classes.
- **Encapsulation** – Private fields and getter methods.
- **Inheritance** – Role-specific user classes and dashboard classes.
- **Polymorphism** – Method overriding and dynamic method dispatch.
- **Method Overloading** – Multiple forms of methods such as `addItem()`, `register()` and `book()`.
- **Interfaces** – `Notifier` interface.
- **Exception Handling** – Custom exceptions for authentication, appointment availability, inventory and donation validation.
- **Packages** – Modular organisation of application components.

### 🏗️ Design Patterns

- Singleton Pattern – `ClinicConfig`
- Adapter Pattern – `SmsNotifierAdapter`
- Factory Method – `User.create()`

---

## 🏛️ System Architecture

The application follows a modular package structure, separating the user interface, business logic and database operations.

| Package | Responsibility |
|---|---|
| `curix` | Application entry point |
| `curix.model` | User, medicine, bill and appointment entities |
| `curix.db` | Database connectivity and DAO operations |
| `curix.ui` | Swing interface and dashboards |
| `curix.exceptions` | Custom exception classes |
| `curix.util` | Shared configuration utilities |
| `curix.notify` | Notification interface and adapter implementation |

### 🗄️ Database

CURIX uses SQLite with the following tables:

`users`, `doctor_profiles`, `appointments`, `medicines`, `stock_movements`, `bills`, `bill_items`, `hair_donations` and `wig_requests`.

---

## 📂 Project Structure

```text
CURIX/
│
├── src/
│   └── curix/
│       ├── db/
│       ├── exceptions/
│       ├── model/
│       ├── notify/
│       ├── ui/
│       ├── util/
│       └── Main.java
│
├── test/
│   └── LogicTests.java
│
├── docs/
│   ├── DESIGN.md
│   ├── USER_MANUAL.md
│   └──TEST_CASES.md
│   
│
├── screenshots/
│
├── lib/
│   └── sqlite-jdbc-<version>.jar
│
├── build.sh
├── run.sh
├── build.bat
└── run.bat 
```

---

## 🚀 Getting Started

### 📋 Prerequisites

- JDK 17 or newer.
- IntelliJ IDEA or another Java IDE.
- SQLite JDBC driver.

### 1️⃣ Clone the Repository

```bash
git clone https://github.com/Alaka1467/CURIX-Oncology-Clinic-Management-System.git
```

```bash
cd CURIX-Oncology-Clinic-Management-System
```

### 2️⃣ Add SQLite JDBC Driver

Download the SQLite JDBC driver from the official Xerial repository:

🔗 https://github.com/xerial/sqlite-jdbc/releases

Place the downloaded `.jar` file inside the `lib/` directory.

### 3️⃣ Run the Application

**macOS / Linux**

```bash
chmod +x build.sh run.sh
./build.sh
./run.sh
```

**Windows**

```bat
build.bat
run.bat
```

**Using IntelliJ IDEA**

1. Open the extracted project folder.
2. Configure JDK 17 or newer.
3. Mark `src` as Sources Root.
4. Add the SQLite JDBC JAR as a project dependency.
5. Run `src/curix/Main.java`.

The SQLite database `curix.db` is created in the project directory on first startup.

---

## 🧪 Testing

Automated logic tests are available in:

```text
test/LogicTests.java
```

According to the project test documentation, all **32 automated logic checks passed**.

Test coverage includes:

- Singleton behaviour.
- Notification adapter functionality.
- Hair donation eligibility validation.
- Phone number validation.
- Karunya Sparsham billing calculations.
- Medicine quantity validation.
- Walk-in patient validation.

For more information, refer to `docs/TEST_CASES.md`.

---

## 📚 Documentation

Additional documentation is available in the `docs/` directory:

- 📘 **Design Document** – Architecture, class relationships, OOP concepts, database structure and business rules.
- 📗 **User Manual** – Setup instructions, demo login details and role-specific usage.
- 📙 **Test Cases** – Automated logic test cases and recorded results.

---

## ⚠️ Known Limitations

- CURIX is an academic project and is not intended for real clinical use.
- Clinical notes, prescriptions and chemotherapy tracking are not implemented.
- Passwords currently use unsalted SHA-256 hashing and require stronger security for production use.
- SMS notifications are simulated; no external messaging service is integrated.
- Contact validation checks formatting only.
- The application uses sample/demo data.

---

## 👨‍💻 Contributors


| Contributor | GitHub |
|---|---|
| Alaka M M  | [@Alaka1467](https://github.com/Alaka1467) |
| Anagha K| [@Anagha7559](https://github.com/Anagha7559) |


---

<div align="center">

###  CURIX – Oncology Clinic Management System


</div>
