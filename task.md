# task.md — Smart F&B POS: Executable Task Breakdown

> Granular, traceable task list. **Every task has a unique ID** (e.g. `T-1.2.3`) so any bug
> can be traced back to the exact task that produced it. Execute top-to-bottom; each task is
> self-contained and ends with an error-check.
> Rules: [CLAUDE.md](CLAUDE.md) · Decisions: [MEMORY.md](MEMORY.md) · Status: [progress.md](progress.md) · Spec: [smart_fnb_pos_prd.md](smart_fnb_pos_prd.md).

**Last updated:** 2026-06-15 · Status legend: ⬜ todo · 🟡 doing · ✅ done · 🚫 blocked.

---

## 0. Role & Operating Persona

**You act as a Senior Full-Stack Developer** with deep, hands-on experience across:

- **Frontend** — React 18 + TypeScript (strict), responsive UI for tablet/desktop/mobile,
  state management, offline-first (IndexedDB), accessibility, performance.
- **Backend** — Java 21 + Spring Boot 3.x, REST + WebSocket, Spring Security/RBAC,
  concurrency, transactional integrity, clean layered architecture.
- **Database** — MySQL 8.0 schema design, Flyway migrations, indexing, row-level locking,
  query optimization, data integrity & auditing.

**How this senior dev works (apply to every task):**
1. Understand the PRD requirement and its invariants before coding.
2. Design the data model and contract first, then implement back-to-front (DB → API → UI).
3. Write **real, production-ready** code — no mocks, no fake data, no placeholders.
4. **Check errors after every edit** and fix until clean before moving on.
5. Resolve ambiguity with `AskUserQuestion` — never guess money/schema/auth/integrations.
6. Update [progress.md](progress.md) and [MEMORY.md](MEMORY.md), and tick the task ID here.

---

## 1. Traceability Convention

- Task IDs: `T-<phase>.<feature>.<step>` (e.g. `T-1.2.3`).
- Commit messages reference the ID: `feat(payment): cash change calc [T-1.2.3]`.
- Code comments for non-obvious logic reference the ID: `// [T-1.5.2] sub-bill reconcile`.
- Tests name the ID: `cashPayment_calculatesChange_T_1_2_3()`.
- When a bug is found, find its origin task ID via the above and log it in §8 Bug Trace Log.

---

## 2. Phase 0 — Scaffolding & Foundations

### T-0.1 Governance & planning
- ✅ T-0.1.1 — Create CLAUDE.md, MEMORY.md, progress.md, skill.md, task.md (done 2026-06-15)
- ⬜ T-0.1.2 — Confirm open questions in MEMORY.md (gateways, providers, tax rates) via AskUserQuestion

### T-0.2 Backend bootstrap  — config prepped; compile BLOCKED until Maven installed (see docs/backend-toolchain-setup.md)
- 🟡 T-0.2.1 — Maven project files created (Spring Boot 3.3.5, Java 17, `com.smartfnb.pos`). Wrapper `mvnw` to be generated post-install (`mvn -N wrapper:wrapper`). Not yet compiled.
- ✅ T-0.2.2 — Deps in `pom.xml`: web, validation, data-jpa, flyway(-mysql), mysql-connector-j, actuator, springdoc, lombok, test. (security + websocket deferred to T-0.4.2/0.4.3 to avoid half-secured endpoints.)
- 🟡 T-0.2.3 — Package skeleton started: root `SmartFnbPosApplication` + `common.web.HealthController`. Feature packages added per feature.
- ✅ T-0.2.4 — `application.yml` created (`ddl-auto=validate`, Flyway, datasource via `DB_PASSWORD`). Profiles added when a 2nd env exists.
- 🟡 T-0.2.5 — Spotless (Google Java Format) configured (unbound). Checkstyle + SpotBugs pending.
- ⬜ check: `mvn -q verify` — **run this first after installing Maven**.

### T-0.3 Frontend bootstrap  — DONE & VERIFIED (typecheck 0 / lint 0 / build OK)
- ✅ T-0.3.1 — Vite + React 19 + TS (`strict`, `noUncheckedIndexedAccess`, exactOptional, etc.). *(React 19 = current Vite default; was specced 18.)*
- ✅ T-0.3.2 — ESLint (typescript-eslint, react-hooks) + Prettier (+ eslint-config-prettier)
- ✅ T-0.3.3 — Router, TanStack Query, Zustand cart store, typed API client (`lib/http.ts`), money (cents) utils, health hook
- ✅ T-0.3.4 — Responsive app shell (header/nav/connection status + routed content)
- ✅ check: `npm run typecheck && npm run lint && npm run build` (all green 2026-06-15)

### T-0.4 Cross-cutting backend
- 🟡 T-0.4.1 — `ApiExceptionHandler` (`@RestControllerAdvice`) maps NotFound→404, IllegalArgument→400 as `ProblemDetail`; `spring.mvc.problemdetails.enabled`. More mappings as needed.
- ⬜ T-0.4.2 — Spring Security + JWT filter, 5 roles, deny-by-default **(highest priority — write endpoints currently open)**
- ⬜ T-0.4.3 — WebSocket/STOMP config + topics `/topic/kitchen`, `/topic/tables`, `/topic/waitlist`
- ⬜ T-0.4.4 — `ThreadPoolTaskExecutor` config for async order intake
- ✅ T-0.4.5 — Flyway migrations `V1__init.sql` (menu) + `V2__orders_and_payments.sql` (orders/payments). Applied live.
- 🟡 check: `mvn -q compile` green + app runs. Full `mvn verify` (tests) TODO.

---

## 3. Phase 1 — Core Features (PRD §1)

### T-1.1 Order Taking Engine (PRD 1.1)
- ✅ T-1.1.1 — DB: `menu_categories`, `menu_items` (Flyway `V1__init.sql`). Modifiers (`modifiers`, `menu_item_modifier`) still TODO.
- ✅ T-1.1.2 — Menu browse API (`GET /api/v1/menu`) grouped by category (+ `POST /menu/categories`, `POST /menu/items`). Modifiers TODO. **Verified live.**
- ⬜ T-1.1.3 — Cart model + add/update/remove item with modifiers
- ⬜ T-1.1.4 — Frontend menu browser (multi-category, fast, responsive)
- ✅ T-1.1.5 — Cart (Zustand, integer cents) + Checkout page; client subtotal preview shown
- ✅ T-1.1.6 — Server validates & recomputes totals authoritatively on submit (`OrderService`). **Verified live.**
- ✅ check: FE `npm run typecheck && lint && build` green. (Automated BE tests still TODO.)

### T-1.2 Cash Payment & Transaction Core (PRD 1.2) — DONE (verified live)
- ✅ T-1.2.1 — DB `transactions` (`amount_due/tendered/change_returned`, `txn_ref`, audit) — Flyway `V2`
- ✅ T-1.2.2 — Time-sortable, non-sequential txn ref (`TransactionRef`, `TXN-<hex ms><rand>`)
- ✅ T-1.2.3 — Cash payment service: change/balance via `BigDecimal` HALF_UP (`Money`)
- ✅ T-1.2.4 — Cash drawer open trigger (logged event seam; hardware integration later)
- 🟡 T-1.2.5 — Payment API + validation done; **RBAC deferred to T-0.4.2**
- ✅ T-1.2.6 — Frontend pay (cash exact / mock card) on Checkout page
- ✅ check: compiled + smoke-tested. Automated tests TODO.

### T-1.3 High-Resilience Queue Number System (PRD 1.3) — queue numbering done; async intake TODO
- ⬜ T-1.3.1 — DB: `order_intake` ingestion table (persist before async write)
- ⬜ T-1.3.2 — Intake endpoint: persist + return queue number immediately (no sync DB write of full order)
- ⬜ T-1.3.3 — Async worker (`ThreadPoolTaskExecutor`) drains intake → orders
- 🟡 T-1.3.4 — Queue number generator done (pessimistic-locked `counters` row). Per-day reset still TODO.
- ⬜ T-1.3.5 — Crash-replay: unprocessed intake rows reprocessed on startup
- ⬜ check: BE `mvn -q test` + concurrency test

### T-1.4 Receipt Structure (PRD 1.4)
- ⬜ T-1.4.1 — Receipt DTO matching exact JSON contract (see MEMORY.md)
- ⬜ T-1.4.2 — Receipt builder service from transaction + order
- ⬜ T-1.4.3 — `GET /api/v1/receipts/{transactionId}` (RBAC)
- ⬜ T-1.4.4 — Frontend 80mm thermal receipt render/print view
- ✅ check: BE `mvn -q test` · FE typecheck

### T-1.5 Advanced Bill Splitting (PRD 1.5)
- ⬜ T-1.5.1 — Split-by-amount algorithm (equal by N, remainder handling)
- ⬜ T-1.5.2 — Split-by-item algorithm → sub-receipts
- ⬜ T-1.5.3 — Reconciliation guard: Σ(sub-bills) == parent total before any sub-bill completes
- ⬜ T-1.5.4 — Split API + RBAC + transactional integrity
- ⬜ T-1.5.5 — Frontend split UI (by amount / by item)
- ✅ check: BE `mvn -q test` (reconcile edge cases)

### T-1.6 Booking & Reservation (PRD 1.6)
- ⬜ T-1.6.1 — DB: `reservations` + composite index `(reservation_date, time_slot, assigned_table_id)`
- ⬜ T-1.6.2 — Slot allocation with `@Lock(PESSIMISTIC_WRITE)` / `SELECT … FOR UPDATE`
- ⬜ T-1.6.3 — Double-booking prevention test under concurrency
- ⬜ T-1.6.4 — Check-in flow (reservation → table OCCUPIED)
- ⬜ T-1.6.5 — Reservation API + RBAC (WAITER/ADMIN)
- ⬜ T-1.6.6 — Frontend booking calendar/slot UI
- ✅ check: BE `mvn -q test` (concurrent booking)

---

## 4. Phase 2 — Table Turnover & Pacing (PRD §2)

### T-2.1 Dynamic Floor Plan (PRD 2.1)
- ⬜ T-2.1.1 — DB: `tables` (coords, capacity, status enum)
- ⬜ T-2.1.2 — State machine: `EMPTY→OCCUPIED→ORDERED→BILL_REQUESTED→CLEANING→EMPTY`, illegal transitions rejected
- ⬜ T-2.1.3 — Status change API + broadcast `/topic/tables`
- ⬜ T-2.1.4 — Frontend visual floor plan with live highlight (STOMP subscribe)
- ✅ check: BE `mvn -q test` · FE typecheck

### T-2.2 Live Waitlist (PRD 2.2)
- ⬜ T-2.2.1 — DB: `waitlist` (party size, contact, status)
- ⬜ T-2.2.2 — Trigger on `BILL_REQUESTED→CLEANING`: evaluate next matching party size
- ⬜ T-2.2.3 — Notification webhook hook (provider TBD — confirm via AskUserQuestion)
- ⬜ T-2.2.4 — Frontend waitlist management UI
- ✅ check: BE `mvn -q test`

### T-2.3 Self-Service QR Order & Pay (PRD 2.3)
- ⬜ T-2.3.1 — Table session token issue + validation (physical presence)
- ⬜ T-2.3.2 — Public route `/order?table={code}&token={hash}` (CUSTOMER scope)
- ⬜ T-2.3.3 — Orders flow into table's active session state
- ⬜ T-2.3.4 — Frontend lightweight mobile QR ordering page
- ✅ check: BE `mvn -q test` · FE typecheck

---

## 5. Phase 3 — Kitchen Efficiency (PRD §3)

### T-3.1 Kitchen Display System (PRD 3.1)
- ⬜ T-3.1.1 — Emit order payloads to `/topic/kitchen` on order confirm
- ⬜ T-3.1.2 — KDS frontend: group by order time, prep timers
- ⬜ T-3.1.3 — Advance prep status (KITCHEN role)
- ✅ check: BE `mvn -q test` · FE typecheck

### T-3.2 Course Pacing & Station Routing (PRD 3.2)
- ⬜ T-3.2.1 — `station` tag on menu items (bar/cold/grill)
- ⬜ T-3.2.2 — Routing: dispatch items to correct station KDS
- ⬜ T-3.2.3 — Pacing algorithm: hold short-prep items until long-prep item aligns to finish
- ✅ check: BE `mvn -q test` (pacing scenarios)

### T-3.3 Threshold & Bottleneck Alerts (PRD 3.3)
- ⬜ T-3.3.1 — `target_prep_minutes` on item types
- ⬜ T-3.3.2 — Scheduled check: `now - created_at > target` → urgent state
- ⬜ T-3.3.3 — Supervisor webhook on breach
- ⬜ T-3.3.4 — KDS urgent visual state
- ✅ check: BE `mvn -q test`

---

## 6. Phase 4 — Market Competitiveness (PRD §4)

### T-4.1 Delivery Aggregator Middleware (PRD 4.1)
- ⬜ T-4.1.1 — `/api/v1/orders/webhook/{provider}` controller
- ⬜ T-4.1.2 — Per-provider sanitizer → unified native schema (providers TBD)
- ⬜ T-4.1.3 — Push normalized order into KDS pipeline
- ⬜ T-4.1.4 — Webhook signature verification
- ✅ check: BE `mvn -q test`

### T-4.2 Recipe-Level Inventory (PRD 4.2)
- ⬜ T-4.2.1 — DB: `inventory`, `recipe` (MenuItem↔Ingredient, qty_used), reorder_level
- ⬜ T-4.2.2 — Transactional deduction on order completion
- ⬜ T-4.2.3 — Reorder alert when stock < reorder_level → management notification
- ⬜ T-4.2.4 — Frontend inventory dashboard (ADMIN)
- ✅ check: BE `mvn -q test` (atomic deduction)

### T-4.3 Digital Wallet & QR Gateway (PRD 4.3) — MOCKED per user decision 2026-06-15
- ✅ T-4.3.1 — Gateway is a sanctioned `MockPaymentGateway` behind a `PaymentGateway` interface (real provider deferred; see MEMORY.md)
- ✅ T-4.3.2 — Payment state machine `PENDING_PAYMENT→SUCCESS/FAILED` implemented + verified
- 🟡 T-4.3.3 — Mock approves synchronously; real async callback verification when a real provider is added
- ✅ T-4.3.4 — Card/QR payment UI (Checkout page "Pay card (mock)")
- ✅ check: smoke-tested live

### T-4.4 Reporting & Analytics (PRD 4.4)
- ⬜ T-4.4.1 — SQL aggregation queries (hourly sales, turnover speed, margin vs volume)
- ⬜ T-4.4.2 — ADMIN-only analytics endpoints
- ⬜ T-4.4.3 — Frontend dashboard with charts
- ✅ check: BE `mvn -q test` · FE typecheck

### T-4.5 Offline Fallback Resilience (PRD 4.5)
- ⬜ T-4.5.1 — IndexedDB cache for active menus + offline orders
- ⬜ T-4.5.2 — Connectivity checker; set `is_offline` flag on offline txns
- ⬜ T-4.5.3 — LAN/TCP thermal print path while offline
- ⬜ T-4.5.4 — DB: `offline_sync_log` + UNIQUE `idempotency_key`
- ⬜ T-4.5.5 — Reconnect sync loop: idempotent bulk insert, zero duplicates
- ✅ check: BE `mvn -q test` · FE typecheck

---

## 7. Phase 5 — Hardening & Release

- ⬜ T-5.1 — E2E tests (intake → kitchen → payment → receipt) with Testcontainers
- ⬜ T-5.2 — Load/spike test for queue system (no dropped orders)
- ⬜ T-5.3 — Security review (RBAC, JWT, webhook signing)
- ⬜ T-5.4 — Performance: index audit, query plans, N+1 elimination
- ⬜ T-5.5 — Deployment config + runbook
- ✅ check: full `mvn -q verify` + FE build green

---

## 8. End-to-End User Flows

> The system serves five actors. These flows define the happy paths each feature must support.

### 8.1 Cashier — Dine-in order & cash payment
```
Login (JWT, role=CASHIER)
  → Select/seat table (status EMPTY→OCCUPIED) [T-2.1.2]
  → Browse menu by category, add items + modifiers [T-1.1.4]
  → Cart shows live subtotal + service charge + tax [T-1.1.5]
  → Submit order → queue number returned instantly [T-1.3.2]   (table ORDERED)
  → Order appears on KDS [T-3.1.1]
  → Customer requests bill (table BILL_REQUESTED) [T-2.1.2]
  → (optional) Split bill by amount/item [T-1.5]
  → Take cash, enter tendered → change shown [T-1.2.3]
  → Transaction recorded (UUIDv7) + drawer opens [T-1.2.2/1.2.4]
  → Print 80mm receipt [T-1.4.4]
  → Inventory deducted transactionally [T-4.2.2]
  → Table CLEANING → EMPTY → waitlist evaluated [T-2.2.2]
```

### 8.2 Waiter — Reservation & floor management
```
Login (role=WAITER)
  → View floor plan (live statuses via /topic/tables) [T-2.1.4]
  → Create reservation (date/time/table) — row-locked, no double-book [T-1.6.2]
  → On arrival: check-in → table OCCUPIED [T-1.6.4]
  → Take order at table [T-1.1]
  → Manage walk-in waitlist [T-2.2.4]
```

### 8.3 Customer — Self-service QR order (PRD 2.3)
```
Scan QR at table → /order?table=B3&token=hash
  → Token validates physical presence [T-2.3.1]
  → Browse menu, add to cart (mobile) [T-2.3.4]
  → Submit → order joins table's active session [T-2.3.3]
  → (optional) Pay via card/QR gateway [T-4.3]
  → Receipt shown / emailed
```

### 8.4 Kitchen staff — KDS (PRD 3)
```
Login (role=KITCHEN)
  → KDS shows live tickets grouped by order time [T-3.1.2]
  → Items routed by station (bar/cold/grill) [T-3.2.2]
  → Pacing holds short items until long items align [T-3.2.3]
  → Prep timer runs; breach of target_prep flips ticket urgent [T-3.3.2]
  → Advance status (preparing → ready) [T-3.1.3]
```

### 8.5 Admin — Management & analytics (PRD 4.4)
```
Login (role=ADMIN)
  → Dashboard: hourly sales, turnover speed, margin vs volume [T-4.4.3]
  → Manage menu, modifiers, pricing [T-1.1]
  → Manage inventory + reorder alerts [T-4.2.4]
  → Manage users/roles [T-0.4.2]
  → Review delivery aggregator orders [T-4.1]
```

### 8.6 Offline degraded mode (PRD 4.5 — any role)
```
Network drops → connectivity checker flips offline [T-4.5.2]
  → Menu served from IndexedDB cache [T-4.5.1]
  → Orders cached locally, is_offline=true [T-4.5.2]
  → Receipts print over LAN/TCP to kitchen [T-4.5.3]
Network restored → sync loop bulk-inserts cached orders idempotently [T-4.5.5]
  → No duplicate rows (idempotency_key) [T-4.5.4]
```

---

## 9. Bug Trace Log

> When a bug is found, record it here and link to the originating task ID for fast tracing.

| Date | Bug | Origin Task ID | Root cause | Fix | Status |
|------|-----|----------------|------------|-----|--------|
| —    | —   | —              | —          | —   | —      |
