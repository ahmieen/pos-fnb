# Smart F&B POS — Backend

Java 17 + Spring Boot 3.3.x REST/WebSocket API for the Smart F&B POS system.

> **Status:** project skeleton (bootstrap class, `/api/v1/health`, datasource config).
> It has **not been compiled yet** because Maven is not installed on this machine.
> Follow [../docs/backend-toolchain-setup.md](../docs/backend-toolchain-setup.md) to install
> Maven, then the **first** thing to do is verify the build:
>
> ```powershell
> mvn -q compile
> ```

## Prerequisites

- **JDK 17** (already installed: `C:\Program Files\Java\jdk-17`).
- **Maven** — install via [../docs/backend-toolchain-setup.md](../docs/backend-toolchain-setup.md).
- **MySQL 8.0** running with database `smartfnb_pos` — see
  [../docs/mysql-setup-guide.md](../docs/mysql-setup-guide.md). Required to *run* (not to compile).
- Environment variable **`DB_PASSWORD`** set to the `smartfnb_app` user's password.

## Common commands

```powershell
mvn -q compile        # compile (no DB needed)
mvn -q test           # run tests
mvn -q verify         # full gate (compile + test)
mvn spring-boot:run   # run the app (needs MySQL up + DB_PASSWORD set)
mvn spotless:apply    # auto-format (Google Java Format)
mvn spotless:check    # verify formatting
```

## Package layout (`com.smartfnb.pos`)

Feature-first packages are added as features are built (see [../task.md](../task.md)):
`order · payment · queue · table · reservation · kitchen · menu · inventory · delivery ·
report · offline · auth · common`. Currently present: the bootstrap class and
`common.web.HealthController`.

## Endpoints (so far)

| Method | Path              | Description                          | Auth |
|--------|-------------------|--------------------------------------|------|
| GET    | `/api/v1/health`  | Liveness — `{"status":"UP"}`         | open |
| GET    | `/actuator/health`| Spring Boot Actuator health          | open |
| GET    | `/swagger-ui.html`| OpenAPI / Swagger UI                  | open |

> Security (JWT + RBAC, deny-by-default) is added in **T-0.4.2**; at that point the health,
> actuator, and swagger paths must be explicitly permitted.
