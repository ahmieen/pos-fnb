# MEMORY.md — Smart F&B POS: Durable Project Memory

> Long-lived facts, decisions, and constraints that are **not** derivable from the code
> alone. Read this at the start of every session. Append new durable decisions here as
> they are made. Keep it factual and dated. Rules of *how* to code live in [CLAUDE.md](CLAUDE.md).

---

## Locked Decisions (2026-06-15)

| Topic            | Decision                          | Rationale                                        |
|------------------|-----------------------------------|--------------------------------------------------|
| Frontend         | React 18 + TypeScript (strict)    | Component-driven, best fit for POS/tablet + QR.  |
| Backend language | Java 17 (LTS)                     | Already installed on dev machine; LTS; records, sealed types, pattern matching. (Was Java 21; switched 2026-06-15 — virtual threads N/A.) |
| Backend build    | Maven (via `mvnw` wrapper)        | No global install needed; version pinned per-project. |
| Framework        | Spring Boot 3.x                   | Per PRD.                                          |
| Database         | MySQL 8.0 + Flyway                | Per PRD; migrations versioned, never ddl-update.  |
| Concurrency      | In-process: `ThreadPoolTaskExecutor` + STOMP WebSocket | No Redis dependency yet; abstracted for later swap. |
| Realtime         | Spring WebSocket / STOMP (SockJS) | KDS `/topic/kitchen`, live table status.         |

> These were chosen via `AskUserQuestion` on 2026-06-15. Revisit only with explicit user sign-off.

### Dev machine toolchain (verified 2026-06-15)

| Tool | State | Note |
|------|-------|------|
| Java | **17.0.12** (`C:\Program Files\Java\jdk-17`, `JAVA_HOME` set) | Matches stack. No JDK 21. |
| Maven | **3.9.9** — `C:\tools\apache-maven-3.9.9\bin\mvn.cmd` | Portable install (NOT on global PATH — use full path or add it). Backend compiles & runs. |
| Node / npm | **22.19.0 / 11.6.0** | Frontend builds + verifies green. |
| MySQL | **8.0 running** (Windows service `MySQL80`, port 3306) | DB `smartfnb_pos` + user `smartfnb_app@localhost` provisioned (utf8mb4). |
| Git | 2.53 present | Repo not yet `git init`'d. |
| Docker | not installed | — |

> **Secrets:** the `smartfnb_app` password is stored ONLY in env var `DB_PASSWORD`
> (set permanently via `setx`), never in the repo. To run the backend:
> `$env:JAVA_HOME="C:\Program Files\Java\jdk-17"; $env:DB_PASSWORD=<pwd>;`
> `& "C:\tools\apache-maven-3.9.9\bin\mvn.cmd" -f backend\pom.xml spring-boot:run`.

---

## Sanctioned Exception — Payment Gateway is MOCKED (user decision 2026-06-15)

- **Card/QR payment uses a simulated `MockPaymentGateway`**, not a real provider (Stripe/Adyen/
  DuitNow). This OVERRIDES the "no mock-ups" rule **for the external gateway only**, per explicit
  user instruction. It sits behind a `PaymentGateway` interface so a real impl can replace it.
- **Cash payment is REAL** (amount_due/tendered/change, persisted, audited).
- The `PENDING_PAYMENT → SUCCESS/FAILED/CANCELLED` state machine and `transactions` table are real.
- Everything else stays under the no-mock rule below.

---

## Hard Constraints (never violate)

- **No mock-ups / no fake data** in any runtime path. Real DB, real services only.
- **Money** = `BigDecimal(scale 2, HALF_UP)` / integer cents; columns `DECIMAL(19,4)`.
  Never `float`/`double`.
- **Check errors after every edit** (compile/lint/type/test) before declaring done.
- **Every edit production-ready.** No leftover stubs, dead code, or "fix later".
- **Ask, don't guess** on schema, money, auth, or external integrations (`AskUserQuestion`).
- **Transaction IDs** are non-sequential + time-sortable (UUIDv7 / Snowflake), per PRD 1.2.

---

## Architectural Invariants (from PRD)

- **Order intake is async + crash-safe** (PRD 1.3): acknowledge with a queue number
  immediately; persist accepted intake before async DB worker processes it. No sync DB
  write on the request thread.
- **Reservations use pessimistic row locks** (`SELECT … FOR UPDATE`) → zero double-booking (PRD 1.6).
- **Split bills must reconcile exactly**: Σ(sub-bills) == parent total before any sub-bill
  completes (PRD 1.5).
- **Recipe inventory deduction is transactional** on order completion; below-reorder flags
  fire a management notification (PRD 4.2).
- **Payment state machine**: `PENDING_PAYMENT → SUCCESS/FAILED/CANCELLED`, gateway callback
  verified async before receipt finalization (PRD 4.3).
- **Table state machine**: `EMPTY → OCCUPIED → ORDERED → BILL_REQUESTED → CLEANING → EMPTY`;
  illegal transitions rejected (PRD 2.1). `BILL_REQUESTED→CLEANING` triggers waitlist eval (PRD 2.2).
- **Course pacing** (PRD 3.2): hold short prep items so they finish aligned with long items
  on the same ticket; route by station (bar/cold/grill).
- **Offline sync** (PRD 4.5): IndexedDB cache, `is_offline` flag, idempotent bulk re-sync
  via UNIQUE `idempotency_key` — zero duplicate rows.

---

## Roles (RBAC)

`ADMIN` (all + reporting) · `CASHIER` (orders/payments/receipts/split) ·
`WAITER` (floor/tables/orders/reservations/waitlist) · `KITCHEN` (KDS only) ·
`CUSTOMER` (token-scoped QR self-order for one table session).
Deny-by-default; reporting endpoints are ADMIN-only.

---

## Receipt JSON Contract (PRD 1.4 — 80mm thermal)

```
restaurant_name, branch_location, tax_id,
transaction_id, timestamp, cashier_id,
line_items: [{ item_name, quantity, unit_price, total_price }],
subtotal, service_charge, tax_amount, grand_total,
payment_method, payment_received, payment_balance
```

---

## Open Questions / To Confirm Later

- External gateway provider(s) for cards & local QR (Stripe/Adyen vs DuitNow/TNG) — confirm
  before building PRD 4.3 integration.
- SMS/WhatsApp provider for waitlist notifications (Twilio vs WhatsApp Business) — PRD 2.2.
- Delivery aggregators to support first (GrabFood / Foodpanda) and their real webhook schemas — PRD 4.1.
- Tax & service-charge rates / rules (region-specific) — needed for cart + receipt math.
- Whether multi-branch (multi-tenant) is in scope for v1.

> When any of these is decided, move it into "Locked Decisions" with a date.

---

## Conventions

- API base: `/api/v1`. Webhooks: `/api/v1/orders/webhook/{provider}`.
- Realtime topics: `/topic/kitchen`, `/topic/tables`, `/topic/waitlist`.
- Public QR route: `/order?table={code}&token={secure_hash}`.
- Package root: `com.smartfnb.pos`. Feature-first packages (see [CLAUDE.md](CLAUDE.md) §3).
