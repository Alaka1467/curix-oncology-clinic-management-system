# CURIX - User Manual

## Setup
1. Install JDK 17 or newer.
2. Download `sqlite-jdbc-<version>.jar` (xerial) and put it in the `lib/` folder.
3. IntelliJ: File > Open > select the **curix** folder (not the zip). Right-click `src` > Mark Directory as > Sources Root. Add the jar: File > Project Structure > Libraries > + > Java.
4. Run `src/curix/Main.java`. `curix.db` is created in the project folder on first start. Delete it to reset all data.
Command line: `./build.sh` then `./run.sh` (Windows: `build.bat`, `run.bat`).

## Demo logins (classroom use only)
admin/admin123, reception/rec123, drnaina, draditya, drsidharth, drzain (all doc123). Patients can register on the login screen; the receptionist registers walk-in patients at the desk.

## Using the system
* **Patient**: Register as patient > log in > Book Appointment (choose doctor, type, date, pick a free slot) > My Appointments (cancel) > Wig Request (phone, wig length, hair type, hairstyle, colour).
* **Receptionist**: Register walk-in patient (button next to the patient dropdown in Book Slot and on the Patients page: full name, age, gender, no login needed), Book Slot for a patient, reschedule/cancel in Appointments, manage Medicine Inventory (search, filter, add, update stock), Pharmacy Billing (choose a registered patient from the list; walk-ins must be registered first in Book Slot or Patients; then add medicines, Checkout; Print on the invoice), Hair Donations (accept/reject, walk-in donor), Wig Requests (approve/reject/fulfil, Find matching donations).
* **Doctor**: My Schedule shows only that doctor's appointments.
* **Admin**: all staff pages plus Users (add accounts).
* **Public donor**: login screen > Donate hair. Answer the questions; the page says immediately whether donation is possible. Keep the reference number; "Check donation status" needs the reference and the email or phone used.

## Messages you may see
"slot already booked", "Only N unit(s) in stock", "expired and cannot be dispensed", "Phone must be +91 followed by 10 digits...", "Email must be in the format name@gmail.com".
