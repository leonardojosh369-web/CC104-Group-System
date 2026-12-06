# RoomSync — Boarding House Management

A browser-based RoomSync implementation built with Java 17, Spring Boot, Maven, HTML, CSS, JavaScript, REST endpoints, and JSON-file persistence. It does not use SQL or an external database.

## Features included

- Session-based administrator login; optional BCrypt password hash support through `ADMIN_PASSWORD_HASH`.
- Responsive workspace with Overview, Tenants, Rooms, Rentals, Payments, Due Dates, Reports, Reservation Queue, Calendar, Rental History, Activity Log, Checkout Records, and Settings.
- Dashboard metrics and charts calculated from persisted tenant, room, rental, payment, and activity records.
- Room cards with configurable monthly rates and occupancy details.
- Reservation preferences let applicants choose Solo room (Solo Bedroom, Studio Type Room, or Apartment) or Shared room (Shared Bedroom or Shared Studio Type Room). Available matching room suggestions are shown, and queue assignment enforces the selected room type.
- Tenant registration resolves the selected room's rate on the server, creates the rental record, and marks the room occupied. The agreed tenant/rental rate is stored separately from the room's future configured rate.
- Prevents assignment to a room that is not available.
- Payment amount validation, outstanding-balance and due-date views, report printing, and CSV export.
- Rental checkout updates tenant and room status and adds history/checkout records.
- JSON files are initialized safely when absent and updated using temporary files plus atomic replacement where supported.
- Health endpoint: `/api/health`.
- Original Swing source files retained under `original-swing/` for reference.

## Run locally

Requirements: Java 17+ and Maven 3.9+.

```bash
# macOS/Linux
export ADMIN_USER=admin
export ADMIN_PASSWORD='set-a-long-unique-password'
export DATA_DIR='./data'
mvn spring-boot:run
```

Windows PowerShell:

```powershell
$env:ADMIN_USER='admin'
$env:ADMIN_PASSWORD='set-a-long-unique-password'
$env:DATA_DIR='./data'
mvn spring-boot:run
```

Open `http://localhost:8080`. The local fallback credentials are `admin` / `change-this-password`; change them before exposing the application. The application creates JSON files for tenants, rooms, rentals, payments, reservations, activity, history, and checkouts under `DATA_DIR`.

## Optional BCrypt password hash

The application accepts a BCrypt hash in `ADMIN_PASSWORD_HASH` for the initial administrator credential. You can also change the administrator password in **Settings**; the new password is stored as a BCrypt hash in `settings.json` under `DATA_DIR`. Never commit credentials or tenant records. On Render Free, this password hash is ephemeral too and may be reset to the configured `ADMIN_PASSWORD` after an instance replacement.

## Deploy on Render Free

1. Push this project to a Git repository.
2. In Render, create a Blueprint from that repository and use the included `render.yaml`.
3. Set a strong `ADMIN_PASSWORD` secret when prompted. Keep the repository private if it contains any non-public project material.
4. Deploy and open the generated Render URL.
5. Verify `/api/health`, then sign in with your configured administrator credentials.

**Important Render free-tier storage limitation:** the blueprint intentionally uses the free plan and does not provision a paid persistent disk. `DATA_DIR` is set to `/tmp/roomsync-data`, which is ephemeral. JSON records can be lost when the free service restarts, sleeps, is redeployed, or its instance is replaced. Export/backup data regularly. Durable JSON storage requires a hosting environment with persistent storage; this project does not silently add paid Render resources.

## Data format and backups

Each module is stored as a JSON array in its own file. Back up the entire `DATA_DIR` directory while the application is stopped or after copying a consistent snapshot. This is designed for a small school demonstration/single application instance, not heavy concurrent multi-instance production workloads.

## Security and deployment notes

- Set `ADMIN_PASSWORD` to a unique secret; do not rely on the local fallback.
- Use HTTPS in production. Render terminates HTTPS at its edge.
- Session cookies are HTTP-only and SameSite=Lax. Set `COOKIE_SECURE=true` when serving directly behind HTTPS in an environment where secure cookies are appropriate.
- For a real multi-user production system, add individual accounts, roles, CSRF protection, rate limiting, password reset, and stronger audit controls.
- Tenant personal information is stored in plain JSON files. Restrict filesystem access and do not commit real tenant data.

## Original Swing functionality and scope

The supplied Swing source contains tenants, rooms, rental/check-in/check-out workflows, payments and due-date monitoring, reports, calendar scheduling, a FIFO reservation queue, rental history, activity logging, and animated panel transitions. The web interface retains corresponding modules and reproduces slide-based panel changes, modal transitions, hover feedback, and responsive navigation. Swing-specific widgets and mouse interactions are reimplemented as browser layouts and controls rather than copied literally.

The source archives do not include a formal requirements/test specification or a populated production data export. Existing desktop in-memory seed records are not imported; the web JSON store starts empty. The original Swing code is preserved in `original-swing/` as the reference implementation. Some advanced original calculations (notably checkout settlement formulas, recurring payment generation, and calendar event editing) require additional parity testing against the desktop behavior before claiming exact equivalence. The web version includes checkout status/history updates and a calendar view for move-ins and payment due dates, but does not claim a complete port of every Swing-specific workflow.

## Build and test

```bash
mvn -B clean package
java -jar target/roomsync-web-1.0.0.jar
```

The health endpoint can be checked with:

```bash
curl http://localhost:8080/api/health
```

## Tenant and rental panel separation

The Tenants panel now stores personal/contact details only. Room assignment, monthly rent, deposits, initial payments, move-in dates, and contract dates are managed in Rentals. Existing tenant JSON properties are retained for backward compatibility; editing a tenant merges changed profile fields into the existing record instead of replacing the record and deleting older fields. New tenant profiles are created with the `Registered` status and can then be selected when creating a rental.

The ZIP intentionally does not contain the live deployment's JSON records. Existing room and tenant data live in the server's configured `DATA_DIR`; back up the deployed data before redeploying, especially when using Render Free because its filesystem is ephemeral.


### Sample room inventory
On a fresh installation, RoomSync automatically creates 10 sample rooms (2 each of Solo Bedroom, Shared Bedroom, Dormitory, Studio Type Room, and Apartment). They are all marked Available with zero occupants so they can be used for testing. Existing `rooms.json` files are never overwritten; existing room and tenant data is preserved.

### Room preference workflow
When creating a reservation, choose either **Solo room** or **Shared room**. Solo applicants can select Solo Bedroom, Studio Type Room, or Apartment. Shared applicants can select Shared Bedroom or Shared Studio Type Room. RoomSync displays available rooms matching the selected type and only allows the FIFO queue assignment to use a matching room. If no matching room is available, the applicant remains waiting rather than being assigned an unsuitable room.

The default sample inventory contains two rooms for each of the five preference types. This seed inventory is created only when `rooms.json` does not exist; existing room records are not overwritten.


## Additional management features

- Maintenance module for repair requests, priorities, assignment, costs, and completion status.
- Expenses module for utilities, supplies, cleaning, maintenance, and other operating costs.
- Reports include recorded expenses and a simple net cash-flow figure (collections less recorded expenses).
- Rental records can generate a printable agreement draft for review and signatures.
- Settings includes a JSON data-backup download (password hashes and administrator settings are intentionally excluded).
- Room inventory starts with 20 sample rooms on a fresh installation. Existing installations can use **Ensure 20 sample rooms**; it only adds missing sample room numbers and does not overwrite existing rooms.

The sample inventory includes Solo Bedroom, Studio Type Room, Apartment, Shared Bedroom, Shared Studio Type Room, and Dormitory. Rates are demonstration values in Philippine pesos and should be adjusted to the actual property.
