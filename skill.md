# skill.md — Smart F&B POS: Developer Playbook

> Concrete commands, recipes, and checklists for working in this repo. The *rules* live in
> [CLAUDE.md](CLAUDE.md); this file is the *how-to*. Keep commands copy-paste runnable.
> Shell: PowerShell on Windows (primary). Use `;` to chain.

---

## 0. The Loop (do this for every task)

```
1. Read PRD section + CLAUDE.md + MEMORY.md.
2. Ambiguous? → AskUserQuestion (do NOT guess schema/money/auth/integrations).
3. Implement the REAL change (no mocks, production-ready).
4. CHECK ERRORS → fix until clean (commands below).
5. Update progress.md + MEMORY.md.
```

---

## 1. Backend (Java 21 + Spring Boot 3.x + Maven)

### Everyday commands
```powershell
mvn -q compile                 # fast: did it build? (run after EVERY edit)
mvn -q test                    # run unit tests (after logic changes)
mvn -q verify                  # full gate: compile + test + Spotless + Checkstyle + SpotBugs
mvn spring-boot:run            # run the app locally
mvn spotless:apply             # auto-fix formatting before committing
```

### Error-check after every edit (REQUIRED)
```powershell
mvn -q compile ; if ($?) { Write-Host "BUILD OK" }
```
If logic changed, also: `mvn -q test`. Do not proceed while red.

### Recipes
- **New feature module:** create package under `com.smartfnb.pos.<feature>` with
  `controller / service / repository / dto / entity`. Controller thin, service owns
  `@Transactional`, entity never leaves the boundary (map to DTO record).
- **New DB change:** add a Flyway migration `V<n>__<desc>.sql` under
  `src/main/resources/db/migration`. Never use `ddl-auto=update`. Then `mvn -q verify`.
- **New endpoint:** version under `/api/v1`, add Bean Validation on the request record,
  add `@PreAuthorize`, document via springdoc, map errors to `ProblemDetail`.
- **Money:** `BigDecimal` scale 2 HALF_UP; column `DECIMAL(19,4)`. Never float/double.
- **Async intake (PRD 1.3):** submit to `ThreadPoolTaskExecutor`, return queue number now,
  persist accepted intake first so a crash can replay it.

---

## 2. Frontend (React 18 + TypeScript strict + Vite)

### Everyday commands
```powershell
npm run dev            # Vite dev server
npm run typecheck      # tsc --noEmit (run after EVERY edit)
npm run lint           # ESLint
npm run build          # production build (must pass before "done")
npm test               # component/unit tests
```

### Error-check after every edit (REQUIRED)
```powershell
npm run typecheck ; if ($?) { npm run lint }
```

### Recipes
- **New component:** functional + typed props, single responsibility, co-locate test.
  No `any` (use `unknown` + narrow). Handle loading/error/empty for async views.
- **Server data:** TanStack Query + typed API client (generate from OpenAPI when available).
- **Cart math:** integer cents in logic; format only at render. Server is the authority on
  final totals — client preview must match server result.
- **Offline (PRD 4.5):** cache menu + queued orders in IndexedDB, connectivity checker,
  set `is_offline`, idempotent re-sync on reconnect.

---

## 3. Database (MySQL 8.0 + Flyway)

```powershell
# Apply / check migrations (via Maven plugin or app startup)
mvn -q flyway:info
mvn -q flyway:migrate
```
- Every schema change = a new versioned migration. Never hand-edit prod schema.
- InnoDB, utf8mb4, NOT NULL by default, FK constraints explicit.
- Index every FK + hot `WHERE`/`ORDER BY` column. Reservations: composite
  `(reservation_date, time_slot, assigned_table_id)`.
- Idempotent sync inserts: UNIQUE `idempotency_key`.

---

## 4. Realtime (STOMP WebSocket)

- Topics: `/topic/kitchen` (KDS), `/topic/tables` (floor status), `/topic/waitlist`.
- Never block on send. Frontend subscribes via SockJS/STOMP client.
- Bottleneck alerts (PRD 3.3): scheduled check compares `now - created_at` vs
  `target_prep_minutes`; on breach, flip ticket to urgent + fire supervisor webhook.

---

## 5. Security & RBAC

- Roles: `ADMIN`, `CASHIER`, `WAITER`, `KITCHEN`, `CUSTOMER`.
- `@PreAuthorize` on every protected method; deny-by-default.
- Reporting/analytics endpoints → `ADMIN` only.
- Customer QR JWT is scoped to one table session token (validates physical presence).
- Never trust client for role/price — re-verify server-side.
- Verify webhook signatures for delivery aggregators & payment gateways.

---

## 6. When to use AskUserQuestion (don't guess)

Ask before building when facing:
- Schema shape or relationship that isn't fully specified.
- Money rules: tax %, service charge %, rounding, currency, multi-currency.
- Auth/permission edge cases beyond the role table.
- External integrations: which payment gateway, SMS/WhatsApp provider, delivery aggregators,
  and their real webhook schemas.
- Anything hard to reverse (data migrations, deletions, public endpoints).

See open questions in [MEMORY.md](MEMORY.md).

---

## 7. Definition of Done (quick checklist)

- [ ] `mvn -q verify` green (BE) / `npm run typecheck && npm run lint && npm run build` green (FE).
- [ ] No mocks/fake data in runtime; real implementation.
- [ ] Inputs validated, errors handled, tests updated.
- [ ] DB via Flyway; entities mapped to DTOs; RBAC applied; money correct.
- [ ] [progress.md](progress.md) + [MEMORY.md](MEMORY.md) updated.

---

## 8. Quick reference

| Need | Go to |
|------|-------|
| Coding rules / constitution | [CLAUDE.md](CLAUDE.md) |
| Decisions & invariants | [MEMORY.md](MEMORY.md) |
| What's done / next | [progress.md](progress.md) |
| Granular tasks & user flows | [task.md](task.md) |
| **Install MySQL (beginner guide)** | [docs/mysql-setup-guide.md](docs/mysql-setup-guide.md) |
| **Install Java/Maven toolchain** | [docs/backend-toolchain-setup.md](docs/backend-toolchain-setup.md) |
| Feature spec | [smart_fnb_pos_prd.md](smart_fnb_pos_prd.md) |
