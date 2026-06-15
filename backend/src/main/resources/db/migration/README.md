# Flyway migrations

Versioned SQL migrations live here and run automatically on application startup.

**Naming:** `V<n>__<snake_case_description>.sql` — capital `V`, version number, **double**
underscore, description. Examples: `V1__init.sql`, `V2__add_orders.sql`.

**Rules**

- Never edit a migration that has already been applied — add a new versioned file instead.
- One logical change per migration where practical.
- InnoDB, `utf8mb4`, explicit FK constraints, `DECIMAL(19,4)` for money, `DATETIME(6)` UTC.

See [docs/mysql-setup-guide.md](../../../../../docs/mysql-setup-guide.md) §6 for a full explanation.
The first schema migration (`V1__init.sql`) is created in task **T-0.4.5**.
