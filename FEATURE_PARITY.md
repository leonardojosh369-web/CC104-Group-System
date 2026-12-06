# RoomSync source review and feature parity

## Source archives inspected

- `zi.zip`: 19 Java Swing source files, including `Models.java`, `DataStore.java`, `Tenants.java`, `Rooms.java`, `RentalsCheckInOut.java`, `PaymentsDueDates.java`, `CalendarQueue.java`, `Reports.java`, `RentalHistoryActivityLog.java`, `TransitionPane.java`, and the application shell/login files.
- `RoomSync-Transitions-Fixed.zip`: Spring Boot web starter, static browser frontend, JSON store, deployment files, and a copy of the original Swing sources under `original-swing/`.

The `original-swing/` directory is retained intact in this regenerated project as the reference implementation.

## Original areas represented in the web application

| Original area | Web implementation |
|---|---|
| Overview | Live dashboard totals, income by month, occupancy, recent tenants/payments/activity, outstanding dues |
| Tenants | Tenant CRUD, search, contact/address/emergency fields, room assignment, server-populated monthly rent, status, edit and protected delete |
| Rooms | Room cards, type/capacity/occupants/status, configurable monthly rate, edit/delete safeguards |
| Rentals and check-in | Rental list, new check-in workflow, room and tenant selection, backend rate lookup, deposit/initial payment, active rental records |
| Check-out | Active rental check-out, outstanding balance calculation, damages, deposit refund calculation, room release, checkout record and rental history |
| Payments | Payment CRUD, amount validation, partial payment support, status calculation, printable receipts |
| Due-date monitoring | Outstanding and overdue payment list with tenant/room/date/balance and search |
| Reports | Collections, payment history, occupancy, tenant and outstanding-balance reports; CSV export and browser print |
| Calendar | Monthly calendar with tenant move-in and payment due events |
| Reservation queue | Reservation CRUD and FIFO serve-next workflow assigning an available room |
| Rental history | Historical rental records, including duration and collected amount at checkout |
| Activity log | Timestamped create/update/delete, assignment, check-in, check-out and payment activity entries |
| Transitions | Browser slide transitions modeled on the original Swing `TransitionPane`'s horizontal 380ms page movement; modal, hover and responsive navigation effects |

## Deliberate web adaptations and limitations

- Swing JTable, JComboBox, JOptionPane, card layouts, and mouse listeners are replaced with browser tables, forms, dialogs/confirmations, responsive cards, and HTML controls.
- The original Swing in-memory demo seed data is not migrated. The JSON store starts empty so no fabricated tenant or payment records are introduced.
- The original queue is retained as a FIFO reservation list. The browser's serve-next action selects the first `Waiting` record and requires an available room.
- Calendar rendering currently shows the current month and highlights move-in and payment due events. The original monthly/weekly/daily view switching and event-editing dialog are not fully reproduced.
- Checkout includes the original deposit less outstanding balance and damages refund calculation, but the browser prompts for damages and uses a default `Good` room condition; it does not yet reproduce every Swing checkout dialog and settlement presentation detail.
- Due-date monitoring is driven by recorded payment rows. It does not synthesize recurring monthly invoices for tenants who have no payment record yet.
- Reports provide the requested record-based summaries and CSV/print output, but do not replicate every original Swing sorting choice and custom table renderer.
- Password changes are persisted as BCrypt hashes in `settings.json`; on Render Free this file is ephemeral with the rest of `DATA_DIR` and can be lost on instance replacement.
- Exact behavioral parity cannot be certified from the supplied source alone because no acceptance tests, production JSON export, or expected-output fixtures were included.

## Validation performed in this delivery environment

- Inspected both ZIP archives and compared their included Swing source copies.
- Confirmed frontend JavaScript parses with `node --check`.
- Checked Maven POM XML structure, source/resource paths, and archive integrity.
- Maven compilation and live endpoint/browser integration tests were not run because Maven and Docker are not installed in the execution environment. The project includes the standard Maven build command for local or CI verification.
