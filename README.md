# RoomSync Web (database-free conversion starter)

This project is a browser-based foundation for the uploaded RoomSync Java Swing application. It replaces the desktop window with HTML/CSS/JavaScript and provides a Java Spring Boot API with JSON-file persistence. It does **not** use SQL or another database.

## Included in this first web conversion

- Browser login and session-based access control.
- Responsive dashboard and navigation.
- CRUD screens for tenants, rooms, rentals, payments, reservations, history, checkouts, and activity.
- JSON files stored in `DATA_DIR`.
- Atomic file replacement and in-process locking for writes.
- Render Docker deployment blueprint with a persistent disk.

## Important scope note

This is a functional web starter that recreates the main data-management areas, not a line-for-line port of every Swing workflow. The original desktop project has custom calculations, validation, queue behavior, reports, and seeded sample data. Those business rules still need to be ported and tested module by module before treating this as a production replacement. This web starter starts with empty JSON files; it does not import desktop in-memory sample data.

## Run locally

Requirements: Java 17+ and Maven 3.9+.

```bash
mvn spring-boot:run
```

Open http://localhost:8080

Default local login:
- Username: `admin`
- Password: `change-this-password`

Change the password before exposing the app to anyone:

**Windows PowerShell**
```powershell
$env:ADMIN_USER="admin"
$env:ADMIN_PASSWORD="Use-A-Long-Unique-Password"
$env:DATA_DIR="./data"
mvn spring-boot:run
```

**macOS/Linux**
```bash
export ADMIN_USER=admin
export ADMIN_PASSWORD='Use-A-Long-Unique-Password'
export DATA_DIR=./data
mvn spring-boot:run
```

Data is written to one JSON file per module:
`tenants.json`, `rooms.json`, `rentals.json`, `payments.json`, `reservations.json`, `history.json`, `checkouts.json`, and `activity.json`.

## Deploy to Render

1. Create a private GitHub repository and upload this project.
2. In Render, choose **New > Blueprint** and connect that repository.
3. Render reads `render.yaml`; set a strong, unique value for `ADMIN_PASSWORD` when prompted.
4. Deploy and wait for the service to become live.
5. Open the generated `https://...onrender.com` URL and sign in.

The blueprint uses a paid persistent disk mounted at `/var/data`. Do not use an ephemeral filesystem for JSON records: data may be lost on redeploy/restart. Keep a separate backup of the JSON files.

## Multiple-user / production cautions

- Everyone signs into the same shared admin account in this initial starter. Do not share it publicly. Individual user accounts and role permissions are a required next step for a multi-user production rollout.
- JSON file storage is suitable for a small single-instance project, not heavy concurrent writes or multiple server instances. The current lock protects writes only inside one running application instance.
- Add HTTPS (Render provides it), strong secrets, regular backups, audit trails, validation, CSRF protection, rate limiting, and per-user authorization before production use.
- Avoid storing highly sensitive personal information unless the project has an approved security and privacy plan.

## Original Swing sources

The original `.java` files are included in `original-swing/` for reference while porting remaining rules.
