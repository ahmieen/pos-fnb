# Backend Toolchain Setup — Smart F&B POS (Windows 11)

> A complete, beginner-friendly guide to getting the **Java + Maven** toolchain ready so you
> can build and run the Spring Boot backend. Written for someone new to Java tooling. Every
> command is real and copy-pasteable into **PowerShell**.
>
> Related: [CLAUDE.md](../CLAUDE.md) (rules) · [MEMORY.md](../MEMORY.md) (decisions) ·
> [mysql-setup-guide.md](mysql-setup-guide.md) (database) · [../backend/README.md](../backend/README.md).

## Table of Contents

1. [What you need and what you already have](#1-what-you-need-and-what-you-already-have)
2. [Concepts: JDK, JAVA_HOME, PATH, Maven](#2-concepts-jdk-java_home-path-maven)
3. [Step 1 — Confirm the JDK (Java 17)](#3-step-1--confirm-the-jdk-java-17)
4. [Step 2 — Install Maven](#4-step-2--install-maven)
5. [Step 3 — Verify Maven](#5-step-3--verify-maven)
6. [Step 4 — Add the Maven Wrapper (recommended)](#6-step-4--add-the-maven-wrapper-recommended)
7. [Step 5 — Build and run the backend](#7-step-5--build-and-run-the-backend)
8. [Everyday commands](#8-everyday-commands)
9. [Troubleshooting](#9-troubleshooting)
10. [Why Java 17 (not 21)](#10-why-java-17-not-21)

---

## 1. What you need and what you already have

The backend needs two things on your machine:

| Tool      | Purpose                                  | On this machine?                         |
|-----------|------------------------------------------|------------------------------------------|
| **JDK 17**| Compiles and runs the Java code          | ✅ Installed — `C:\Program Files\Java\jdk-17` |
| **Maven** | Downloads libraries and builds the app   | ❌ Not installed — install it below       |
| MySQL 8.0 | The database the app talks to            | ❌ Install via [mysql-setup-guide.md](mysql-setup-guide.md) (needed only to *run*, not to *compile*) |

So the one thing missing for building is **Maven**.

---

## 2. Concepts: JDK, JAVA_HOME, PATH, Maven

A few terms, explained once:

- **JDK (Java Development Kit)** — the toolkit that compiles Java source (`.java`) into
  bytecode (`.class`) and runs it. We use **JDK 17**, a long-term-support (LTS) release.
- **`JAVA_HOME`** — an environment variable that points to the JDK folder. Many tools
  (including Maven) read it to find Java. On this machine it's already set to
  `C:\Program Files\Java\jdk-17`.
- **`PATH`** — a list of folders Windows searches when you type a command. For `mvn` to work
  from any folder, Maven's `bin` directory must be on the `PATH`.
- **Maven** — the **build tool**. You declare your libraries (dependencies) and build steps
  in a file called `pom.xml`; Maven downloads everything and produces a runnable app. Our
  `pom.xml` lives in [`backend/pom.xml`](../backend/pom.xml).

---

## 3. Step 1 — Confirm the JDK (Java 17)

Open **PowerShell** (press `Win`, type *PowerShell*, Enter) and run:

```powershell
java -version
javac -version
$env:JAVA_HOME
```

You should see version `17.x` for both `java` and `javac`, and a path ending in `jdk-17`.
Expected output (versions may differ slightly):

```text
java version "17.0.12" 2024-07-16 LTS
javac 17.0.12
C:\Program Files\Java\jdk-17
```

If `JAVA_HOME` prints nothing, set it (one-time) and reopen PowerShell:

```powershell
setx JAVA_HOME "C:\Program Files\Java\jdk-17"
```

> `setx` writes the variable permanently but only affects **new** terminals. Close and
> reopen PowerShell afterwards.

---

## 4. Step 2 — Install Maven

Pick **one** of the three methods. Method A needs no extra software and is the most
transparent; B and C are one-liners if you already have a package manager.

### Method A — Official ZIP + PATH (no package manager)

1. Go to <https://maven.apache.org/download.cgi>.
2. Download the **Binary zip archive**, e.g. `apache-maven-3.9.9-bin.zip`.
3. Create a tools folder and extract it there. In PowerShell:

   ```powershell
   New-Item -ItemType Directory -Force "C:\tools" | Out-Null
   Expand-Archive "$env:USERPROFILE\Downloads\apache-maven-3.9.9-bin.zip" -DestinationPath "C:\tools"
   ```

   You now have `C:\tools\apache-maven-3.9.9\bin\mvn.cmd`.
4. Add Maven's `bin` to your user `PATH` (permanent), then reopen PowerShell:

   ```powershell
   $mvnBin = "C:\tools\apache-maven-3.9.9\bin"
   [Environment]::SetEnvironmentVariable(
     "Path",
     [Environment]::GetEnvironmentVariable("Path", "User") + ";" + $mvnBin,
     "User")
   ```

   > Close and reopen PowerShell so the new `PATH` takes effect.

### Method B — Chocolatey

If you have [Chocolatey](https://chocolatey.org/install) (run PowerShell **as Administrator**):

```powershell
choco install maven -y
```

### Method C — Scoop

If you have [Scoop](https://scoop.sh/):

```powershell
scoop install maven
```

---

## 5. Step 3 — Verify Maven

Open a **new** PowerShell window and run:

```powershell
mvn -version
```

You should see Maven's version, the Java version it's using (must be **17**), and your
`JAVA_HOME`. Example:

```text
Apache Maven 3.9.9
Maven home: C:\tools\apache-maven-3.9.9
Java version: 17.0.12, vendor: Oracle Corporation
Default locale: en_US, platform encoding: UTF-8
OS name: "windows 11"
```

If `mvn` is "not recognized", your `PATH` change hasn't taken effect — reopen PowerShell, or
re-check Step 4. See [Troubleshooting](#9-troubleshooting).

---

## 6. Step 4 — Add the Maven Wrapper (recommended)

The **Maven Wrapper** pins an exact Maven version inside the project. After this, everyone
builds with the same Maven by running `.\mvnw` instead of `mvn` — no version drift.

From the **backend** folder:

```powershell
cd "C:\Users\USER\Documents\VS Code\POS_FNB\backend"
mvn -N wrapper:wrapper
```

This creates `mvnw`, `mvnw.cmd`, and `.mvn/wrapper/` in `backend\`. From now on you can use
`.\mvnw` anywhere the docs say `mvn`:

```powershell
.\mvnw -version
```

> The wrapper is optional but recommended. If you skip it, just keep using `mvn`.

---

## 7. Step 5 — Build and run the backend

All commands run from the `backend` folder.

```powershell
cd "C:\Users\USER\Documents\VS Code\POS_FNB\backend"
```

**1. Compile** (no database needed — this is the first thing to verify):

```powershell
mvn -q compile
```

A clean compile means the skeleton is sound. If you see `BUILD SUCCESS`, you're good.

**2. Run the tests:**

```powershell
mvn -q test
```

**3. Run the application** — this *does* need MySQL up and the `DB_PASSWORD` set, because the
app connects to the database on startup:

```powershell
# Set the app DB user's password for this terminal session:
$env:DB_PASSWORD = "your-smartfnb_app-password"

mvn spring-boot:run
```

Once started, verify it's alive (in a second terminal, or a browser):

```powershell
curl http://localhost:8080/api/v1/health
# -> {"status":"UP"}
```

Swagger UI: <http://localhost:8080/swagger-ui.html>.

> Don't have MySQL yet? Follow [mysql-setup-guide.md](mysql-setup-guide.md) first. Until the
> database exists and `DB_PASSWORD` is set, `mvn spring-boot:run` will fail to start (this is
> expected) — but `mvn compile` and most tests still work without a database.

---

## 8. Everyday commands

| Command                | What it does                                             |
|------------------------|---------------------------------------------------------|
| `mvn -q compile`       | Compile sources (fast check after every edit)           |
| `mvn -q test`          | Run unit/integration tests                              |
| `mvn -q verify`        | Full gate: compile + test                               |
| `mvn spring-boot:run`  | Run the app locally (needs MySQL + `DB_PASSWORD`)        |
| `mvn spotless:apply`   | Auto-format code (Google Java Format)                    |
| `mvn spotless:check`   | Fail if any file isn't formatted                        |
| `mvn clean`            | Delete the `target/` build output                       |

> Replace `mvn` with `.\mvnw` if you added the wrapper in Step 4.

---

## 9. Troubleshooting

| Symptom | Cause | Fix |
|---------|-------|-----|
| `mvn : The term 'mvn' is not recognized` | Maven's `bin` isn't on `PATH`, or terminal not reopened | Re-check Step 4; **close and reopen** PowerShell |
| `mvn -version` shows Java **other than 17** | Another JDK is first on `PATH`, or `JAVA_HOME` points elsewhere | `setx JAVA_HOME "C:\Program Files\Java\jdk-17"`, reopen PowerShell |
| `Error: JAVA_HOME not found in your environment` | `JAVA_HOME` unset | `setx JAVA_HOME "C:\Program Files\Java\jdk-17"`, reopen PowerShell |
| Build hangs / "Could not transfer artifact" | No internet, or a corporate proxy | Check connection; configure a proxy in `~/.m2/settings.xml` |
| App fails at startup with DB errors | MySQL not running / `DB_PASSWORD` unset / DB not created | See [mysql-setup-guide.md](mysql-setup-guide.md) §4 & §9 |
| `release version 17 not supported` | Maven using an older JDK | Ensure `mvn -version` reports Java 17 (see row 2) |
| First build is very slow | Maven is downloading dependencies into `~/.m2` (one-time) | Let it finish; subsequent builds are fast |

---

## 10. Why Java 17 (not 21)

The project was originally specced for Java 21, but this machine already has **Java 17**
(also an LTS release), so the stack was switched to 17 on 2026-06-15 to build immediately
(recorded in [MEMORY.md](../MEMORY.md)). The only practical loss is **virtual threads** (a
Java 21 feature); for blocking I/O fan-out the backend uses a `ThreadPoolTaskExecutor`
instead, which is the planned approach anyway. If you later install JDK 21, change
`<java.version>17</java.version>` in [`backend/pom.xml`](../backend/pom.xml) and revisit
[CLAUDE.md](../CLAUDE.md) §2.
