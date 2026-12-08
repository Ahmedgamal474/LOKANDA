# LOKANDA - HANDOFF

Last updated: 2026-12-08 (end of Phase 7 - Payments & Feedback management)

## Product definition (clarified by the project owner - applies to ALL phases)
- LOKANDA is a Hotel Reservation Management System used by hotel RECEPTIONISTS/staff. It is NOT a customer-facing booking app or website; no customer self-registration.
- The receptionist is the system user: logs in, manages guests, checks room availability, creates reservations on behalf of guests, manages bookings, records payments.
- Screens: Login (receptionist login), Dashboard (hotel and reservation overview), Guests (manage customer information), Rooms (manage rooms and availability), Bookings (create/manage reservations for guests), Payments (manage guest payments), Offers, Feedback, Receptionists.
- No developer/testing elements (e.g. "Test Database Connection") in the user-facing UI. Database connections work internally; show friendly error messages only when something fails.
- Preserve the existing backend and database structure.

## Rules (from the project owner)
- JavaFX GUI built with Scene Builder-editable FXML + Controllers + CSS. No programmatic layouts.
- fx:controller, fx:id, @FXML, handler methods, initialize().
- Preserve the existing backend (DAOs, models, services) and the console app. Reuse, do not duplicate.
- Work one phase at a time; never start a phase that was not requested. Never claim untested things work.

## Current status
Completed: Phase 2 (project setup), Phase 3 (receptionist login + dashboard + navigation shell), Phase 4 (Guests and Receptionists management screens + Receptionists sidebar entry).
Phase 5 (Rooms & Offers) was delivered earlier; a Bookings screen (`BookingsView.fxml`/`BookingController`, sidebar entry already wired) exists in the project but is NOT documented/verified here (it still has slate-blue inline styles, no background tasks, and depends on the two known BookingDAO bugs below). Phase 7 (Payments & Feedback + dashboard payment/rating cards) is done. No section opens the placeholder page any more.
Next: Bookings phase (rework the existing Bookings screen to the gold theme, background tasks, fix the two BookingDAO bugs), then polish/final test.

## Environment
- Java 25 (`maven.compiler.release` = 25), Maven.
- JavaFX 25.0.2 (`javafx-controls`, `javafx-fxml`), `javafx-maven-plugin` 0.0.8. Classpath mode, no module-info.java.
- MySQL: `jdbc:mysql://localhost:3306/hotel_reservation`, user `root`, password empty (hard-coded in `DatabaseConnection`; changed from the outdated `1111`, confirmed by the owner for the local MySQL/MariaDB setup). Schema: `src/main/java/com/lokanda/hotel/sql/hotel_reservation.sql`. The database must contain at least one receptionist to log in.

## How to run
- GUI: `mvn javafx:run`, or run `com.lokanda.hotel.gui.Launcher` in IntelliJ (Launcher avoids the "JavaFX runtime components are missing" error).
- Console (unchanged): `com.lokanda.hotel.ConsoleMain`.

## Login (Phase 3) - IMPORTANT, interim design
- The login screen asks for email + password.
- Email must match (case-insensitive) a receptionist row returned by the existing `ReceptionistDAO.getAllReceptionists()`.
- The database has no password column, so the password is the single shared staff password already used by the console (`LoginService`, "admin123"). Added `LoginService.isValidPassword(String)` for this (additive; console login unchanged).
- Open owner decision: add per-receptionist passwords (needs a schema change + hashing) or keep the shared password.

## GUI structure
Package `com.lokanda.hotel.gui`:
- `MainApp` (opens login), `Launcher`, `Navigator` (switches Login <-> MainLayout, creates FXMLLoaders), `Session` (logged-in Receptionist).
- `controller/`: `LoginController`, `MainLayoutController` (sidebar navigation + content swapping), `DashboardController`, `PlaceholderController`.
Auth: `com.lokanda.hotel.auth.ReceptionistAuthService` (uses ReceptionistDAO).
Resources `src/main/resources/com/lokanda/hotel/gui/`:
- `fxml/LoginView.fxml`, `MainLayout.fxml`, `DashboardView.fxml`, `PlaceholderView.fxml` (all with fx:controller, fx:id, onAction; hand-written in Scene Builder style).
- `css/lokanda.css` (gold #C9A227 / white; lookup colors defined on `.root`).
- To add a section: create `XView.fxml` + `XController`, then replace its `showPlaceholder(...)` call in `MainLayoutController`.
- Database calls run in a background `Task` (never on the UI thread); errors are shown as friendly messages, not stack traces.

## Dashboard statistics (existing DAO methods only, no new SQL)
Guests (`GuestDAO.getAllGuests`), Rooms (`RoomDAO.getAllRooms`), Active offers (`OfferDAO.getActiveOffers`), and from `ConsoleBookingRepository.findAllSummaries()`: total bookings, pending, current stays (CONFIRMED and today within dates), check-ins today, check-outs today (non-cancelled). Payment/revenue numbers are not shown (no "get all payments" in PaymentDAO).

## Modified existing files
- Phase 2: `pom.xml` (JavaFX dependencies/plugin).
- Phase 3: `auth/LoginService.java` (added `isValidPassword`, nothing else changed). Removed my own Phase 2 files `WelcomeView.fxml` / `WelcomeController`.

## Testing status
### Phase 4 (sandbox: real JDK 25.0.5 + JavaFX SDK 12.0.2 from conda-forge, Xvfb headless; NO Maven, NO database, NO JDBC driver)
Tested and passing:
- Whole project (backend, console, GUI) compiles with `javac --release 25` against real JavaFX classes (JavaFX 12, not 25.0.2).
- `GuestsView.fxml`, `ReceptionistsView.fxml`, `MainLayout.fxml` load with the real FXMLLoader and bind their controllers (headless, software rendering).
- Search filtering (name, national ID, employee ID, no match, count label), row selection filling the form, New clearing the form, delete button enabled/disabled, model validation messages for a bad email / phone, the "cannot delete signed-in receptionist" guard, sidebar highlight for Receptionists / Guests / Dashboard. These used rows injected into the table, not rows read from a database.
NOT tested (no database or MySQL JDBC driver was available): loading the lists from MariaDB, adding, editing and deleting through the DAOs, duplicate checks against real data, the "has bookings" delete refusal, the last-receptionist guard, the delete confirmation dialog, `mvn` build with the real JavaFX 25.0.2 dependency, visual appearance (no screenshots were looked at), Scene Builder opening the new FXML files.
First thing to do on a real machine: `mvn clean compile`, `mvn javafx:run`, then try add / edit / delete / search on both screens.

### Phase 3 (earlier, unchanged)
Tested (in a sandbox with JDK 21 only): all FXML files are well-formed; every fx:id and onAction handler in each FXML has a matching @FXML member in its controller; every CSS style class used in the FXML exists in the CSS; the whole project (backend, console, GUI) compiles with javac 21 against hand-written JavaFX STUBS (this checks syntax/types only, not real JavaFX behaviour); `mvn -o validate`.
NOT tested: dependency download; compile with real JDK 25 + JavaFX; launching the app; FXML runtime loading; Scene Builder opening the files; CSS appearance; login against a live MySQL; dashboard numbers; navigation clicks; logout. The sandbox had no JavaFX, no MySQL, no JDK 25 and no Maven Central access.
First thing to do on a real machine: `mvn clean compile`, `mvn javafx:run`, log in with a receptionist email from the database and password admin123.

## Phase 4 - Guests & Receptionists (added)
New files:
- `gui/controller/GuestsController.java`, `gui/controller/ReceptionistsController.java`
- `gui/UserMessageException.java`, `gui/ErrorMessages.java` (friendly messages, no stack traces)
- `fxml/GuestsView.fxml`, `fxml/ReceptionistsView.fxml` (TableView on the left, form card on the right; Scene Builder style, fx:controller/fx:id/onAction)
Changed files: `MainLayout.fxml` (+ Receptionists button), `MainLayoutController.java` (+ `receptionistsButton`, `showReceptionists()`, `showView(...)`, Guests now opens GuestsView), `css/lokanda.css` (appended: `.form-card`, `.danger-button`, `.success-label`, table styling), `DAO/DatabaseConnection.java` (password changed to empty, owner-confirmed), `HANDOFF.md`.
No DAO, model, service, console or schema code was changed. No new SQL.
Behaviour:
- Table with sortable columns; search box filters in memory (name, email, phone, national ID / employee ID, numeric id); count label shows "x of y".
- Click a row to edit it in the form; "Add"/"Save Changes" button; "New ..." clears the form; "Delete ..." asks for confirmation.
- Fields are validated by the existing model classes (`Person`, `Guest`, `Receptionist`); their messages are shown in the form.
- Reuse of DAOs: `GuestDAO` (getAllGuests, addGuest, updateGuest, deleteGuest) and `ReceptionistDAO` (getAllReceptionists, getReceptionistById, addReceptionist, updateReceptionist, deleteReceptionist). All DB calls run in background `Task`s.
- Extra rules enforced in the controllers (not in the DAOs): duplicate email blocked for guests and receptionists; duplicate national ID (guests) / employee ID (receptionists, case-insensitive) blocked before the DB error; a receptionist cannot delete the account they are signed in with; the last receptionist cannot be deleted. Deleting someone who has bookings is refused by the existing DAO message.
- If the signed-in receptionist edits their own record, `Session` is updated; the "Signed in as ..." label in the top bar refreshes only after the next login.
- Receptionists still log in with the shared password (no per-receptionist password; new receptionists are added without one).

## Phase 5 - Rooms & Offers (added)
New files:
- `gui/controller/RoomsController.java` (replaces the empty, misspelled stub `RooomController.java`, which was deleted)
- `gui/controller/OfferController.java` (the existing empty stub was filled in; class name kept)
- `fxml/RoomsView.fxml`, `fxml/OffersView.fxml` (TableView on the left, form card on the right; same layout as Phase 4; Scene Builder style with fx:controller/fx:id/onAction)
  Changed files: `MainLayoutController.java` (Rooms and Offers now call `showView(...)` instead of `showPlaceholder(...)`), `css/lokanda.css` (appended a "Phase 5" block: text area, combo box, date picker, check box styling), `HANDOFF.md`.
  No DAO, model, service, console or schema code was changed. No new SQL.
  Behaviour:
- Rooms: table (ID, room number, type), search (number/type/id), add, edit, delete with confirmation. Reuses `RoomDAO` (getAllRooms, addRoom, updateRoom, deleteRoom). The `Room` model validates the fields. Duplicate room number (case-insensitive) is blocked in the controller before the DB error. Deleting a room with bookings is refused by the existing `RoomDAO.deleteRoom` message.
- Offers: table (ID, name, discount, start, end, status), search (name/description/status/id), add, edit, delete with confirmation. Reuses `OfferDAO` (getAllOffers, addOffer, updateOffer, deleteOffer). The `Offer` model validates the fields (name, description, discount 0-100, dates, start not after end). Duplicate offer name (case-insensitive) is blocked in the controller. Status column is computed in the controller: Disabled / Scheduled / Expired / Active now.
- Deleting an offer is NOT blocked by the DAO. The schema uses `ON DELETE SET NULL`, so past bookings keep their discount amount but lose the link to the offer. The confirmation dialog tells the receptionist this.
- All DB calls run in background `Task`s; errors are shown as friendly messages.
- NOT included: per-room availability / occupancy. There is no existing method that returns bookings per room that works on the real schema (`ReservationService` depends on the broken `BookingDAO.getAllBookings`, and `BookingSummary` has no room info). Room availability belongs to the Bookings phase.

### Phase 5 testing status (sandbox: Java 21 JRE only; NO javac, NO JavaFX, NO Maven, NO database)
Tested:
- All FXML files are well-formed XML.
- Every fx:id and onAction in `RoomsView.fxml` / `OffersView.fxml` has a matching member/handler in its controller (checked by script), and every style class used exists in the CSS.
  NOT tested: compiling (the code has never been compiled), loading the FXML with the real FXMLLoader, launching the app, any database operation (list/add/edit/delete, duplicate checks, the "has bookings" refusal), the delete dialogs, DatePicker/ComboBox behaviour, visual appearance, Scene Builder opening the new FXML files.
  First thing to do on a real machine: `mvn clean compile`, `mvn javafx:run`, then try add / edit / search / delete on Rooms and Offers.

## Known backend issues (found by inspection, not yet fixed)
1. `BookingDAO.getPackageId` queries `WHERE name = ?` but the column is `package_name`, and it converts names to `HALF_BOARD` while the table stores `Half Board`. `BookingDAO.addBooking` therefore fails on the supplied schema. The console avoids this with `console/service/ConsoleBookingRepository`. Fix in the Bookings phase.
2. `BookingDAO.getAllBookings()` (and so `ReservationService`, which calls it) throws `IllegalStateException("Cannot modify this booking")` as soon as the database contains a CANCELLED or COMPLETED booking: `mapBooking` builds the Booking with that status, then `Booking.setItems` refuses to modify it. Found by reading the code, not by running it. The dashboard works around it with `ConsoleBookingRepository.findAllSummaries()`. Fix in the Bookings phase.
3. (Fixed in Phase 7) `PaymentDAO.getAllPaymentRecords()` and `FeedbackDAO.getAllFeedbackRecords()` were added.
4. Login has no per-receptionist password (see Login section).
   Also: `person.email` has no unique constraint; Phase 4 checks duplicates only in the controllers. A bad legacy row (e.g. invalid phone) makes the models throw while the DAO maps the list, so the whole list fails to load with a generic message.
5. `ReservationService` caches rooms at construction.
6. Room has no price; package prices are hard-coded in the package classes.

## Phase 7 - Payments & Feedback (added)
New files:
- `model/payment/PaymentRecord.java`, `model/feedback/FeedbackRecord.java` (read-only records: the model + booking id + guest name; the `Payment`/`Feedback` models do not know their booking).
- `gui/controller/PaymentController.java` and `gui/controller/FeedbackController.java` (the existing empty stubs were filled in; class names kept).
- `fxml/PaymentsView.fxml`, `fxml/FeedbackView.fxml` (table left, form card right, same layout as Phases 4/5; fx:controller/fx:id/onAction).
Changed files:
- `DAO/PaymentDAO.java`: added `getAllPaymentRecords()` (JOIN payment-booking-person, newest first). Existing methods untouched.
- `DAO/FeedbackDAO.java`: added `getAllFeedbackRecords()` (same idea). Existing methods untouched.
- `gui/controller/MainLayoutController.java`: Payments and Feedback now call `showView(...)` instead of `showPlaceholder(...)`.
- `gui/controller/DashboardController.java` + `fxml/DashboardView.fxml`: a third row of 4 cards (see below).
- `HANDOFF.md`.
No schema change, no CSS change, no model/service/console change.
Payments behaviour:
- Table (ID, booking, guest, amount, method, status, date), all columns sortable (amount numerically, date chronologically); search by payment id, booking id, guest, method, status, amount, date.
- Click a row = details + edit form (booking shown but locked: the DAO cannot change it; the payment date is kept). New = clear form. Delete asks for confirmation (extra warning for COMPLETED payments).
- Saving a change to only the status calls `PaymentDAO.updatePaymentStatus`; any other change calls `updatePayment`.
- Rules (same as the console `PaymentScreen`), checked again in the background task with fresh data: no payment for a CANCELLED booking (cancelled bookings are not offered); a COMPLETED payment may not exceed the booking's remaining balance (booking total from `ConsoleBookingRepository.findSummaryById` = items minus discount, minus other COMPLETED payments; the payment being edited is excluded). PENDING and FAILED payments are not checked against the balance because they are not counted as paid (this is a decision of this phase, the console always records COMPLETED payments). Amount: > 0 (model), max 2 decimals. New payments default to status COMPLETED, date = now.
- Delete: the existing business logic has no restriction (the console deletes any payment after confirmation), so any payment can be deleted after confirmation.
Feedback behaviour:
- Table (ID, booking, guest, rating, comment, date), sortable, searchable (id, booking, guest, rating, comment, date). Details + edit in the form card; confirmation before delete.
- Rules (same as the console `FeedbackScreen`): only COMPLETED bookings, one feedback per booking (the booking list only offers completed bookings without feedback; checked again on save). Rating 1-5 and non-blank comment are validated by the `Feedback` model.
- Difference from the console: editing keeps the original created date (the console resets it to now).
Dashboard (third row of cards; each value comes from one call of `getAllPaymentRecords()` / `getAllFeedbackRecords()` in the existing background task):
- Revenue collected = sum of COMPLETED payments. Pending payments = sum of PENDING payments. FAILED payments are not counted. Payments recorded = number of payment rows. Average guest rating = average of all ratings with the review count.
- NOT shown: outstanding balance / unpaid total of bookings (it needs booking totals and payment matching and was judged not reliable enough).
All DB calls of both new screens and the dashboard run in background `Task`s.

### Phase 7 testing status
Sandbox for this phase: real JDK 25.0.5, JavaFX 11.0.11 (distro package, NOT 25.0.2), MariaDB 10.11.14 (NOT 10.4.32), MariaDB Connector/J 2.7.6 (NOT MySQL Connector/J 9.4.0), Xvfb headless; NO Maven. The sandbox database was created from `hotel_reservation.sql` and a few test rows (never the owner's database).
Tested and passing (automated harness, 65 checks + a 4-step navigation check; the harness is not part of the project):
- Whole project (backend, console, all GUI classes) compiles with `javac --release 25`.
- `PaymentsView.fxml`, `FeedbackView.fxml`, `DashboardView.fxml` load with the real FXMLLoader and bind their controllers; sidebar `showPayments()` / `showFeedback()` open them.
- Against the sandbox database, through the real controllers and DAOs: list, add (valid), add refused (amount above balance, fully paid booking, cancelled booking, bad amount, 3 decimals, missing method/booking, blank comment, missing rating, duplicate feedback, feedback on non-completed booking), edit amount/method, status-only update, delete with No and with Yes (dialog button clicked by the test), search (several fields, no match, count label), sorting by amount, dashboard revenue/pending/count/rating compared with SQL sums, existing dashboard numbers still load.
- Screenshots (Xvfb, software rendering) of Payments, Feedback and Dashboard were looked at: gold-and-white theme consistent.
NOT tested: MySQL Connector/J 9.4.0 and MariaDB 10.4.32 (SQL is plain JOIN/CONCAT/ORDER BY, but unverified there), JavaFX 25.0.2, `mvn` build, Scene Builder opening the new FXML files, concurrent use by two receptionists, large data volumes, the other screens (Guests, Receptionists, Rooms, Offers, Bookings) in this sandbox, login.
First thing to do on a real machine: `mvn clean compile`, `mvn javafx:run`, then try Payments, Feedback and the Dashboard cards. You need at least one non-cancelled booking for payments and one COMPLETED booking for feedback.

## Suggested next phases (not started)
(Guests & Receptionists: Phase 4; Rooms & Offers: Phase 5; Payments & Feedback: Phase 7) -> Bookings (rework of the existing screen + the two BookingDAO fixes) -> Polish/final test.
