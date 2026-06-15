# Deploy & Run — Smart F&B POS

The app ships as **one executable JAR**: the Spring Boot backend serves the REST API **and**
the built React frontend from the same origin (`http://localhost:8080`). No CORS, one process.

## Prerequisites

- **JDK 17** on `PATH` (`java -version` → 17).
- **MySQL 8.0** running with the project database. One-time setup (see
  [docs/mysql-setup-guide.md](docs/mysql-setup-guide.md)):
  - database `smartfnb_pos`, user `smartfnb_app@localhost`.
- Environment variable **`DB_PASSWORD`** = the `smartfnb_app` password.

## Run the production build (recommended)

```powershell
$env:DB_PASSWORD = "your-smartfnb_app-password"
java -jar "backend\target\pos-0.0.1-SNAPSHOT.jar"
```

Then open **http://localhost:8080**. API is under `/api/v1`, Swagger at `/swagger-ui.html`.

> The JAR already contains the compiled frontend. Flyway applies any new DB migrations on start.

## Open it on a phone (same Wi-Fi)

1. Find your PC's LAN IP: `ipconfig` → IPv4 address (e.g. `192.168.1.20`).
2. On the phone's browser: `http://192.168.1.20:8080`.
3. If it doesn't load, allow Java through Windows Firewall (a prompt usually appears on first run),
   or add an inbound rule for TCP 8080.

The UI is responsive (10" tablet, desktop terminal, and mobile).

## Rebuild after code changes

Use the helper script (builds frontend → bakes it into the backend → packages the JAR):

```powershell
powershell -ExecutionPolicy Bypass -File scripts\build.ps1
```

Or manually:

```powershell
npm --prefix frontend run build
# copy frontend\dist\* into backend\src\main\resources\static\  (replace contents)
& "C:\tools\apache-maven-3.9.9\bin\mvn.cmd" -f backend\pom.xml -DskipTests package
```

## Development mode (hot reload)

Run backend and frontend separately; the Vite dev server proxies `/api` and `/ws` to the backend.

```powershell
# Terminal 1 — backend
$env:DB_PASSWORD = "..."; & "C:\tools\apache-maven-3.9.9\bin\mvn.cmd" -f backend\pom.xml spring-boot:run

# Terminal 2 — frontend (http://localhost:5173, also exposed on your LAN IP)
npm --prefix frontend run dev
```

## Configuration

`backend/src/main/resources/application.yml`:

- `pos.pricing.service-charge-rate` (default `0.10`), `pos.pricing.tax-rate` (default `0.06`),
  `pos.pricing.currency` (default `MYR`) — **confirm these with the business.**
- `spring.datasource.*` — DB host/credentials (password via `DB_PASSWORD`).

## Known limitations (see progress.md / task.md)

- **No authentication yet** (RBAC/JWT is the next task) — endpoints are currently open.
- **Card/QR payments are simulated** (`MockPaymentGateway`) per project decision; cash is real.
- Built so far: Menu, Orders, Payments. KDS, reservations, inventory, delivery, offline sync,
  split bills, and receipts are not yet implemented.
