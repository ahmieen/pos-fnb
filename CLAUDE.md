# CLAUDE.md — Smart F&B POS: Engineering Constitution

> This file is the **single source of truth** for how code is written in this repo.
> It OVERRIDES default behavior. Every contributor (human or AI agent) MUST obey it.
> Source spec: [smart_fnb_pos_prd.md](smart_fnb_pos_prd.md).

---

## 0. Prime Directives (NON-NEGOTIABLE)

1. **Check every error after every edit.** After *any* code change, run the relevant
   compiler/linter/type-checker/tests for the touched module before moving on. A task is
   not "done" until the build is green and there are zero new errors or warnings.
   - Backend: `mvn -q compile` (and `mvn -q test` when logic changed).
   - Frontend: `npm run typecheck && npm run lint` (and `npm test` when logic changed).
2. **Every edit must be production-ready.** No TODO stubs left dangling, no commented-out
   dead code, no "fix later". Handle errors, validate inputs, cover the unhappy path.
3. **No mock-ups. No fake data. No placeholder implementations.** Every feature talks to
   the real database, real services, and real APIs. If a dependency is not ready, build the
   real integration or surface the gap — never fabricate a stub that pretends to work.
   - The ONLY exception is test code, which may use fixtures/test-containers — clearly
     isolated under `src/test/**` and never shipped in a runtime path.
4. **Use `AskUserQuestion` when a decision is ambiguous.** If requirements are unclear, a
   trade-off has no obvious default, or an action is hard to reverse — ask before building.
   Do not guess on schema shapes, money handling, auth rules, or external integrations.
5. **Money is sacred.** All monetary values use integer minor units (cents) or
   `BigDecimal` with fixed scale — **never** `float`/`double`. Financial writes are
   transactional and audited.

---

## 1. Confirmed Tech Stack (locked)

| Layer        | Choice                                                                 |
|--------------|-----------------------------------------------------------------------|
| Frontend     | **React 18 + TypeScript (strict)**, Vite, component-driven            |
| Backend      | **Java 17 (LTS)** + **Spring Boot 3.x**                               |
| Build (BE)   | **Maven**                                                             |
| Build (FE)   | **npm + Vite**                                                        |
| Database     | **MySQL 8.0**, Flyway migrations, JPA/Hibernate                       |
| Concurrency  | **In-process**: `ThreadPoolTaskExecutor` + STOMP **WebSocket** (no Redis yet) |
| Realtime     | Spring WebSocket / STOMP over SockJS (`/topic/kitchen`, table status) |
| Auth         | Spring Security + JWT, RBAC                                           |
| Offline (FE) | IndexedDB cache + connectivity checker + idempotent sync             |

> Migration path: the queue/cache/pub-sub layer is abstracted behind interfaces so a
> Redis-backed implementation can replace the in-process one without touching callers.

---

## 2. Language Rules — Java 17 (Backend)

- **Java 17 LTS** baseline. Use modern language features deliberately:
  - `record` for DTOs and immutable value objects.
  - Pattern matching for `instanceof`; text blocks for multi-line strings.
  - Sealed classes/interfaces for closed state hierarchies.
  - **Concurrency:** use `ThreadPoolTaskExecutor` for blocking I/O fan-out (virtual
    threads are Java 21 — not available here; revisit if the stack is upgraded).
- **Immutability first.** Prefer `final` fields, immutable collections, constructor
  injection. No field injection (`@Autowired` on fields is banned).
- **Null discipline.** Use `Optional<T>` for return types that can be absent; never return
  `null` collections (return empty). Annotate with `@Nullable`/`@NonNull` (JSpecify or
  Spring annotations) at API boundaries.
- **No raw types, no unchecked casts** without a justified `@SuppressWarnings` + comment.
- **Exceptions:** never swallow. Catch narrowly, wrap into domain exceptions, and let a
  `@RestControllerAdvice` map them to RFC 7807 `ProblemDetail` responses.
- **Money:** `BigDecimal` with `RoundingMode.HALF_UP`, scale 2, stored as `DECIMAL(19,4)`.
- **IDs:** UUIDv7 / Snowflake for transaction IDs (time-sortable, non-sequential) per PRD 1.2.
- **Formatting:** Google Java Format (or Spotless). Build fails on format violations.
- **Lombok:** allowed only for `@Slf4j` and `@RequiredArgsConstructor`; avoid `@Data` on
  entities. Prefer records/explicit code elsewhere.

### Static analysis (must pass in CI)
`Spotless` · `Error Prone` · `Checkstyle` · `SpotBugs` · `mvn verify` clean.

---

## 3. Backend Architecture — Spring Boot 3.x

### Layering (strict, one direction of dependency)
```
controller  →  service  →  repository  →  entity
   ↘ dto (request/response records)        ↘ db (Flyway)
```
- **Controllers** are thin: validate, delegate, map. No business logic, no entity leakage.
- **Services** hold business logic, own `@Transactional` boundaries.
- **Repositories** are Spring Data JPA interfaces. Custom queries via `@Query` or Querydsl.
- **Entities NEVER cross the controller boundary.** Map to DTO records explicitly
  (MapStruct or hand-written mappers).

### Package structure (feature-first)
```
com.smartfnb.pos
 ├─ order        (taking engine, cart, modifiers)
 ├─ payment      (cash core, gateway, wallet, split)
 ├─ queue        (high-resilience queue number system)
 ├─ table        (floor plan, state machine, waitlist)
 ├─ reservation  (booking, row-lock slot allocation)
 ├─ kitchen      (KDS, course pacing, station routing, bottleneck alerts)
 ├─ menu         (items, categories, modifiers)
 ├─ inventory    (recipe deduction, reorder alerts)
 ├─ delivery     (omnichannel aggregator middleware)
 ├─ report       (analytics aggregation)
 ├─ offline      (sync ingestion, idempotency)
 ├─ auth         (security, RBAC, JWT)
 └─ common       (config, exceptions, advice, util, realtime)
```

### Validation & API contract
- Bean Validation (`jakarta.validation`) on every request DTO. Reject invalid early.
- Versioned REST under `/api/v1/...`. Webhook endpoints per PRD: `/api/v1/orders/webhook/{provider}`.
- Error responses use `ProblemDetail` (RFC 7807). No leaking stack traces.
- OpenAPI (springdoc) generated and kept current.

### Concurrency & resilience (PRD 1.3, 3.1)
- Order intake **acknowledges immediately** with a queue number, then writes async via a
  bounded `ThreadPoolTaskExecutor` backed by a persistent ingestion table (so a crash
  never loses an accepted order). No synchronous DB write on the request thread for intake.
- Reservation slot allocation uses **pessimistic row locks** (`SELECT … FOR UPDATE` /
  `@Lock(PESSIMISTIC_WRITE)`) to guarantee zero double-booking (PRD 1.6).
- Realtime fan-out (KDS, table status) via STOMP topics; never block on send.

### Payments state machine (PRD 4.3)
`PENDING_PAYMENT → SUCCESS | FAILED | CANCELLED` — gateway callbacks verified
asynchronously before receipt finalization. Cash path (PRD 1.2) stores `amount_due`,
`amount_tendered`, `change_returned`.

---

## 4. Frontend Rules — React + TypeScript

- **TypeScript `strict: true`.** No `any` (use `unknown` + narrowing). No non-null `!`
  without justification. `noUncheckedIndexedAccess` on.
- **Functional components + hooks only.** No class components.
- **State:** server state via TanStack Query; cart/UI state via Zustand (or Context for
  small scope). Cart computes subtotal, tax, service charge **client-side before submit**
  (PRD 1.1) but the server is always the authority on final totals.
- **Money on the client:** integer cents in logic; format only at render. Never do float math.
- **Component design:** small, single-responsibility, typed props, no prop drilling beyond
  2 levels (lift to store/context). Co-locate component + styles + test.
- **Data fetching:** typed API client (generated from OpenAPI where possible). Handle
  loading/error/empty for every async view — no silent failures, no fake "success" states.
- **Responsive:** must work on 10" tablet, desktop terminal, and mobile (QR ordering).
- **Offline (PRD 4.5):** IndexedDB for active menu + queued orders, connectivity checker,
  `is_offline` flag on offline transactions, idempotent sync on reconnect.
- **Accessibility:** semantic HTML, keyboard operable, ARIA where needed.
- **Lint/format:** ESLint (typescript-eslint, react-hooks) + Prettier. Build fails on errors.

---

## 5. Database Rules — MySQL 8.0

- **Migrations only via Flyway.** Never edit a schema by hand or with `ddl-auto=update`.
  Production uses `spring.jpa.hibernate.ddl-auto=validate`.
- **InnoDB**, UTF8MB4, explicit FK constraints, NOT NULL by default.
- **Money columns:** `DECIMAL(19,4)`. Timestamps: `DATETIME(6)` UTC.
- **Indexing:** index every FK and every column used in `WHERE`/`ORDER BY` for hot paths.
  Reservations: composite index on `(reservation_date, time_slot, assigned_table_id)` (PRD 1.6).
- **Transactional integrity:** financial and inventory writes run in a single transaction.
  Recipe deduction (PRD 4.2) and split-bill reconciliation (PRD 1.5) must be atomic and
  the sub-bill sum must equal the parent total before any sub-bill completes.
- **Idempotency:** offline-sync inserts use an `idempotency_key` UNIQUE constraint (PRD 4.5).
- **Auditing:** `created_at`, `updated_at`, `created_by` on transactional tables.

### Core entities (PRD §5)
`users`/`employees` · `tables` · `reservations` · `menu_items` (+categories, modifiers,
recipe) · `orders` → `order_items` · `transactions` · `inventory` · `recipe` ·
`waitlist` · `offline_sync_log`.

### Table state machine (PRD 2.1)
`EMPTY → OCCUPIED → ORDERED → BILL_REQUESTED → CLEANING → EMPTY`
(transitions enforced in the service layer; illegal transitions rejected).

---

## 6. Roles & RBAC (Spring Security)

| Role          | Capabilities                                                                 |
|---------------|------------------------------------------------------------------------------|
| `ADMIN`       | Full access: management reporting, inventory, menu, users, all endpoints.     |
| `CASHIER`     | Take orders, process cash/card/QR payments, print receipts, split bills.     |
| `WAITER`      | Floor plan, table status, take orders, reservations, waitlist, request bill. |
| `KITCHEN`     | KDS only: view tickets, advance prep status, bottleneck view.                |
| `CUSTOMER`    | Public QR self-order route only (token-scoped to a single table session).    |

- Enforce with `@PreAuthorize` on every protected method — **deny by default**.
- JWT carries role + (for customers) the table session token (PRD 2.3) validating physical
  presence. Reporting/analytics endpoints are `ADMIN`-only (PRD 4.4).
- Never trust the client for role or price — re-check server-side on every request.

---

## 7. Definition of Done (every PR / every task)

- [ ] Code compiles with **zero errors/warnings** (BE: `mvn verify`; FE: `typecheck`+`lint`).
- [ ] Real implementation — no mocks/stubs/placeholder data in runtime paths.
- [ ] Inputs validated, errors handled, unhappy paths covered.
- [ ] Tests added/updated and passing for changed logic.
- [ ] DB changes are Flyway migrations; entities map to/from DTOs.
- [ ] RBAC applied; money is `BigDecimal`/cents; financial paths transactional.
- [ ] [progress.md](progress.md) updated; new durable facts added to [MEMORY.md](MEMORY.md).
- [ ] Ambiguities were resolved via `AskUserQuestion`, not guessed.

---

## 8. Workflow Loop (for the agent)

1. Read the relevant PRD section + this file + [MEMORY.md](MEMORY.md).
2. If anything is ambiguous → `AskUserQuestion`.
3. Implement the **real** change.
4. **Check for errors** (compile/lint/type/test) — fix until clean.
5. Update [progress.md](progress.md) and [MEMORY.md](MEMORY.md).
6. Repeat.

See [skill.md](skill.md) for concrete commands and recipes.
