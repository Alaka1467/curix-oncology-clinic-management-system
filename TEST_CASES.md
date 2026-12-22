# CURIX - Test Cases

**Part A** were executed by running `test/LogicTests.java` (no database needed): all 32 checks passed.


Run Part A: compile the project, then `java -cp out:test-out LogicTests` (see README).

## Part A - automated logic tests
| ID | Input | Expected | Result |
|---|---|---|---|
| A1 | `ClinicConfig.getInstance()` twice | same object | PASS |
| A2 | Adapter `notifyPerson("+919876543xxx","...")` | simulated SMS printed | PASS |
| A3 | Hair 14 in, clean/dry, no gel/colour/treatment, tied | eligible | PASS |
| A4 | Hair 10 in | rejected: at least 12 inches | PASS |
| A5 | Not clean/dry | rejected | PASS |
| A6 | Styling gel = Yes | rejected | PASS |
| A7 | Coloured = Yes | rejected | PASS |
| A8 | Chemically treated = Yes | rejected | PASS |
| A9 | Not tied | asked to tie hair | PASS |
| A10 | A question unanswered | incomplete (no verdict yet) | PASS |
| A11 | `+9198765432xx` | valid phone | PASS |
| A12 | `+91587654xxxx` / `+91987654xxx`  | invalid phone | PASS |
| A13 | Karunya bill, MRP 1000, cost 400, qty 2 | unit 408.00, pays 816.00, market 2000.00 | PASS |
| A14 | `addItem(m, 0)` | IllegalArgumentException | PASS |
| A15 | `addWalkInPatient` with blank name / age 0 / unknown gender | AuthenticationException each time | PASS |
| A16 | `UserDAO.isWalkIn("walkin-1a2b3c4d")` and `isWalkIn("asha")` | true, false | PASS |

