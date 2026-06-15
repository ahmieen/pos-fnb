# progress.md — Smart F&B POS: Build Tracker

> Living status of the build. Update after **every** task. One source of truth for "what's
> done, what's next". Status legend: ⬜ not started · 🟡 in progress · ✅ done · 🚫 blocked.
> Rules: [CLAUDE.md](CLAUDE.md) · Decisions: [MEMORY.md](MEMORY.md) · Spec: [smart_fnb_pos_prd.md](smart_fnb_pos_prd.md).

**Last updated:** 2026-06-15 · **Current phase:** Phase 0 — Scaffolding (frontend done; backend awaiting Maven)

> **Environment / blocker:** Java **17** (not 21 — stack switched), **Maven not installed**,
> **MySQL not installed**. Frontend fully buildable today. Backend code is written but
> **not yet compiled** — install Maven ([docs/backend-toolchain-setup.md](docs/backend-toolchain-setup.md))
> and MySQL ([docs/mysql-setup-guide.md](docs/mysql-setup-guide.md)), then run `mvn -q compile`.

---

## Phase 0 — Project Scaffolding & Foundations

| # | Task | Status | Notes |
|---|------|--------|-------|
| 0.1 | Governance files (CLAUDE.md, MEMORY.md, progress.md, skill.md, task.md) | ✅ | Created 2026-06-15 |
| 0.2 | Stack decisions captured | ✅ | React+TS, **Java 17**, Maven, MySQL, in-process queue |
| 0.3 | Backend Maven project (Spring Boot 3.3.5, Java 17) | 🟡 | Files created (`pom.xml`, app, health, `application.yml`). Compile pending Maven install. |
| 0.4 | Frontend Vite + React + TS (strict) project | ✅ | React 19, ESLint/Prettier, TanStack Query, Zustand. **typecheck/lint/build green.** |
| 0.5 | MySQL + Flyway wiring, base migration | 🟡 | Datasource + Flyway configured in `application.yml`. Needs MySQL install + `V1__init.sql` (T-0.4.5). |
| 0.6 | Spring Security + JWT + RBAC skeleton | ⬜ | Deny-by-default, 5 roles (T-0.4.2) |
| 0.7 | Global exception handling (RFC 7807 `ProblemDetail`) | ⬜ | `@RestControllerAdvice` (T-0.4.1) |
| 0.8 | CI: Spotless/Checkstyle/SpotBugs (BE), lint/typecheck (FE) | 🟡 | FE lint+typecheck enforced; BE Spotless configured; Checkstyle/SpotBugs pending |
| 0.9 | WebSocket/STOMP config + `ThreadPoolTaskExecutor` | ⬜ | Realtime + async intake base (T-0.4.3/0.4.4) |
| 0.10 | Setup guides: MySQL + backend toolchain | ✅ | [mysql-setup-guide.md](docs/mysql-setup-guide.md), [backend-toolchain-setup.md](docs/backend-toolchain-setup.md) |

---

## Phase 1 — Core Foundational Features (PRD §1)

| # | Task (PRD) | Status | Notes |
|---|------------|--------|-------|
| 1.1 | Order Taking Engine (menu browse, cart, modifiers, dynamic pricing) | ⬜ | Client-side totals; server authoritative |
| 1.2 | Cash Payment & Transaction Core (UUIDv7 txn id, amount fields) | ⬜ | `amount_due/tendered/change_returned`, drawer trigger |
| 1.3 | High-Resilience Queue Number System (async, crash-safe intake) | ⬜ | Executor + persistent ingestion table |
| 1.4 | Receipt JSON structure (80mm thermal) | ⬜ | Contract in MEMORY.md |
| 1.5 | Advanced Bill Splitting (by amount / by item, exact reconcile) | ⬜ | Σ sub-bills == parent |
| 1.6 | Booking & Reservation (row-lock slot allocation, no double-book) | ⬜ | `SELECT … FOR UPDATE`, composite index |

---

## Phase 2 — Table Turnover & Pacing (PRD §2)

| # | Task (PRD) | Status | Notes |
|---|------------|--------|-------|
| 2.1 | Dynamic Floor Plan & state machine + realtime push | ⬜ | 5-state enum, `/topic/tables` |
| 2.2 | Live Waitlist + automated notifications (webhook hook) | ⬜ | Trigger on BILL_REQUESTED→CLEANING |
| 2.3 | Self-Service QR Order & Pay (token-scoped public route) | ⬜ | `/order?table=&token=` |

---

## Phase 3 — Kitchen Efficiency (PRD §3)

| # | Task (PRD) | Status | Notes |
|---|------------|--------|-------|
| 3.1 | Digital Kitchen Display System (WebSocket `/topic/kitchen`) | ⬜ | Group by order time, prep timers |
| 3.2 | Course Pacing & Station Routing (bar/cold/grill, align finish) | ⬜ | Hold-and-release algorithm |
| 3.3 | Target Threshold & Bottleneck Alerts | ⬜ | `target_prep_minutes`, scheduled check, webhook |

---

## Phase 4 — Market Competitiveness (PRD §4)

| # | Task (PRD) | Status | Notes |
|---|------------|--------|-------|
| 4.1 | Omnichannel Delivery Aggregator middleware | ⬜ | `/api/v1/orders/webhook/{provider}`, schema normalize |
| 4.2 | Recipe-Level Inventory (transactional deduction, reorder alert) | ⬜ | MenuItem→Recipe→Inventory |
| 4.3 | Digital Wallet & QR Gateway (async callback state machine) | ⬜ | Provider TBD (see MEMORY open Qs) |
| 4.4 | Management Reporting & Analytics (ADMIN-only) | ⬜ | SQL aggregation endpoints |
| 4.5 | Offline Fallback Resilience (IndexedDB, idempotent sync) | ⬜ | `is_offline`, LAN print, reconcile loop |

---

## Phase 5 — Hardening & Release

| # | Task | Status | Notes |
|---|------|--------|-------|
| 5.1 | End-to-end tests (intake → kitchen → payment → receipt) | ⬜ | Testcontainers MySQL |
| 5.2 | Load test queue system under spike | ⬜ | Validate no dropped orders |
| 5.3 | Security review (RBAC, JWT, webhook signing) | ⬜ | |
| 5.4 | Performance: indexes, query plans, N+1 audit | ⬜ | |
| 5.5 | Deployment config / runbook | ⬜ | |

---

## Changelog

- **2026-06-15 (deploy)** — **Fixed browser connectivity** ("backend unreachable" / "can't load
  menu" were CORS: browser at :5173 → :8080 blocked). Solution: relative API base + **Vite dev
  proxy** (`/api`,`/ws` → :8080) + **same-origin production serving** (backend serves the built
  SPA from `static/`, `SpaForwardController` handles deep links) + CORS safety net. Added
  **responsive/mobile CSS** (touch targets, stacking, LAN-exposed dev server). Packaged a single
  **executable JAR** (`backend/target/pos-0.0.1-SNAPSHOT.jar`, frontend baked in) — verified
  running at http://localhost:8080 (SPA + API + menu/health). Added [DEPLOY.md](DEPLOY.md) and
  `scripts/build.ps1`.
- **2026-06-15** — Repo initialized. Stack decided (React+TS / Java 21 / Maven / MySQL /
  in-process queue). Governance files created. Phase 0 begun.
- **2026-06-15** — Toolchain scouted: Java 17 (no 21), no Maven, no MySQL, Node 22 present.
  **Stack switched to Java 17** (user-approved). Added project `.markdownlint.json`.
- **2026-06-15** — **Frontend scaffolded & verified** (Vite/React 19/TS strict, Router,
  TanStack Query, Zustand cart store, cents money utils, typed HTTP client, health-driven
  connection indicator). `typecheck` + `lint` + `build` all green.
- **2026-06-15** — **Backend skeleton prepped** (`pom.xml` Spring Boot 3.3.5/Java 17,
  `SmartFnbPosApplication`, `/api/v1/health`, `application.yml`). Not yet compiled (Maven
  pending). Wrote [docs/mysql-setup-guide.md](docs/mysql-setup-guide.md) (multi-agent,
  reviewed) and [docs/backend-toolchain-setup.md](docs/backend-toolchain-setup.md).
- **2026-06-15 (live, slice 2)** — **Orders + Payments end-to-end** (Flyway `V2`: `orders`,
  `order_items`, `transactions`, `counters`). Order taking with **server-authoritative totals**
  (subtotal + configurable service charge 10% + SST 6%), **queue numbers** via pessimistic-locked
  counter, **cash payment** (real: amount due/tendered/change) + **card/QR via `MockPaymentGateway`**
  (sanctioned mock — `PENDING_PAYMENT → SUCCESS` state machine, time-sortable txn refs). Double-pay
  guarded (HTTP 400). Frontend: Menu "Add to cart" + **Checkout** page (place order → pay cash/card →
  receipt). All verified live; FE typecheck/lint/build green. **Payment gateway is mocked per user
  decision** (see MEMORY.md "Sanctioned Exception").
- **2026-06-15 (live)** — Installed Maven 3.9.9 (portable); provisioned MySQL DB
  `smartfnb_pos` + user `smartfnb_app`. **Backend compiles, runs, and Flyway `V1` applied;
  `ddl-auto=validate` passes.** Implemented **Menu vertical slice** end-to-end: `V1__init.sql`
  (`menu_categories`, `menu_items`), entities/repos/DTOs/service/controller, with
  `GET /api/v1/menu`, `POST /menu/categories`, `POST /menu/items`, and an RFC-7807
  `ApiExceptionHandler`. Smoke-tested
  (created Beverages → Teh Tarik, Kopi O; menu returns them). **Frontend Menu page** wired to
  the API (typecheck/lint/build green). Full stack verified working.
