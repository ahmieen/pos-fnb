# MySQL 8.0 Setup Guide — Smart F&B POS (Windows 11)

> A complete, beginner-friendly guide to installing and using **MySQL 8.0** for this project,
> written for someone who has **never used MySQL before**. Every command is real and
> copy-pasteable. Project values used throughout: database **smartfnb_pos**, app user
> **smartfnb_app**, host **localhost**, port **3306**.
>
> Related: [CLAUDE.md](../CLAUDE.md) (rules) · [skill.md](../skill.md) (commands) · [task.md](../task.md) (tasks).

## Table of Contents

1. [MySQL Concepts for First-Time Users](#1-mysql-concepts-for-first-time-users)
2. [Downloading & Installing MySQL 8.0 on Windows 11](#2-downloading-installing-mysql-80-on-windows-11)
3. [Verifying the Install & Connecting the First Time](#3-verifying-the-install-connecting-the-first-time)
4. [Creating the Project Database, User & Grants](#4-creating-the-project-database-user-grants)
5. [Connecting the Spring Boot Backend to MySQL](#5-connecting-the-spring-boot-backend-to-mysql)
6. [Understanding Flyway Migrations](#6-understanding-flyway-migrations)
7. [Everyday Operations: Start/Stop, Backup & Restore](#7-everyday-operations-startstop-backup-restore)
8. [Security & Good Practices](#8-security-good-practices)
9. [Troubleshooting Common Errors](#9-troubleshooting-common-errors)
10. [Quick Reference Cheat Sheet](#10-quick-reference-cheat-sheet)

---

## 1. MySQL Concepts for First-Time Users

Before you install or type a single command, it helps to know what the pieces are and what they're called. This whole section is just ideas and pictures, no commands to run. Five minutes here will save you hours of confusion later.

### What MySQL is

MySQL is a **relational database**. A "database" is just an organized place to store information so a program can save it and find it again reliably. "Relational" means the data is kept in **tables** (think spreadsheets) that can be linked, or *related*, to each other. For our project, MySQL is where the Smart F&B POS backend keeps everything: menu items, orders, payments, tables, reservations, and so on.

MySQL is one of the most widely used databases in the world. It's free and open source, and the version we use is **MySQL 8.0 Community Server** ("Community" = the free edition).

### The server vs. the client (this trips up everyone)

This is the single most important idea to understand up front. There are two separate things, and they are *not* the same:

- **The MySQL SERVER** is a program that runs quietly in the background on your computer, all the time, even when no window is open. Its job is to hold the actual data on disk, keep it safe, and answer requests. On Windows it runs as a **Windows service** (a background program managed by the operating system) named **`MySQL80`**. You almost never "look at" the server directly; it just sits there waiting. If the server isn't running, nothing can reach your data.

- **A CLIENT** is any program that *connects to* the server to ask it questions or give it commands (like "save this order" or "show me today's sales"). You will use several different clients, and they all talk to the same one server:
  - **MySQL Workbench** — a graphical app with windows, buttons, and tables you can click through. Friendly for beginners.
  - **`mysql.exe`** — a text/command-line client you run from PowerShell (you'll usually type just `mysql`). No graphics, just typing.
  - **Your Spring Boot application** — yes, the Smart F&B POS backend is *also* a MySQL client. When it starts, it connects to the same server through a database driver (the MySQL Connector/J driver, whose Java class is `com.mysql.cj.jdbc.Driver`).

A useful analogy: the **server is a librarian** who actually holds all the books and never leaves the building. The **clients are different people** (you with a keyboard, you through Workbench, your app) who walk up to the same librarian and ask for things. Many clients can talk to one server at the same time.

```text
        +-------------------------------------------+
        |   MySQL SERVER  (service "MySQL80")        |
        |   runs in the background, holds the data   |
        +-------------------------------------------+
              ^              ^                 ^
              |              |                 |
   +----------+    +---------+--------+   +----+-----------------+
   | mysql.exe |    | MySQL Workbench |   | Spring Boot app      |
   | (typing)  |    | (clicking)      |   | (Smart F&B POS)      |
   +-----------+    +-----------------+   +----------------------+
              \________ all are CLIENTS ________/
```

### Database, table, row, column

Inside the server, data is organized in a clear hierarchy. (In MySQL, the word **"database"** and the word **"schema"** mean exactly the same thing — you'll see both used interchangeably, including in Workbench. Don't let that confuse you; they're synonyms.)

- A **database / schema** is a named container for a related set of tables. Our project uses one named **`smartfnb_pos`**. Think of it as a labeled filing cabinet for the whole POS system.
- A **table** is a single grid of data about one kind of thing — for example a `menu_items` table or an `orders` table. Like one sheet in a spreadsheet.
- A **column** defines one field that every entry has, plus what type of value it holds — for example `name` (text) or `price` (a number). Columns are the vertical headings.
- A **row** is one single record — one actual menu item, one actual order. Rows are the horizontal entries that fill in the columns.

Picture the `menu_items` table:

```text
DATABASE: smartfnb_pos
  └── TABLE: menu_items
        +--------+-------------------+----------+      <- columns (the headings)
        |  id    |  name             |  price   |
        +--------+-------------------+----------+
        |  101   |  Nasi Lemak       |  12.50   |      <- a row (one menu item)
        |  102   |  Teh Tarik        |   3.00   |      <- another row
        |  103   |  Roti Canai       |   2.50   |      <- another row
        +--------+-------------------+----------+
```

So: a **server** holds many **databases**; a database holds many **tables**; a table has fixed **columns** and as many **rows** as you have records.

### The "root" superuser (and why apps must not use it)

When MySQL is installed it creates one all-powerful account called **`root`**. This is the **superuser** — it can do absolutely anything: create or delete entire databases, change other accounts, wipe everything. You set a password for `root` during installation, and you'll use `root` for one-time setup tasks like creating the project database.

But your application must **never** connect as `root`. Two reasons:

1. **Safety.** If there's ever a bug or a security hole, an attacker who got in through a `root` connection could destroy or steal *all* data on the entire server. A limited account can only touch the one database it was granted.
2. **Least privilege.** A good rule in software: give each program only the powers it actually needs, and nothing more. The POS app only needs to read and write inside `smartfnb_pos` — it never needs to delete other databases or manage users.

That's why this project uses a dedicated, limited application account named **`smartfnb_app`** (allowed to connect from **`localhost`**, meaning "this same machine"). You'll create it in a later step and grant it rights to `smartfnb_pos` only. Keep `root` for admin chores; let `smartfnb_app` run the app.

### Port 3306 and what a "connection" is

For a client to reach the server, it needs to know two things: the **host** (which machine the server is on) and the **port** (which "door" on that machine to knock on).

- **Host** for us is **`localhost`**, a standard name meaning "the computer I'm sitting at right now." Since you'll run MySQL and the app on the same Windows PC, the server is local.
- A **port** is a numbered communication channel on a computer — like apartment numbers at one street address. A single PC runs many services, and ports keep them apart. MySQL's standard port is **`3306`**, so MySQL "listens" there and clients knock on door 3306.
- A **connection** is one open line of conversation between a client and the server. When Workbench, `mysql.exe`, or the POS app says "connect to `localhost` on port `3306`, as user X, password Y," and the server accepts, you now have a connection and can send commands over it. The server can hold many connections at once. When you close the client, that connection ends, but the server keeps running for everyone else.

You'll see all of this combined into one address string that the app uses, called a **JDBC URL** (the standard way Java programs point to a database):

```text
jdbc:mysql://localhost:3306/smartfnb_pos
   |    |        |       |        |
 jdbc  mysql    host    port   database
        (driver/protocol)
```

Read it as: "Connect using JDBC with the MySQL driver, to the server at `localhost`, on port `3306`, and use the database named `smartfnb_pos`." (`jdbc:mysql` is the protocol that tells Java *how* to talk — it is not a storage engine; the storage engine in MySQL is a separate concept, InnoDB, which you'll meet later.) Once these terms feel familiar, the rest of the setup is mostly filling in these exact values in the right places.

---

## 2. Downloading & Installing MySQL 8.0 on Windows 11

Before you can do anything with MySQL, you need to install it. MySQL is the database engine — the program that stores and serves your application's data. On Windows, the easiest and officially recommended way to install it is the **MySQL Installer**, a single download that can install the database server plus several helper tools (a graphical admin app, a command-line client, and connectors). We'll use it to install three things: **MySQL Server 8.0** (the engine itself), **MySQL Workbench** (a graphical tool for browsing data and running SQL), and **MySQL Shell** (a modern command-line client).

> **Jargon check.** A *database server* is a long-running background program. A *client* is any tool that connects to it to run queries. *root* is the all-powerful built-in administrator account created during installation — like the "Administrator" on Windows.

### Step 1 — Download the MySQL Installer

1. Open a web browser and go to: **https://dev.mysql.com/downloads/installer/**
2. You'll see two downloads under "MySQL Installer 8.0.xx" (the `xx` is just the current patch number — for example `8.0.42` — and changes over time; any 8.0.x release is fine):
   - A small "web-community" installer (only a few MB) that downloads the components you choose over the internet as it runs.
   - A larger "community" installer (a few hundred MB) that bundles everything so it can install fully offline.
   Either is fine. The **larger (offline) one** is safer if your internet is unreliable. Click its **Download** button.
3. MySQL will show a page inviting you to log in or sign up for an Oracle account. You do **not** need an account — scroll to the bottom and click the small link **"No thanks, just start my download."**
4. The file (named something like `mysql-installer-community-8.0.xx.x.msi`) lands in your `Downloads` folder. (An `.msi` file is a standard Windows installer package.)

### Step 2 — Run the Installer

1. In File Explorer, open your `Downloads` folder and **double-click** the `.msi` file you just downloaded.
2. Windows will show a **User Account Control (UAC)** prompt asking "Do you want to allow this app to make changes to your device?" Click **Yes**. (Installing system software always needs administrator approval.)
3. The MySQL Installer window opens. If it offers to **upgrade the installer itself**, allow it and let it relaunch.

### Step 3 — Choose a Setup Type

The installer shows a screen titled **"Choosing a Setup Type."** This decides which components get installed.

1. Select **Developer Default**. This installs MySQL Server 8.0, MySQL Workbench, MySQL Shell, connectors, and documentation — exactly the set we want for development.
   - *(Alternative: choose **Custom** if you want to hand-pick components. If you do, expand the product tree and move at minimum these to the right-hand "Products To Be Installed" list: **MySQL Server 8.0.xx**, **MySQL Workbench 8.0.xx**, and **MySQL Shell 8.0.xx**.)*
2. Click **Next**.
3. **Check Requirements:** the installer may list missing prerequisites (most commonly the **Microsoft Visual C++ Redistributable**, a runtime library MySQL's tools depend on). Click **Execute** and let it install them; approve any UAC prompts. When the checks clear, click **Next**. (If a requirement can't be resolved automatically, the installer will let you continue or guide you to a manual download.)
4. **Installation:** you'll see the list of products to be installed. Click **Execute**. Wait for every row to show **Complete** (a green check), then click **Next**.

### Step 4 — Configure MySQL Server (the important part)

After installing the files, the installer walks you through configuring the server. Use these **exact** choices.

1. The **Product Configuration** screen lists MySQL Server as "Ready to configure." Click **Next** to begin.

2. **Type and Networking:**
   - **Config Type:** choose **Development Computer**. (This keeps memory usage modest, appropriate for a developer laptop rather than a production box.)
   - **Connectivity:** leave **TCP/IP** ticked, and confirm the **Port** is **`3306`** (this is MySQL's default and the value our project uses — `jdbc:mysql://localhost:3306/smartfnb_pos`). Leave **"Open Windows Firewall ports for network access"** ticked.
   - Click **Next**.

3. **Authentication Method:**
   - Select **"Use Strong Password Encryption for Authentication (RECOMMENDED)."** This is MySQL 8.0's modern default, internally called **`caching_sha2_password`** (an authentication plugin — the mechanism MySQL uses to verify passwords). Our project's JDBC driver (`com.mysql:mysql-connector-j`) fully supports it, so this is the correct choice.
   - Click **Next**.

4. **Accounts and Roles — set the root password:**
   - Enter a **strong password** for the **root** account in both fields ("MySQL Root Password" and "Repeat Password"). "Strong" means long and random — for example a 20+ character passphrase mixing upper/lower case, digits, and symbols.
   - **Critically: store this password somewhere safe right now.** Put it in a **password manager** (Bitwarden, 1Password, KeePassXC, etc.). There is no "forgot password" link for MySQL root — losing it means a painful manual reset. We refer to this value later as `<your-root-password>` (the angle brackets just mean "substitute your real secret here" — never type the brackets, and never commit this password to Git).
   - You can leave the **"MySQL User Accounts"** list empty here for now — we'll create the dedicated application user `smartfnb_app` in a later section.
   - Click **Next**.

5. **Windows Service — run MySQL as a background service:**
   - Tick **"Configure MySQL Server as a Windows Service."** (A *Windows service* is a program that runs in the background and can start automatically at boot, without anyone logging in.)
   - **Windows Service Name:** leave it as the default **`MySQL80`**. (This exact name is how you'll later start/stop the server, e.g. `Restart-Service MySQL80` in PowerShell.)
   - Tick **"Start the MySQL Server at System Startup"** so the database is available automatically every time you boot.
   - **Run Windows Service as:** select **Standard System Account**. (This is the safe, recommended default — it runs MySQL under a built-in low-privilege account rather than your personal login.)
   - Click **Next**.

6. **Apply Configuration:**
   - Review the summary, then click **Execute**. The installer runs through several steps (writing the config file, starting the `MySQL80` service, applying security settings) — each should end with a green check.
   - The first time the service starts, **Windows Defender Firewall may pop up** asking whether to allow MySQL through the firewall. Allow it for **Private networks** so local tools can connect. (Since everything here runs on `localhost`, even denying it won't block local connections, but allowing it avoids confusion later.)
   - When all steps complete, click **Finish**.

7. Back on **Product Configuration**, if **MySQL Router** is also listed, you can click **Next** and **Finish** through it without configuring anything (or cancel it) — Router is not needed for this project. The installer may finally offer to **"Connect To Server"** to test the root login: enter the root password you just set, click **Check** to confirm a green "Connection succeeded" message, then continue.

### Step 5 — (Optional) Sample Databases

During configuration the installer may offer to install **sample/example databases** (such as `sakila` and `world`). These are purely for learning and are **not required** for the Smart F&B POS project — our schema is created later by Flyway migrations (located at `src/main/resources/db/migration`). Installing the samples is harmless if you'd like some data to practice queries on; otherwise leave them unticked.

### Step 6 — Note where the tools live

Once everything finishes, the MySQL programs are installed here on Windows:

```text
C:\Program Files\MySQL\MySQL Server 8.0\bin
```

The key program in that folder is **`mysql.exe`** — the classic command-line client you'll use to log in and run SQL. Its full path is:

```text
C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe
```

You can confirm the installation worked by checking the client's version. Open **PowerShell** (press the Windows key, type `PowerShell`, press Enter) and run this command. The leading `&` is PowerShell's *call operator* — it tells PowerShell to run the program whose path is in quotes (you need it whenever the path contains spaces, as this one does):

```powershell
& "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" --version
```

You should see output similar to this. Because you launched the program by its full path, PowerShell echoes that full path back as the program name (not just `mysql`), followed by the version:

```text
C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe  Ver 8.0.xx for Win64 on x86_64 (MySQL Community Server - GPL)
```

The `8.0.xx` will be whatever patch release you installed (for example `8.0.42`).

> **Tip — typing less later.** Right now you have to type the full path to `mysql.exe`. Adding `C:\Program Files\MySQL\MySQL Server 8.0\bin` to your Windows **PATH** environment variable (a list Windows searches to find programs by name) lets you just type `mysql` from anywhere. We'll cover that — and verifying the running `MySQL80` service — in the next section, so don't worry if `mysql --version` (without the full path) doesn't work yet.

You now have MySQL Server 8.0 running as the `MySQL80` Windows service, plus MySQL Workbench and MySQL Shell installed. Next we'll verify the service is up and connect to it for the first time.

---

## 3. Verifying the Install & Connecting the First Time

Now that MySQL 8.0 Community Server is installed, you need to confirm three things, in order:

1. The MySQL **service** is actually running in the background.
2. You can run the `mysql` command from any terminal window (by adding it to your **PATH**).
3. You can **connect** to the server and run a query.

Let's do each one.

> **Jargon check.** A *service* (sometimes called a *daemon* on other operating systems) is a program that Windows runs quietly in the background, with no window, often starting automatically when the PC boots. MySQL runs as a service called **MySQL80**. If that service is stopped, nothing can connect to the database — so this is always the first thing to check.

### Step 1 — Confirm the MySQL service is running

Open **PowerShell**. (Press the `Windows` key, type `powershell`, and click *Windows PowerShell*.) Then run:

```powershell
Get-Service MySQL80
```

You should see output like this:

```text
Status   Name               DisplayName
------   ----               -----------
Running  MySQL80            MySQL80
```

The important word is **Running** under `Status`. That means MySQL is up and ready for connections.

If `Status` says **Stopped**, start it. Starting a service requires Administrator rights, so open an **elevated** PowerShell first: press `Windows`, type `powershell`, then right-click *Windows PowerShell* and choose **Run as administrator**. In that elevated window run:

```powershell
net start MySQL80
```

A successful start prints:

```text
The MySQL80 service is starting.
The MySQL80 service was started successfully.
```

> **Common messages, decoded.**
> - `The requested service has already been started.` — Good news, it's already running; nothing to do.
> - `Access is denied.` — You're not in an Administrator terminal. Reopen PowerShell with *Run as administrator*.
> - `The service name is invalid.` — The service isn't named `MySQL80` on your machine. See the GUI fallback below to find its real name.

**GUI fallback (no commands).** If you prefer a graphical view, press `Windows + R`, type `services.msc`, and press `Enter`. In the list, find **MySQL80**, check that its *Status* column reads *Running*, and confirm *Startup Type* is *Automatic* (so it starts every time Windows boots). To start it manually, right-click the row and choose **Start**. This window is also where you can confirm the exact service name if `MySQL80` didn't work.

### Step 2 — Add MySQL to your PATH

> **Jargon check.** **PATH** is a list of folders Windows searches when you type a command. The `mysql` program lives in the MySQL Server `bin` folder, but Windows doesn't know to look there yet. If you skip this step, typing `mysql` in a terminal gives the error `mysql : The term 'mysql' is not recognized as the name of a cmdlet, function, script file, or operable program.` Adding the folder to PATH fixes that permanently, so you can run `mysql` from any folder, in any terminal.

The folder we need to add (the default install location for the MySQL **Server** command-line tools) is:

```text
C:\Program Files\MySQL\MySQL Server 8.0\bin
```

> **Heads-up about other tools.** MySQL Shell (`mysqlsh`) and MySQL Workbench are installed as **separate products** in their own folders — for example `C:\Program Files\MySQL\MySQL Shell 8.0\bin` and `C:\Program Files\MySQL\MySQL Workbench 8.0`. Adding the Server `bin` folder above puts the classic `mysql` client on your PATH, but it does **not** put `mysqlsh` on your PATH. For this project the classic `mysql` client is all you need, so that's the only folder we add here. (If you later want to run `mysqlsh` from anywhere, add its `bin` folder the same way, or just launch *MySQL Shell* from the Start menu.)

Do this through Windows Settings:

1. Press the `Windows` key, type **Environment Variables**, and click **Edit the system environment variables**.
   *(The long way, if you prefer clicking: Settings > System > About > Advanced system settings.)*
2. In the *System Properties* window that opens, click the **Environment Variables…** button (bottom-right).
3. In the lower box labeled **System variables**, scroll to find the row named **Path**, click it once to select it, then click **Edit…**.
   *(Editing the **System variables** Path makes `mysql` available to every user. If you only have a standard account and can't edit it, edit the **Path** in the upper **User variables** box instead — same effect for your own account.)*
4. In the *Edit environment variable* window, click **New**, then paste exactly:
   ```text
   C:\Program Files\MySQL\MySQL Server 8.0\bin
   ```
5. Click **OK** on all three open windows to save and close them.

**Important:** PATH changes only take effect in **new** terminal windows. Close every PowerShell window you currently have open and open a brand-new one. Then verify it worked:

```powershell
mysql --version
```

Expected output (your exact build number may differ slightly):

```text
mysql  Ver 8.0.xx for Win64 on x86_64 (MySQL Community Server - GPL)
```

For example, on a current install you might see `mysql  Ver 8.0.46 for Win64 on x86_64 (MySQL Community Server - GPL)`.

If you see a version line, PATH is set correctly. If you still get `'mysql' is not recognized`, double-check the folder path for typos and confirm you opened a **new** terminal after saving.

### Step 3 — Connect to MySQL for the first time

You have three ways to connect. Pick whichever you're comfortable with — they all reach the same server. During install you set a password for the **root** user (the all-powerful administrator account). You'll need that password now.

> **A note for our project.** The connections below all log in as **root**. That's expected for this verification step — root is for *administration* (creating databases, creating users). Later in this guide we create a dedicated, limited application user, `smartfnb_app`, that the Spring Boot backend uses at runtime. Don't run the application as root.

#### (a) MySQL Workbench — graphical

MySQL Workbench is the official point-and-click tool, and the installer typically sets up a connection for you automatically. Open it from the Start menu (it's a separate program, not something you launch from PowerShell).

1. Open **MySQL Workbench** from the Start menu.
2. On the home screen, under *MySQL Connections*, you'll see a pre-made tile named **Local instance MySQL80**. Click it.
3. When prompted, type your **root** password and click **OK**. (Tick *Save password in vault* if you want to skip typing it next time.)
4. You're connected when a query tab opens. The *Navigator* panel on the left shows your server's databases under the **Schemas** tab.

> **Jargon check.** In MySQL, the words **schema** and **database** mean the same thing. Workbench labels them *Schemas*; the command line calls them *databases*. They're interchangeable. (Our project database will be named `smartfnb_pos`.)

#### (b) `mysql` command-line client (CLI)

This is the classic text client and the one you'll use most for our project's scripts. It connects over the classic protocol on port **3306** (the port our JDBC URL `jdbc:mysql://localhost:3306/smartfnb_pos` also uses). In your new PowerShell window, run:

```powershell
mysql -u root -p
```

Breaking that down:
- `-u root` — log in as the user named `root`.
- `-p` — prompt me for a password.

Press `Enter`. You'll see `Enter password:`. Type your root password (nothing appears as you type — not even dots; that's normal and intentional) and press `Enter`. On success you land at the MySQL prompt:

```text
mysql>
```

#### (c) MySQL Shell — `mysqlsh`

MySQL Shell is a newer, more advanced client (it also speaks JavaScript and Python). It is a **separate program** from the classic `mysql` client. If you didn't add its folder to your PATH in Step 2, the easiest way to start it is from the Start menu (search for *MySQL Shell*), or run it by its full path:

```powershell
& "C:\Program Files\MySQL\MySQL Shell 8.0\bin\mysqlsh.exe" --sqlc -u root -p
```

(If you *did* add MySQL Shell's `bin` folder to your PATH, you can simply type `mysqlsh --sqlc -u root -p`.)

Breaking that down:
- `--sqlc` — start in **SQL mode using a classic session**, so it connects on port **3306** exactly like the `mysql` client above, and the SQL commands below behave identically. *(There is also a plain `--sql` flag, but it auto-detects the connection type and may connect over the newer X Protocol on port 33060 instead — for this project, prefer `--sqlc` so you stay on the same 3306 connection as the rest of the guide.)*
- `-u root` — log in as `root`.
- `-p` — prompt for a password.

Enter your root password when prompted. The prompt looks slightly different from the classic client:

```text
 MySQL  localhost:3306 ssl  SQL >
```

### Step 4 — Run a sample session and quit

Once you're at the prompt (from either the CLI in (b) or MySQL Shell in (c)), try these commands. Type each line including the trailing semicolon `;` — in SQL the semicolon marks the end of a statement, and the client won't run your command until it sees one.

```sql
SELECT VERSION();
```

This asks the server which version it is. Expect something like:

```text
+-----------+
| VERSION() |
+-----------+
| 8.0.xx    |
+-----------+
1 row in set (0.00 sec)
```

Next, list the databases that already exist:

```sql
SHOW DATABASES;
```

On a fresh install you'll see the four built-in system databases (do **not** delete or modify these — MySQL needs them):

```text
+--------------------+
| Database           |
+--------------------+
| information_schema |
| mysql              |
| performance_schema |
| sys                |
+--------------------+
4 rows in set (0.00 sec)
```

Don't worry that our project database, `smartfnb_pos`, isn't listed yet — we create it in a later section. Seeing these four confirms the server is healthy and you're genuinely connected.

When you're done, exit the client. Any of these works:

```sql
exit
```

or:

```sql
quit
```

In the classic `mysql` client you can also type `\q`. You'll see `Bye` and return to the normal PowerShell prompt.

> **Tip — semicolons and a stuck prompt.** If you press `Enter` after a line and the prompt changes to `    ->` (in the classic `mysql` CLI) instead of running, it means MySQL is still waiting for the end of your statement because you forgot the `;`. Just type `;` and press `Enter`, and it will run.

If all three checks passed — service *Running*, `mysql --version` works in a new terminal, and `SELECT VERSION();` returned a result — your MySQL install is verified and ready. In the next sections we'll create the `smartfnb_pos` database and the `smartfnb_app` user that the Smart F&B POS backend will use.

---

## 4. Creating the Project Database, User & Grants

Now that MySQL is installed and running, you'll create the actual **database** (in MySQL the words "database" and "schema" mean the same thing — a named container that holds all your tables) and a dedicated login account for the Smart F&B POS application to use.

You'll do this in two steps: first connect to MySQL as the all-powerful `root` administrator account (the one you set a password for during installation), then run a handful of SQL commands.

### Step 1 — Connect to MySQL as `root`

`mysql` is the command-line client (a text program that lets you type SQL and see results) that ships with MySQL Server. It lives in the `bin` folder. Open **PowerShell** (press the Windows key, type `powershell`, press Enter) and run:

```powershell
& "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -u root -p
```

What each part means:
- `& "..."` — in PowerShell, the `&` (call operator) runs a program whose path contains spaces. The quotes keep the path in one piece.
- `-u root` — log in as the user named `root`.
- `-p` — prompt me for a password. After you press Enter, MySQL asks `Enter password:`. Type your **root** password (nothing appears as you type — that's normal) and press Enter.

If it works, your prompt changes to:

```text
mysql>
```

That `mysql>` prompt means you are now inside the MySQL client and it's waiting for SQL. **Every SQL statement must end with a semicolon `;`** — that's how MySQL knows you've finished typing a command.

> Tip: If you'd rather not type the full path every time, you can add `C:\Program Files\MySQL\MySQL Server 8.0\bin` to your Windows `PATH` environment variable; then `mysql -u root -p` works from any folder. That's optional. (To add it permanently: press the Windows key, type "environment variables", open *Edit the system environment variables* → *Environment Variables…* → under *User variables* select `Path` → *Edit* → *New* → paste the folder path → OK. Then reopen PowerShell.)

### Step 2 — Create the database

At the `mysql>` prompt, run this exact statement:

```sql
CREATE DATABASE smartfnb_pos CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
```

What this does and why these exact values matter:
- `smartfnb_pos` — the database name this whole project uses. It must match the name in the JDBC URL (`jdbc:mysql://localhost:3306/smartfnb_pos`), so don't change it.
- **Character set** `utf8mb4` — a character set is the alphabet of symbols the database can store. `utf8mb4` is full Unicode: it can store any language plus emoji (the older `utf8` in MySQL is a broken 3-byte version that *cannot* store emoji, so always use `utf8mb4`). For a food-and-beverage app, this guarantees menu names, customer notes, and emoji all save correctly.
- **Collation** `utf8mb4_0900_ai_ci` — a collation is the set of rules for sorting and comparing text. `0900` refers to the Unicode 9.0.0 rules, `ai` = accent-insensitive (treats `e` and `é` as equal when comparing), `ci` = case-insensitive (treats `A` and `a` as equal). This is the modern default collation for `utf8mb4` in MySQL 8.0 and gives sensible, predictable text sorting and searching.

You should see:

```text
Query OK, 1 row affected (0.01 sec)
```

(The exact time in parentheses will vary — that's fine. `1 row affected` is the normal result for a successful `CREATE DATABASE`.)

### Step 3 — Create a dedicated, least-privilege application user

Run these three statements, one at a time (press Enter after each). Replace `<your-strong-password>` with a real, strong password you choose — this is a **true secret**, so the angle brackets are a placeholder you must replace, and the value must never be written into source code or committed to git:

```sql
CREATE USER 'smartfnb_app'@'localhost' IDENTIFIED BY '<your-strong-password>';
GRANT ALL PRIVILEGES ON smartfnb_pos.* TO 'smartfnb_app'@'localhost';
FLUSH PRIVILEGES;
```

> Password gotcha: the password goes inside single quotes (`'...'`). To keep life simple, pick a strong password made of letters, digits, and "safe" symbols like `_`, `-`, `.`, `!`, `#`, `%`. **Avoid single quotes (`'`) and backslashes (`\`) inside the password** — those characters have special meaning to SQL and would break the statement (or require escaping). The same plain password you choose here is exactly what you'll put in the `DB_PASSWORD` environment variable in Step 5.

What each line does:
- `CREATE USER 'smartfnb_app'@'localhost' IDENTIFIED BY '...'` — creates a new login account. A MySQL user is always a pair of **username + the host it's allowed to connect from**. Here `'smartfnb_app'@'localhost'` means "the user `smartfnb_app`, but only when connecting from this same machine (`localhost`)." Since your Spring Boot backend runs on the same machine as MySQL during development, `localhost` is exactly right and also safer (this account can't be used from another computer over the network). You'll see `Query OK, 0 rows affected`.
- `GRANT ALL PRIVILEGES ON smartfnb_pos.* TO 'smartfnb_app'@'localhost'` — gives this user permission to do everything (read, write, create tables, etc.) **but only inside the `smartfnb_pos` database**. The `smartfnb_pos.*` part means "every table in `smartfnb_pos`, and nothing else." This account has no power over any other database or over the server itself.
- `FLUSH PRIVILEGES` — tells MySQL to reload its in-memory permission tables so your changes take effect immediately. (Strictly speaking, `CREATE USER` and a database-level `GRANT` take effect right away on their own, but running `FLUSH PRIVILEGES` once at the end is a harmless, common habit.)

#### Why a dedicated user instead of just using `root`?

`root` can do *anything* to *every* database on the server — drop databases, create other users, change server settings. If your application connected as `root` and an attacker ever found a way in (for example through an SQL injection bug), they'd own the entire MySQL server, not just your app's data.

The `smartfnb_app` user follows the **principle of least privilege**: give an account only the access it actually needs, nothing more. Because it's scoped to just `smartfnb_pos`, the worst-case blast radius is contained to this one project's data, and `root` stays reserved for you (the human administrator) doing deliberate maintenance.

> Note on `GRANT ALL` and Flyway/Hibernate: this project uses **Flyway** to create and change tables via migration scripts (placed under `src/main/resources/db/migration`, i.e. `classpath:db/migration`), and Hibernate runs with `spring.jpa.hibernate.ddl-auto=validate` (it only *checks* that the schema matches the entities — it never creates or alters tables itself). Flyway needs to `CREATE`, `ALTER`, and `DROP` tables (and create foreign keys), so granting all privileges *within this single database* is appropriate and the cleanest setup for development.

### Step 4 — Verify everything was created

Still at the `mysql>` prompt, run these three checks.

**1. Confirm the database exists:**

```sql
SHOW DATABASES;
```

You should see `smartfnb_pos` listed among the built-in databases (`information_schema`, `mysql`, `performance_schema`, `sys`):

```text
+--------------------+
| Database           |
+--------------------+
| information_schema |
| mysql              |
| performance_schema |
| smartfnb_pos       |
| sys                |
+--------------------+
```

**2. Confirm the user exists:**

```sql
SELECT user, host FROM mysql.user;
```

`mysql.user` is the built-in system table that lists every account. Look for your new row (you'll also see several internal accounts such as `mysql.infoschema`, `mysql.session`, and `mysql.sys` — that's normal):

```text
+------------------+-----------+
| user             | host      |
+------------------+-----------+
| smartfnb_app     | localhost |
| root             | localhost |
| ...              | ...       |
+------------------+-----------+
```

Seeing `smartfnb_app` with host `localhost` confirms the account was created correctly.

**3. Confirm the grants:**

```sql
SHOW GRANTS FOR 'smartfnb_app'@'localhost';
```

You should see two lines: a baseline `USAGE` grant (which just means "this account is allowed to log in") and the `ALL PRIVILEGES` grant scoped to `smartfnb_pos`:

```text
+-----------------------------------------------------------------------+
| Grants for smartfnb_app@localhost                                     |
+-----------------------------------------------------------------------+
| GRANT USAGE ON *.* TO `smartfnb_app`@`localhost`                      |
| GRANT ALL PRIVILEGES ON `smartfnb_pos`.* TO `smartfnb_app`@`localhost` |
+-----------------------------------------------------------------------+
```

The key thing to confirm: the `ALL PRIVILEGES` line says `` `smartfnb_pos`.* `` (this one database) and **not** `*.*` (all databases). That proves the least-privilege scoping worked.

When you're done, leave the client by typing:

```sql
EXIT;
```

(`QUIT;` works too. For `EXIT`/`QUIT` the trailing semicolon is optional — both `EXIT` and `EXIT;` close the client.)

### Step 5 — Store the password as the `DB_PASSWORD` environment variable

The Smart F&B POS backend reads the database password from an environment variable named `DB_PASSWORD` — it is **never** hard-coded in `application.yml` or committed to git. An environment variable is a named value that lives in your operating system, outside your source code, so secrets stay out of version control.

To set it for the **current PowerShell session** (it disappears when you close the window — useful for a quick run):

```powershell
$env:DB_PASSWORD = "<your-strong-password>"
```

To set it **permanently for your Windows user account** (survives reboots; you only do this once):

```powershell
[Environment]::SetEnvironmentVariable("DB_PASSWORD", "<your-strong-password>", "User")
```

Important notes:
- Use the **same** password you typed in the `CREATE USER ... IDENTIFIED BY` statement above. If they don't match, the app won't be able to log in.
- The permanent (`"User"`) command does **not** update the PowerShell window you're currently in. After running it, **close and reopen** PowerShell (and your IDE, e.g. IntelliJ or VS Code) so the new variable is picked up. Then verify it's set with:

  ```powershell
  echo $env:DB_PASSWORD
  ```

  (`echo` here is PowerShell's alias for `Write-Output`; it should print your password back.)

- **Never** put this password into `application.yml`, `application.properties`, any committed file, a chat message, or a screenshot. The only places it should ever exist are: inside MySQL (as the user's credential) and in the `DB_PASSWORD` environment variable on your machine.

---

## 5. Connecting the Spring Boot Backend to MySQL

Now that MySQL is installed, the `smartfnb_pos` database exists, and the `smartfnb_app` user can log in, the last step is to tell the Spring Boot backend *how* to reach that database. This is done with two things: a **JDBC driver** (a Java library that knows how to "speak MySQL") and a **configuration file** that holds the connection details.

> **Jargon:** *JDBC* (Java Database Connectivity) is the standard Java API for talking to relational databases. A *JDBC driver* is the specific implementation for one database engine — here, MySQL. A *datasource* is just the set of settings (URL, username, password) Spring uses to open connections.

### Step 1 — Add the MySQL JDBC driver to Maven

The backend uses Maven (a build tool that downloads Java libraries for you). Open the project's `pom.xml` file and make sure this dependency is present inside the `<dependencies>` block:

```xml
<dependency>
    <groupId>com.mysql</groupId>
    <artifactId>mysql-connector-j</artifactId>
    <scope>runtime</scope>
</dependency>
```

- `com.mysql:mysql-connector-j` is the official MySQL JDBC driver (the renamed successor of the old `mysql-connector-java`).
- `<scope>runtime</scope>` means the driver is **not** needed to *compile* your code (your code never imports MySQL classes directly — Hibernate does), but it **is** needed when the application actually *runs*. This keeps your compile-time classpath clean while still shipping the driver in the final build.

You usually do **not** specify a `<version>` here because Spring Boot's parent POM manages it for you and picks a version compatible with your Boot release.

### Step 2 — Configure the connection in `application.yml`

Spring Boot reads its settings from a file at `src/main/resources/application.yml` (YAML format — indentation-sensitive; use spaces, never tabs). Add (or merge) the following block:

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/smartfnb_pos?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
    username: smartfnb_app
    password: ${DB_PASSWORD}
    driver-class-name: com.mysql.cj.jdbc.Driver
  jpa:
    hibernate:
      ddl-auto: validate
  flyway:
    enabled: true
    locations: classpath:db/migration
```

Save the file. That single block is the entire wiring between Spring Boot and MySQL.

> **Note on the Hibernate dialect:** with Spring Boot 3.x (which uses Hibernate 6), you normally do **not** need to set `spring.jpa.properties.hibernate.dialect` at all — Boot auto-detects the correct MySQL dialect from the JDBC connection. If you ever do set it explicitly, use `org.hibernate.dialect.MySQLDialect` (the older versioned name `MySQL8Dialect` is deprecated in Hibernate 6). Leaving it out, as above, is the recommended choice.

### Step 3 — Understand each setting (do not skip this)

**The `url` and its query parameters.** A JDBC URL has the shape `jdbc:mysql://<host>:<port>/<database>?<param>=<value>&<param>=<value>`. Ours points at `localhost`, port `3306`, database `smartfnb_pos`. Everything after the `?` is a connection option:

- `useSSL=false` — turns off TLS/SSL encryption for the connection. For **local development** on your own machine this is fine and avoids "SSL connection... certificate" warnings. (In production you would enable SSL — the modern equivalent is `sslMode=REQUIRED`.) Note that with Connector/J 8.x, `useSSL` is a legacy option superseded by `sslMode`, but `useSSL=false` still works and is the simplest thing for a beginner to read.
- `allowPublicKeyRetrieval=true` — MySQL 8.0 defaults to the `caching_sha2_password` authentication plugin. When you connect *without* TLS, the driver must fetch the server's public key to encrypt your password during the handshake. Without this flag you get the error `Public Key Retrieval is not allowed`. It must be paired with `useSSL=false` for local dev.
- `serverTimezone=UTC` — tells the driver to interpret/store timestamps in UTC. Connector/J 8.x can usually auto-detect the server time zone, but pinning `UTC` explicitly avoids the error `The server time zone value '...' is unrecognized or represents more than one time zone` and makes timestamps consistent regardless of your machine's locale.

> **Why the `&` looks odd in YAML:** the `&` is a literal part of the URL and is perfectly valid here because the whole value is a plain (unquoted) string. You do not need to quote or escape it. (`&` only has special meaning in YAML when it is the *first* character of a value, where it would start an anchor — that is not the case here.)

**`username` / `password`.** The app logs in as `smartfnb_app` (the limited application account, **not** `root`). The password is written as `${DB_PASSWORD}` — this is a placeholder that Spring resolves from an environment variable at startup. The real password is **never** written into the file, so the file can be safely committed to Git. (Setting `DB_PASSWORD` is Step 4.)

**`jpa.hibernate.ddl-auto: validate`.** Hibernate is the ORM (Object-Relational Mapper) that maps Java classes to database tables. The `ddl-auto` setting controls whether Hibernate touches the schema:
- `validate` — Hibernate **only checks** that the existing tables match your Java entities and refuses to start if they don't. It will **never create, alter, or drop** anything.
- This is mandatory for this project: the schema is owned exclusively by **Flyway migrations**, never by Hibernate. Do not change this to `update` or `create` — doing so can silently corrupt or diverge the schema.

**`flyway.enabled: true` and `locations`.** Flyway is the migration tool that builds and versions the schema. On startup it runs every SQL migration script found on the classpath under `db/migration` (physically the folder `src/main/resources/db/migration`) in version order, creating the tables that Hibernate then validates against. `classpath:db/migration` is the runtime path that maps to that source folder, and it is the project's required Flyway location.

The startup order is what makes this work: **Flyway runs first** (builds/updates the tables) → **Hibernate validates second** (confirms they match your entities).

### Step 4 — Provide the `DB_PASSWORD` environment variable on Windows

Spring will fail to start if `DB_PASSWORD` is not set, because `${DB_PASSWORD}` would have nothing to resolve to. Use the same password you set for the `smartfnb_app` user. Below, `<your-strong-password>` is a **true secret** — replace the whole thing (including the angle brackets) with the actual password, keeping the surrounding double quotes.

**Option A — current PowerShell session only (temporary).** This lasts until you close the window. Good for a quick run:

```powershell
$env:DB_PASSWORD = "<your-strong-password>"
```

Verify it is set (note: this prints the secret to the screen, so don't do it where someone can see):

```powershell
echo $env:DB_PASSWORD
```

Then start the app from that **same** PowerShell window so it inherits the variable (see Step 5 for the exact command on Windows).

**Option B — permanent, for your user account.** This persists across reboots and new terminals. Run once:

```powershell
setx DB_PASSWORD "<your-strong-password>"
```

`setx` writes the variable to your Windows user profile permanently. **Important:** `setx` does **not** affect the terminal you ran it in — it only applies to processes started *afterward*. You must **close and reopen** the terminal (and **restart your IDE**, e.g. IntelliJ IDEA or VS Code) so the new process picks up the value. To confirm in a fresh terminal:

```powershell
echo $env:DB_PASSWORD
```

**Option C — permanent, via the GUI (no command line).** Press `Win`, type `environment variables`, open **"Edit the system environment variables"** → **Environment Variables…** button → under **User variables** click **New…** → set **Variable name** = `DB_PASSWORD`, **Variable value** = your password → click **OK** on every dialog to save. Again, **restart your terminal and IDE** afterward.

> **Security reminder:** never paste the real password into `application.yml`, into source files, or into chat/commits. Only the environment variable holds the secret. The config file holds only the `${DB_PASSWORD}` reference.

### Step 5 — Run and confirm the connection

With `DB_PASSWORD` set, start the backend. On Windows, run the Maven Wrapper using its `.cmd` script — the bare `./mvnw` file is the Unix/Linux shell script and will not run in PowerShell:

```powershell
.\mvnw.cmd spring-boot:run
```

> If you are using **Git Bash** instead of PowerShell, use `./mvnw spring-boot:run` there. If your project has no Maven Wrapper files (`mvnw.cmd` / `mvnw`), use a system-installed Maven instead: `mvn spring-boot:run`.

Watch the startup log. A healthy first run looks roughly like this:

```text
HikariPool-1 - Starting...
HikariPool-1 - Start completed.
Flyway Community Edition ... by Redgate
Successfully validated N migrations
Current version of schema `smartfnb_pos`: << Empty Schema >>
Migrating schema `smartfnb_pos` to version ...
```

On later runs, when there are no new migrations to apply, you will instead see a line like `Schema "smartfnb_pos" is up to date. No migration necessary.` — that is also a success.

(`HikariPool` is the connection pool Spring Boot uses by default — it keeps a small set of reusable database connections open instead of opening a new one per request.)

If startup **fails**, match the error to its cause:

| Error message contains | Likely cause / fix |
|---|---|
| `Public Key Retrieval is not allowed` | `allowPublicKeyRetrieval=true` is missing from the URL. |
| `The server time zone value ... is unrecognized` | `serverTimezone=UTC` is missing from the URL. |
| `Access denied for user 'smartfnb_app'@'localhost'` | Wrong/empty `DB_PASSWORD`, or the user/grants weren't created. Re-check Step 4 and the user setup. |
| `Could not resolve placeholder 'DB_PASSWORD'` | The environment variable isn't set in *this* process. After `setx`, you forgot to restart the terminal/IDE. |
| `Unknown database 'smartfnb_pos'` | The schema wasn't created yet — create the database before running the app. |
| `Schema-validation: missing table [...]` | Hibernate `validate` ran but tables don't match. Ensure Flyway is enabled and your migrations have run. |

Once you see Flyway validate/migrate and Hibernate start without complaint, the Spring Boot backend is correctly connected to MySQL.

---

## 6. Understanding Flyway Migrations

So far you have installed MySQL and created a database. But how does the **schema** (the tables, columns, indexes, and constraints that make up your database) actually get created? You could type `CREATE TABLE ...` by hand in the MySQL client — but that is error-prone, impossible to repeat reliably, and there is no record of what changed or when. The Smart F&B POS project solves this with **Flyway**.

### What Flyway is (in plain words)

**Flyway** is a *database migration tool*. A **migration** is just a small, numbered `.sql` file that describes one change to the database — for example "create the `orders` table" or "add an `email` column to `users`". You write these files once, commit them to Git alongside the rest of the code, and Flyway runs them for you.

The key ideas:

- **The schema is defined in code, not by hand.** Nobody logs into MySQL and types `CREATE TABLE` manually. Every structural change to the database lives in a versioned `.sql` file in the repository.
- **Migrations run automatically on application startup.** When the Spring Boot app boots, Flyway looks at the database, figures out which migrations have *not* yet been applied, and runs the missing ones in order — before Hibernate or any of your code touches the database.
- **The database becomes reproducible.** A brand-new, empty `smartfnb_pos` database plus the full set of migration files always produces the *exact same* schema, on every developer's machine and on the server. No "works on my machine" surprises.

### What makes Flyway run in this project

Flyway is not magic — Spring Boot only runs it automatically when the Flyway libraries are on the **classpath** (the set of `.jar` files and resources the running app can see). Spring Boot's auto-configuration detects them and wires everything up. This project's `pom.xml` therefore declares two Maven dependencies:

```xml
<dependency>
    <groupId>org.flywaydb</groupId>
    <artifactId>flyway-core</artifactId>
</dependency>
<dependency>
    <groupId>org.flywaydb</groupId>
    <artifactId>flyway-mysql</artifactId>
</dependency>
```

The first, `flyway-core`, is the engine itself. The second, `flyway-mysql`, is **required for MySQL 8.0**: since Flyway 9.0 the database-specific support was split into separate modules, and without `flyway-mysql` on the classpath Flyway will refuse to run against MySQL with an "Unsupported Database" error. If your app starts but no migrations run, a missing or mis-typed dependency here is the first thing to check.

### Where the files live

In this project, every migration file goes in exactly one folder:

```text
src/main/resources/db/migration
```

On the Java **classpath** this folder is referenced as `classpath:db/migration`. That is the default location Flyway scans, and the project relies on that default — so do not move it. (If the folder does not exist yet, create it now; folder and file names are case-sensitive on some systems, so match them exactly.)

### The naming convention (get this exactly right)

Flyway decides the order to run files purely from their **filenames**, so the naming is strict. A versioned migration looks like this:

```text
V1__init.sql
V2__add_orders.sql
V3__add_email_to_users.sql
```

Break that name into its parts:

1. **`V`** — a **capital letter V**. It marks the file as a *versioned* migration. Lowercase `v` will not work.
2. **`1`, `2`, `3`** — the **version number**. Flyway runs them in numeric order: V1 first, then V2, then V3. Versions must be unique.
3. **`__`** — a **double underscore** (two underscore characters). This separates the version from the description. A single underscore is a common mistake and will break parsing.
4. **`init`, `add_orders`** — a short human-readable **description**. Use underscores for spaces. This part is for humans; Flyway ignores it when ordering.
5. **`.sql`** — the file extension.

So the full pattern is: `V` + version + `__` + description + `.sql`.

### How Flyway remembers what it has already done

The first time Flyway runs, it creates a special bookkeeping table in your database called **`flyway_schema_history`**. Every time it successfully applies a migration, it writes a row into that table recording the version, the description, a checksum of the file's contents, who ran it, and when.

On the next startup Flyway reads that table, sees that (say) V1 and V2 are already recorded, and only runs V3 onward. This is how it avoids running the same migration twice. You normally never touch this table by hand — just know that it exists and that it is the source of truth for "what has already been applied."

### THE GOLDEN RULE: never edit an applied migration

> **Once a migration file has been applied to *any* shared database, treat it as frozen forever. Never change it. To change the schema, add a NEW versioned file.**

Why this matters: remember that Flyway stores a **checksum** (a fingerprint of the file's contents) in `flyway_schema_history`. If you later edit `V2__add_orders.sql`, its checksum no longer matches what was recorded, and on the next startup Flyway will fail with a "migration checksum mismatch" / "validation failed" error, refusing to start the app. That is a feature, not a bug — it protects you from two machines silently having different schemas.

So if you applied V2 and then realize the `orders` table needs another column, you do **not** open V2. You create:

```text
V3__add_total_to_orders.sql
```

with an `ALTER TABLE` statement inside. The history of your schema is the *sum* of all the migration files, applied in order — much like a series of Git commits that you never rewrite.

(The only time editing is acceptable is while you are still drafting a migration locally and it has *not yet been applied anywhere* — not committed, not run on a shared DB. The moment it lands in a database someone else also uses, it is frozen.)

### A real first migration: `V1__init.sql`

Here is a complete, valid first migration. Create the file at `src/main/resources/db/migration/V1__init.sql` and paste this in. It creates a simple `users` table using the project's character set and collation, with a primary key:

```sql
-- V1__init.sql
-- First migration for Smart F&B POS: create the users table.

CREATE TABLE users (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    username    VARCHAR(100) NOT NULL,
    full_name   VARCHAR(255) NOT NULL,
    created_at  DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_users PRIMARY KEY (id),
    CONSTRAINT uq_users_username UNIQUE (username)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;
```

A few notes on what each piece means, since this is your first one:

- **`id BIGINT NOT NULL AUTO_INCREMENT` + `PRIMARY KEY (id)`** — the **primary key** is the column that uniquely identifies each row; `AUTO_INCREMENT` makes MySQL fill it in automatically (1, 2, 3, …). In MySQL an `AUTO_INCREMENT` column must be a key, which the `PRIMARY KEY (id)` constraint here satisfies.
- **`created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)`** — a timestamp column. The `(6)` keeps microsecond precision, and `DEFAULT CURRENT_TIMESTAMP(6)` tells MySQL to fill in the current time automatically when a row is inserted. (The precision number after `DATETIME` and after `CURRENT_TIMESTAMP` must match.)
- **`ENGINE = InnoDB`** — the storage engine that supports transactions and foreign keys. This is the MySQL 8.0 default, but stating it explicitly is good practice.
- **`DEFAULT CHARSET = utf8mb4` and `COLLATE = utf8mb4_0900_ai_ci`** — the project's standard character set and collation. **`utf8mb4`** is the full Unicode character set (it can store emoji and any language); the **collation** `utf8mb4_0900_ai_ci` defines how text is compared and sorted (`ai` = accent-insensitive, `ci` = case-insensitive). This is also MySQL 8.0's own default collation for `utf8mb4`, but setting it explicitly on every table keeps your whole schema consistent regardless of server defaults.

When you start the Spring Boot app, Flyway will run this file, create the `users` table, and record version `1` in `flyway_schema_history`. Run the app again and nothing happens — V1 is already applied.

### How this pairs with `ddl-auto=validate`

This project is built on a clear division of labor:

- **Flyway builds and evolves the schema.** It is the *only* thing allowed to create or change tables.
- **Hibernate (JPA) only checks the schema; it never changes it.** This is what the setting `spring.jpa.hibernate.ddl-auto=validate` means.

`ddl-auto` controls what Hibernate does to the database schema at startup. Common values are `create` and `update` (Hibernate generates/alters tables itself) — but this project **never** uses those, because that would put Hibernate and Flyway in conflict over who owns the schema. Instead we use **`validate`**: on startup Hibernate looks at every `@Entity` class in your Java code and checks that a matching table and columns already exist in the database. If your `User` entity expects a `username` column and Flyway's migrations never created it, the app **fails fast at startup** with a clear validation error, instead of failing mysteriously later at runtime.

The startup order makes this work cleanly: Flyway runs first and brings the schema up to date, then Hibernate validates the now-current schema against your entities. So the loop for any schema change is:

1. Add a new `Vn__description.sql` migration describing the change.
2. Add or update the matching `@Entity` Java class so it lines up with that SQL.
3. Start the app — Flyway applies the migration, then Hibernate validates that the entities and the real tables agree.

If the two ever drift apart, `validate` catches it immediately — which is exactly the safety net this project wants.

---

## 7. Everyday Operations: Start/Stop, Backup & Restore

Once MySQL is installed and your `smartfnb_pos` database exists, most days you only need a handful of routine tasks: turning the database server on and off, making a backup, restoring from a backup, running a `.sql` script, and occasionally poking at the data by hand. This section covers all of those for Windows 11.

A quick note on vocabulary before we start:

- **MySQL Server** is a background program (a Windows *service*) that runs all the time and listens on a network port (`3306`). Your Spring Boot app talks to it over that port. If the service is stopped, your app cannot connect and you will see "Connection refused" errors.
- A **service** on Windows is just a program that runs in the background without a window, managed by the operating system. Our MySQL service is named **`MySQL80`** (the installer named it that).
- **`mysqldump`** and **`mysql`** are two command-line tools that ship with MySQL. They live in `C:\Program Files\MySQL\MySQL Server 8.0\bin`. `mysqldump` makes backups; `mysql` runs SQL and restores backups.

> Important PowerShell gotcha (read this once, it explains the command style below): PowerShell handles file redirection differently from the old `cmd.exe` prompt, and getting it wrong silently corrupts backups.
> - The `<` "read a file into a program" operator **does not work in PowerShell** — it errors with `The '<' operator is reserved for future use.`
> - The `>` "write output to a file" operator in Windows PowerShell saves text as **UTF-16** with a hidden byte-order mark, which produces a broken `.sql` file that may fail to restore.
>
> To stay safe, this guide does **not** use `<` or `>` with these tools. Instead it uses MySQL's own built-in options (`--result-file` to write a backup, and `source` to read a script), which always produce and read correct UTF-8 files. If you ever see those operators in another tutorial, that tutorial assumed the old `cmd.exe` Command Prompt, not PowerShell.

### Starting, stopping, and restarting the server

You can control the `MySQL80` service from PowerShell. **Right-click PowerShell and choose "Run as administrator"** — starting and stopping services requires admin rights, and these commands will fail with an "Access is denied" error otherwise.

Open an **administrator PowerShell** window and use:

```powershell
# Start the MySQL server
net start MySQL80

# Stop the MySQL server
net stop MySQL80
```

There is no single "restart" command with `net`, so to restart you stop and then start:

```powershell
# Restart = stop, then start
net stop MySQL80
net start MySQL80
```

PowerShell also has its own cmdlets (a *cmdlet* is just a built-in PowerShell command) that do the same thing and can restart in one line:

```powershell
Start-Service   MySQL80
Stop-Service    MySQL80
Restart-Service MySQL80
```

To **check whether the server is currently running** (you do *not* need admin rights just to check), run:

```powershell
Get-Service MySQL80
```

You will see output like this:

```text
Status   Name               DisplayName
------   ----               -----------
Running  MySQL80            MySQL80
```

The `Status` column tells you everything: `Running` means the database is up and your app can connect; `Stopped` means it is off.

**Prefer a graphical tool?** Press `Win + R`, type `services.msc`, and press Enter. This opens the Windows "Services" window. Scroll to **MySQL80**, click it, and use the **Start / Stop / Restart** links on the left or right-click it for the same options. Here you can also set its **Startup type** (double-click the service to find it) — leave it on **Automatic** so MySQL starts by itself every time Windows boots, which is what you want during development.

### Backing up the project database

A **backup** is a single text file that contains all the SQL commands needed to rebuild your database from scratch — every table and every row. You make one with `mysqldump`.

First, create a folder to hold backups (do this once):

```powershell
New-Item -ItemType Directory -Force -Path C:\backups
```

Now create the backup. The MySQL server must be **running** for this to work. Notice we use `--result-file=...` instead of the `>` redirect — this writes the file directly through `mysqldump`, in correct UTF-8, avoiding the PowerShell encoding problem described above:

```powershell
mysqldump -u root -p --result-file=C:\backups\smartfnb_pos_backup.sql smartfnb_pos
```

Let's decode that line:

- `mysqldump` — the backup tool.
- `-u root` — connect as the user `root` (the master administrator account you set during installation). You could also back up as your application user `smartfnb_app`, but `root` is simplest since it can always read everything.
- `-p` — **prompt me for the password.** After you press Enter, you will see `Enter password:`. Type the `root` password and press Enter. Nothing appears on screen as you type — that is normal and a security feature, not a frozen terminal. Never put the password directly after `-p` on the command line (for example `-pMyPass`), as it would be visible on screen and saved in your shell history.
- `--result-file=C:\backups\smartfnb_pos_backup.sql` — write the backup to this file. This **overwrites** the file if it already exists, so for keeping history use a dated filename (see scheduling below).
- `smartfnb_pos` — the name of the database to back up. (With `mysqldump`, the database name must come *after* the options.)

If you get an error like `'mysqldump' is not recognized`, it means Windows can't find the tool. Either add `C:\Program Files\MySQL\MySQL Server 8.0\bin` to your `PATH` (covered earlier in this guide), or run it with the full path:

```powershell
& "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysqldump.exe" -u root -p --result-file=C:\backups\smartfnb_pos_backup.sql smartfnb_pos
```

(The `&` at the start is PowerShell's *call operator*. You need it whenever the program's path is written as a quoted string — which it must be here because `C:\Program Files\...` contains a space.)

When the command finishes with no error message, you have a complete backup. Open `C:\backups\smartfnb_pos_backup.sql` in any text editor and you'll see readable `CREATE TABLE` and `INSERT` statements — proof it worked.

### Restoring the project database

Restoring replays that backup file back into the database. The crucial thing to understand: **the target database must already exist before you restore into it.** A `mysqldump` backup made the way we did above (dumping a single named database) contains the *contents* of `smartfnb_pos` but not the command to create the empty `smartfnb_pos` schema itself.

So if you are restoring onto a fresh machine (or after deleting the database), first recreate the empty database with the project's exact character set and collation:

```powershell
mysql -u root -p -e "CREATE DATABASE IF NOT EXISTS smartfnb_pos CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;"
```

(`-e` means "execute this one SQL statement and exit." A *character set* defines which letters and symbols can be stored — `utf8mb4` supports all languages and emoji; a *collation* such as `utf8mb4_0900_ai_ci` defines how text is sorted and compared. These are the exact values this project uses everywhere.)

Then restore the data. Because PowerShell's `<` operator does not work, we tell the `mysql` client to read the file itself with its built-in `source` command:

```powershell
mysql -u root -p smartfnb_pos -e "source C:/backups/smartfnb_pos_backup.sql"
```

Two things to note:

- After `mysql` the word `smartfnb_pos` selects which database to run the script against, so every statement in the file applies to `smartfnb_pos`.
- Inside the quoted `source` command, write the path with **forward slashes** (`C:/backups/...`). MySQL's `source` treats a backslash as an escape character, so backslashes in the path can be misread; forward slashes work on Windows and avoid that trap.

You'll be prompted for the `root` password just like before. When it finishes, the data is restored.

If you prefer to type the path with backslashes, the reliable alternative is to let the old Command Prompt do the redirection from inside PowerShell:

```powershell
cmd /c "mysql -u root -p smartfnb_pos < C:\backups\smartfnb_pos_backup.sql"
```

Here `cmd /c "..."` hands the whole command to `cmd.exe`, which *does* support the `<` input operator. This is the only context in which `<` is safe on Windows for these tools.

> Warning: Restoring writes into an existing database. If a table already exists, the backup's commands may overwrite or conflict with current data. For a clean restore, drop and recreate an empty `smartfnb_pos` first (`DROP DATABASE smartfnb_pos;` then the `CREATE DATABASE ...` above), then restore into it.

### Running any .sql script file

The same `source` technique runs *any* SQL script — a one-off data fix, a sample-data file, or a query collection a teammate sent you:

```powershell
mysql -u root -p smartfnb_pos -e "source C:/path/to/file.sql"
```

Replace `C:/path/to/file.sql` with the real path to your script (forward slashes, as explained above). The script runs against the `smartfnb_pos` database. The `cmd /c "... < ..."` form shown in the restore section works here too if you prefer.

> Important for this project: do **not** hand-run scripts to change the schema (creating or altering tables). Smart F&B POS manages all schema changes through **Flyway migrations** stored in `src/main/resources/db/migration` (referenced in the app as `classpath:db/migration`), applied automatically when the Spring Boot app starts. Hibernate is set to `spring.jpa.hibernate.ddl-auto=validate` (it checks that the database matches the entities but never changes the schema). Manually editing tables will make Flyway, Hibernate, and the app's expectations disagree — and can break startup. Use `mysql ... -e "source ..."` for queries, reports, and inspecting data — not for structural changes.

### Viewing and editing data visually in MySQL Workbench

**MySQL Workbench** is the free graphical app bundled with MySQL. It's the friendliest way to look at your data without writing commands. To browse `smartfnb_pos`:

1. Open **MySQL Workbench** from the Start menu.
2. On the home screen, click your saved connection tile (the **Local instance MySQL80** connection created during setup). Enter the `root` password if prompted.
3. In the left sidebar, find the **Schemas** tab (a *schema* is the same thing as a database in MySQL). Expand **`smartfnb_pos`**, then expand **Tables**. You'll see all your tables listed.
4. To see what's inside a table, hover over its name and click the small **table/grid icon** that appears, or **right-click the table > "Select Rows - Limit 1000"**. The rows appear in a results grid on the right.
5. In that results grid you can **edit a cell** by double-clicking it, type a new value, then click **Apply** at the bottom-right to save the change to the database (Workbench shows you the exact SQL it will run before committing).
6. To run your own SQL, click into the **query tab** (the large editing area at the top), type a statement such as `SELECT * FROM menu_items;`, and click the **lightning-bolt** button (or press `Ctrl + Enter`) to execute it. Results show below.

Workbench is excellent for inspecting and lightly editing *data*. As above, leave **table structure** to Flyway migrations.

### Scheduling automatic backups

To back up automatically every night, use **Task Scheduler** together with a small backup script. Because an unattended job cannot type a password interactively, this approach has to store credentials — do it the safe way using a MySQL *option file* rather than putting the password on the command line.

1. Create a protected option file, for example `C:\backups\mysql-backup.cnf`, containing the login. (A `.cnf` *option file* is how MySQL tools read settings without you typing them.)

   ```text
   [client]
   user=root
   password=<your-root-password>
   ```

   Replace `<your-root-password>` with the real password (a true secret — keep this file in a folder only your account can read, and never commit it to Git).

2. Save this one-line backup script as `C:\backups\backup.ps1`. It builds a dated filename so each day's copy is kept instead of overwritten:

   ```powershell
   & "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysqldump.exe" --defaults-extra-file=C:\backups\mysql-backup.cnf --result-file="C:\backups\smartfnb_pos_$(Get-Date -Format yyyy-MM-dd).sql" smartfnb_pos
   ```

   `--defaults-extra-file=...` tells `mysqldump` to read the username and password from your `.cnf` file, so no secret ever appears on the command line or in logs.

3. Open **Task Scheduler** (`Win + R` > `taskschd.msc`), choose **Create Basic Task**, give it a daily **trigger** (the time it runs), and set its **action** to **Start a program** with:
   - Program/script: `powershell.exe`
   - Add arguments: `-NoProfile -ExecutionPolicy Bypass -File "C:\backups\backup.ps1"`

The task will now run the script every night and drop a dated `.sql` backup into `C:\backups`. Treat that folder and the `.cnf` file as sensitive, since together they can read your whole database.

---

## 8. Security & Good Practices

A database is where all your real business data lives — orders, payments, customers. Treating it carelessly is one of the easiest ways to leak data or get hacked. None of the practices below are hard; they just need to be done from day one. Follow them in order.

### Never run the app as `root`

`root` is MySQL's all-powerful superuser (it can drop every database, create users, read everything). You used it only to do the initial setup. From now on, the **Smart F&B POS** application connects as the limited user `smartfnb_app`.

- Think of `root` like the master key to the whole building. You don't hand the master key to every employee — you give them a key to just their own room.
- If the app's credentials ever leak (e.g. a stolen laptop, a logged config), a limited user can damage one database; `root` can destroy everything.

### Use strong, unique passwords

A "strong" password is long and not guessable. A "unique" password is used in exactly one place — never reused.

- Make `smartfnb_app`'s password at least 16 characters with a mix of letters, numbers, and symbols. Generate one randomly rather than inventing it yourself.
- Generate a random 24-character password in PowerShell:

```powershell
# Picks 24 random characters from letters, digits, and a set of symbols
-join ((48..57) + (65..90) + (97..122) + (33,35,36,37,42,43,45,61,63,64) |
  Get-Random -Count 24 |
  ForEach-Object { [char]$_ })
```

  Copy the result and store it in your password manager — you will need it again. (If a symbol like `%` or `$` ends up in the password, be careful when you later type it inside double-quoted PowerShell strings, because PowerShell treats `$` specially. Using single quotes around the password avoids that — see the next section.)
- Never reuse the `root` password, your Windows login password, or a password from any other system.

### Keep secrets out of source code and git

A "secret" is anything that grants access: passwords, API keys, tokens. The cardinal rule is that secrets must **never** be written into files that get committed to git, because git keeps history forever — deleting a password later does not remove it from past commits.

- The app reads its DB password from the `DB_PASSWORD` environment variable. An environment variable is a named value the operating system hands to a program at startup, so it lives outside your code.
- In `application.yml`, reference the variable instead of writing the password:

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/smartfnb_pos
    username: smartfnb_app
    password: ${DB_PASSWORD}   # value comes from the OS, never stored here
    driver-class-name: com.mysql.cj.jdbc.Driver
```

- Set `DB_PASSWORD` for your current PowerShell session before running the app (this lasts only until you close the window):

```powershell
$env:DB_PASSWORD = '<your-strong-password>'
```

  Replace `<your-strong-password>` with the real password — that placeholder is the only thing you substitute. Use **single quotes** as shown so PowerShell does not try to interpret characters such as `$` inside the password.
- Make sure files that *might* contain secrets are ignored by git. Confirm your `.gitignore` includes lines like:

```text
.env
*.env
application-local.yml
application-local.properties
```

- If you ever commit a secret by accident, treat it as compromised: change that password in MySQL immediately. Do not assume "no one saw it."

### Least privilege: grant only what the app needs

"Least privilege" means a user gets the minimum permissions required to do its job — nothing more. The app only ever touches the `smartfnb_pos` database, so that is all it should be allowed to touch.

- Grant `smartfnb_app` rights on `smartfnb_pos.*` (the `.*` means "every table in that one database") and nothing else:

```sql
-- Run this in the MySQL client while logged in as root
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, INDEX, DROP, REFERENCES
  ON smartfnb_pos.*
  TO 'smartfnb_app'@'localhost';
```

  These cover normal data operations plus the `CREATE`/`ALTER`/`INDEX`/`DROP`/`REFERENCES` that Flyway needs to apply schema migrations (your migration scripts live in `src/main/resources/db/migration`). Hibernate is set to `ddl-auto=validate`, so it never changes the schema itself — it only checks that the tables match your entities. Only Flyway changes the schema.
- You do **not** need to run `FLUSH PRIVILEGES` after a `GRANT`. `GRANT` updates the in-memory privileges immediately; `FLUSH PRIVILEGES` is only needed if you edit the grant tables directly, which you are not doing here.
- Do **not** grant global, server-wide rights (such as `GRANT ... ON *.*`, `WITH GRANT OPTION`, `SUPER`, or `FILE`). The app has no business managing other databases or other users. Note that the `DROP` privilege above is scoped to `smartfnb_pos.*`, so it only lets the app drop objects inside that one database — never another database.
- Verify exactly what the user can do:

```sql
SHOW GRANTS FOR 'smartfnb_app'@'localhost';
```

### Keep MySQL bound to localhost for local development

MySQL listens for connections on a network address. `bind-address` controls *which* network interface it accepts connections on. For local development you want it reachable only from your own machine.

- Confirm or set this in MySQL's config file `C:\ProgramData\MySQL\MySQL Server 8.0\my.ini` (note: `ProgramData` is a hidden system folder; type the path directly into Explorer or your editor's "Open file" box). Find the `[mysqld]` section and make sure it contains:

```text
[mysqld]
bind-address = 127.0.0.1
```

  `127.0.0.1` is the special "this computer only" address (also called *localhost*). With this set, no other device on the network can reach your MySQL — only programs on your own PC.
- After editing `my.ini`, restart the service so the change takes effect. Run PowerShell **as Administrator** (right-click PowerShell → "Run as administrator"), because restarting a Windows service requires elevated rights:

```powershell
Restart-Service MySQL80
```

- **Never expose port 3306 to the internet or to public/coffee-shop Wi-Fi.** Port 3306 is MySQL's default network door. Do not open it in Windows Firewall, do not port-forward it on your router, and do not connect to it over untrusted Wi-Fi. Exposed MySQL servers are scanned and attacked constantly.

### Keep MySQL 8.0 patched and up to date

Security holes are found in all software over time; updates fix them. An outdated database is a known, published target.

- Use **MySQL Installer** (the same tool you installed with) to apply updates: open it from the Start menu, click **Catalog** to refresh the list of available versions, then use the **Upgrade** action to install newer 8.0 releases.
- Apply updates periodically (e.g. monthly). Read the release notes first, and always take a backup before upgrading (see below).

### Take regular backups — and test a restore

A backup you have never restored is just a hope. The only way to know a backup works is to actually restore it somewhere.

- Create a backup with `mysqldump`, MySQL's built-in export tool. Run it from PowerShell using the full path to the program (the backtick `` ` `` at the end of each line is PowerShell's line-continuation character, letting one command span several lines):

```powershell
& "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysqldump.exe" `
  -u root -p `
  --databases smartfnb_pos `
  --routines --events --single-transaction `
  --result-file="C:\backups\smartfnb_pos_2026-06-15.sql"
```

  (Create the `C:\backups` folder first if it does not exist, e.g. `New-Item -ItemType Directory -Path C:\backups`.) `--single-transaction` takes a consistent snapshot without locking the tables; `--routines --events` includes stored routines and scheduled events. The `-p` flag makes it prompt you for the root password.
- Store backups somewhere separate from the database (a different drive, or encrypted cloud storage). Keep more than one, dated.
- **Test the restore** into a throwaway database so you know the file is good. Note: PowerShell does **not** support the `<` input-redirection used in older tutorials (it will error with "The '<' operator is reserved for future use"). Instead, pipe the file in with `Get-Content`:

```powershell
# 1) Create a scratch database
& "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -u root -p -e "CREATE DATABASE restore_test CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;"

# 2) Load the dump into it (Get-Content replaces the unsupported '<' redirection)
Get-Content "C:\backups\smartfnb_pos_2026-06-15.sql" | & "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -u root -p restore_test
```

  If the data loads cleanly, your backup is real. Afterward, drop the scratch database:

```powershell
& "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -u root -p -e "DROP DATABASE restore_test;"
```

### Use separate users and passwords per environment

An "environment" is a distinct deployment of the system — for example **dev** (your laptop, where you experiment) and **prod** (the live restaurant, with real orders and money). Each must have its own DB user and its own password.

- Never let the dev environment connect to the prod database, and never share one password across both. If a developer's machine is compromised, prod must stay safe.
- Concretely: `smartfnb_app@localhost` with a dev password on your machine; a *separate* `smartfnb_app` (different host and a different, stronger password) on the production server.
- Each environment sets its own `DB_PASSWORD` value. The code is identical; only the environment variable differs — which is exactly why the password belongs in an environment variable and not in the code.

---

## 9. Troubleshooting Common Errors

When you connect to MySQL for the first time — from the `mysql` command-line client, from a database GUI, or from the Smart F&B POS Spring Boot app — you will almost certainly hit one of the errors below. Each one is normal and fixable. For every error you get the **exact message** you'll see, **why it happens**, and the **exact fix** to copy-paste.

A few terms used throughout, defined once:

- **JDBC** ("Java Database Connectivity") is the standard way a Java program talks to a database. The **JDBC URL** is the connection string the app uses to find your database. In this project it is `jdbc:mysql://localhost:3306/smartfnb_pos`.
- **JDBC parameters** are extra settings you append to that URL after a `?`, separated by `&`. For example `jdbc:mysql://localhost:3306/smartfnb_pos?serverTimezone=UTC&useSSL=false`.
- **Service** means a background program Windows runs automatically. The MySQL service in this project is named `MySQL80`.
- **Hibernate / JPA** is the layer in Spring Boot that maps Java objects to database tables. **Flyway** is the tool that runs your SQL migration files (like `V1__init.sql`) to build the tables.

> Where to put JDBC parameters: in this project they live in `src/main/resources/application.properties` (or `application.yml`) on the `spring.datasource.url` line. Add parameters to that one URL — do not change it in multiple places.
>
> A note on the `&` character in `application.yml`: in `.properties` files you write the URL exactly as shown below. In a `.yml` file, the same URL must be wrapped in quotes, e.g. `url: "jdbc:mysql://localhost:3306/smartfnb_pos?useSSL=false&serverTimezone=UTC"`, because `&` is a special character in YAML.

### Quick lookup table

| Error message (shortened)                                              | Most likely cause                                  | Jump to |
|-----------------------------------------------------------------------|----------------------------------------------------|---------|
| `ERROR 1045 (28000): Access denied for user ...`                      | Wrong username, password, or host                  | [1](#1-error-1045-28000-access-denied-for-user) |
| `Public Key Retrieval is not allowed`                                 | Driver won't fetch the auth public key over plaintext | [2](#2-public-key-retrieval-is-not-allowed) |
| `Communications link failure` / `(2003) Can't connect ... 'localhost:3306'` | MySQL service not running, or wrong host/port | [3](#3-communications-link-failure--cant-connect-2003) |
| `Unknown database 'smartfnb_pos'`                                     | The database was never created                      | [4](#4-unknown-database-smartfnb_pos) |
| `Schema-validation: missing table [...]`                              | Flyway migrations didn't run / are empty           | [5](#5-schema-validation-missing-table-ddl-autovalidate) |
| `The server time zone value ... is unrecognized`                     | Driver can't map the server's time zone            | [6](#6-the-server-time-zone-value--is-unrecognized) |
| `Bind on TCP/IP port` / `port 3306 ... already in use` / `(10048)`    | Another MySQL/process owns port 3306               | [7](#7-port-3306-already-in-use) |
| `caching_sha2_password ... cannot be loaded` / old client error      | Old connector vs. MySQL 8 auth plugin              | [8](#8-caching_sha2--old-client-errors) |

---

### 1. `ERROR 1045 (28000): Access denied for user`

**Message (typical forms):**

```text
ERROR 1045 (28000): Access denied for user 'smartfnb_app'@'localhost' (using password: YES)
ERROR 1045 (28000): Access denied for user 'root'@'localhost' (using password: NO)
```

**Cause:** MySQL refused your login. This means one of: wrong **username**, wrong **password**, or you are connecting from a **host** the user isn't allowed from. `using password: YES` means a password was sent (so it was probably wrong); `using password: NO` means none was sent (you forgot the `-p`, or your app's `DB_PASSWORD` environment variable is empty).

**Fix — step by step:**

1. Confirm the exact username and host. In this project the app user is `smartfnb_app` and the host is `localhost`. The pairing `'smartfnb_app'@'localhost'` is what MySQL checks — a user created for `'smartfnb_app'@'127.0.0.1'` is treated as different.

2. Test the login by hand using the MySQL command-line client. Open **PowerShell** and run:

   ```powershell
   & "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -u smartfnb_app -p
   ```

   The `-p` tells it to prompt for the password (do not type the password on the command line — that leaks it into your history). Type the password at the `Enter password:` prompt. If this succeeds, your credentials are correct and the problem is in the app's config; if it fails with 1045 again, the credentials are wrong.

3. If the app fails but the manual login works, check that the password environment variable is actually set in the session running the app. This project reads the DB password from `DB_PASSWORD`. To check whether it is set **without printing the secret to the screen**, ask only for its length:

   ```powershell
   $env:DB_PASSWORD.Length
   ```

   If this prints nothing or `0`, the variable is unset (or empty) for this session. Set it (for the current PowerShell window) and restart the app from that same window:

   ```powershell
   $env:DB_PASSWORD = "<your-strong-password>"
   ```

   `<your-strong-password>` is a real secret — replace it with the actual password you set for `smartfnb_app`. Never commit it. Note that `$env:DB_PASSWORD` set this way only lives in the current PowerShell window; a new window or the next reboot will not have it unless you set it permanently (for example with `setx DB_PASSWORD "<your-strong-password>"`, which takes effect in **new** windows only).

4. If you genuinely don't know the password, **reset it**. Log in as `root` (the MySQL administrator account) and set a new one:

   ```powershell
   & "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -u root -p
   ```

   Then at the `mysql>` prompt:

   ```sql
   ALTER USER 'smartfnb_app'@'localhost' IDENTIFIED BY '<your-strong-password>';
   FLUSH PRIVILEGES;
   ```

   `FLUSH PRIVILEGES` tells MySQL to reload its grant tables so the change takes effect immediately.

5. Make sure the user can actually reach the `smartfnb_pos` database. While logged in as `root`:

   ```sql
   GRANT ALL PRIVILEGES ON smartfnb_pos.* TO 'smartfnb_app'@'localhost';
   FLUSH PRIVILEGES;
   ```

---

### 2. `Public Key Retrieval is not allowed`

**Message:**

```text
java.sql.SQLNonTransientConnectionException: Public Key Retrieval is not allowed
```

**Cause:** MySQL 8 authenticates users with the `caching_sha2_password` plugin. Over an **unencrypted** connection, the JDBC driver needs the server's public key to securely send the password — but for safety the driver refuses to download that key automatically unless you explicitly allow it. On a local development machine over `localhost`, this download is safe, so you opt in.

**Fix:** Add `allowPublicKeyRetrieval=true&useSSL=false` to the JDBC URL. `useSSL=false` disables TLS encryption (fine for local dev); `allowPublicKeyRetrieval=true` lets the driver fetch the key it needs. In `application.properties`:

```text
spring.datasource.url=jdbc:mysql://localhost:3306/smartfnb_pos?allowPublicKeyRetrieval=true&useSSL=false&serverTimezone=UTC
```

> Security note: only use `allowPublicKeyRetrieval=true` on a trusted local/dev connection. Do not ship this setting to production — there you would use a properly encrypted (TLS) connection instead.

---

### 3. `Communications link failure` / `Can't connect (2003)`

**Message (typical forms):**

```text
com.mysql.cj.jdbc.exceptions.CommunicationsException: Communications link failure
ERROR 2003 (HY000): Can't connect to MySQL server on 'localhost:3306' (10061)
```

(The `2003` is MySQL's own "can't connect" code; the `(10061)` in parentheses is the underlying Windows socket error for "connection refused" — nothing was listening.)

**Cause:** Nothing answered on `localhost:3306`. Almost always this means the **MySQL service is not running**. Less often it means you're pointing at the **wrong host or port**, or a firewall is blocking it.

**Fix — step by step:**

1. Check whether the MySQL service is running. In PowerShell:

   ```powershell
   Get-Service MySQL80
   ```

   Look at the `Status` column. If it says `Stopped`, start it. Starting/stopping a Windows service usually needs an **Administrator** PowerShell (right-click PowerShell → "Run as administrator"). The PowerShell-native way is:

   ```powershell
   Start-Service MySQL80
   ```

   (The older `net start MySQL80` does exactly the same thing and also works.) To stop it later (e.g. before changing config): `Stop-Service MySQL80` or `net stop MySQL80`.

2. Confirm something is actually listening on port 3306:

   ```powershell
   netstat -ano | findstr :3306
   ```

   A line containing `LISTENING` means MySQL is up and accepting connections. No output means nothing is listening — go back to step 1.

3. Confirm the JDBC URL points at the right place. It must be exactly `jdbc:mysql://localhost:3306/smartfnb_pos`. A typo in `localhost`, the wrong port, or a stray space will all produce this error.

4. If the service refuses to start, look at the MySQL error log for the real reason (often a port conflict — see [section 7](#7-port-3306-already-in-use)). The log is typically under `C:\ProgramData\MySQL\MySQL Server 8.0\Data\` in a file named after your computer with a `.err` extension (for example, `DESKTOP-ABC123.err`). `C:\ProgramData` is a hidden folder — you can paste the path straight into File Explorer's address bar to reach it.

---

### 4. `Unknown database 'smartfnb_pos'`

**Message:**

```text
ERROR 1049 (42000): Unknown database 'smartfnb_pos'
java.sql.SQLSyntaxErrorException: Unknown database 'smartfnb_pos'
```

**Cause:** You connected to the MySQL **server** successfully, but the specific **database** (also called a "schema") named `smartfnb_pos` does not exist yet. In this project the app never auto-creates it (`ddl-auto=validate`), so you must create it once by hand.

**Fix:** Log in as `root` and create the database with the project's exact character set and collation. **Character set** controls which characters can be stored (`utf8mb4` supports the full Unicode range, including emoji); **collation** controls how text is compared and sorted (`utf8mb4_0900_ai_ci` is MySQL 8's accent-insensitive, case-insensitive Unicode collation).

```powershell
& "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -u root -p
```

Then at the `mysql>` prompt:

```sql
CREATE DATABASE IF NOT EXISTS smartfnb_pos
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_0900_ai_ci;
```

Verify it now exists:

```sql
SHOW DATABASES LIKE 'smartfnb_pos';
```

You should see one row listing `smartfnb_pos`. After creating it, also make sure `smartfnb_app` has access to it (see [section 1](#1-error-1045-28000-access-denied-for-user), step 5).

---

### 5. `Schema-validation: missing table` (ddl-auto=validate)

**Message:**

```text
org.hibernate.tool.schema.spi.SchemaManagementException:
  Schema-validation: missing table [orders]
```

**Cause:** The app started, connected to `smartfnb_pos`, and Hibernate ran its **validation** check. Because this project uses `spring.jpa.hibernate.ddl-auto=validate`, Hibernate **only checks** that every table its entities expect already exists — it never creates them. The error means the database is empty (or missing some tables) because **Flyway migrations have not run**. Common reasons: there are no migration files yet, Flyway is disabled, or the migration files are in the wrong folder.

**Fix — step by step:**

1. Confirm at least one migration file exists in the correct location. In this project, migrations live at `src/main/resources/db/migration` (Flyway looks there via `classpath:db/migration`). The very first migration must be named with Flyway's pattern `V<version>__<description>.sql` — for example:

   ```text
   src/main/resources/db/migration/V1__init.sql
   ```

   The naming is strict: capital `V`, a version number, **two** underscores, a description, then `.sql`. `V1_init.sql` (one underscore) will be ignored.

2. Make sure `V1__init.sql` is not empty and actually creates your tables, e.g.:

   ```sql
   CREATE TABLE orders (
     id          BIGINT       NOT NULL AUTO_INCREMENT,
     created_at  DATETIME(6)  NOT NULL,
     PRIMARY KEY (id)
   ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
   ```

3. Make sure Flyway is enabled and pointed at the right folder. In `application.properties`:

   ```text
   spring.flyway.enabled=true
   spring.flyway.locations=classpath:db/migration
   ```

4. Make sure the Flyway dependency is actually on the classpath. In `pom.xml` you need Flyway core plus the MySQL-specific module (Flyway 9+, which Spring Boot 3.x uses, splits MySQL support into its own artifact):

   ```xml
   <dependency>
     <groupId>org.flywaydb</groupId>
     <artifactId>flyway-core</artifactId>
   </dependency>
   <dependency>
     <groupId>org.flywaydb</groupId>
     <artifactId>flyway-mysql</artifactId>
   </dependency>
   ```

5. Restart the app. Flyway runs **before** Hibernate validates, so on a successful startup you'll see Flyway log lines like `Migrating schema ... to version "1 - init"`, and then Hibernate's validation will pass because the tables now exist. Flyway also records what it has applied in a table called `flyway_schema_history` inside `smartfnb_pos` — you can inspect it:

   ```sql
   USE smartfnb_pos;
   SELECT version, description, success FROM flyway_schema_history ORDER BY installed_rank;
   ```

> Do not "fix" this by switching to `ddl-auto=update`. This project deliberately uses `validate` so that the schema is owned entirely by Flyway migrations. Letting Hibernate auto-create tables would drift the real schema away from your migration files.

---

### 6. `The server time zone value ... is unrecognized`

**Message:**

```text
java.sql.SQLException: The server time zone value 'SE Asia Standard Time' is
  unrecognized or represents more than one time zone. You must configure either
  the server or JDBC driver to use a more specific time zone value ...
```

**Cause:** The JDBC driver asked MySQL for its time zone, got back a Windows-style name (like `SE Asia Standard Time`) it can't translate to a single, unambiguous zone, and refused to guess.

**Fix:** Tell the driver explicitly which time zone to use by adding `serverTimezone=UTC` to the JDBC URL. UTC is the safe, unambiguous choice and matches this project's convention of storing timestamps in UTC.

```text
spring.datasource.url=jdbc:mysql://localhost:3306/smartfnb_pos?serverTimezone=UTC&allowPublicKeyRetrieval=true&useSSL=false
```

If you're connecting from a plain JDBC tool rather than Spring Boot, append the same `?serverTimezone=UTC` to whatever connection string that tool uses.

> Note: `serverTimezone` is fully supported by the current MySQL Connector/J and is the most widely documented option, so stick with it. (Very recent driver versions also accept a newer property name, `connectionTimeZone=UTC`, which does the same job — you do not need it here.)

---

### 7. `port 3306 already in use`

**Message (typical forms, usually in the MySQL error log when the service won't start):**

```text
[ERROR] [MY-010262] [Server] Can't start server: Bind on TCP/IP port: Only one usage of each socket address (protocol/network address/port) is normally permitted.
[ERROR] [MY-010257] [Server] Do you already have another mysqld server running on port: 3306 ?
[ERROR] [MY-010119] [Server] Aborting
```

You may also see this Windows socket form directly: `(10048) Only one usage of each socket address (protocol/network address/port) is normally permitted`.

**Cause:** Port 3306 is already taken — usually by a **second MySQL instance** you didn't know was running (e.g. one bundled with XAMPP, WAMP, Docker, or a previous MySQL install), so the `MySQL80` service can't bind to it.

**Fix — step by step:**

1. Find out which process owns the port. In PowerShell:

   ```powershell
   netstat -ano | findstr :3306
   ```

   The number in the **last column** of the `LISTENING` line is the **PID** (process ID). Look up which program that is:

   ```powershell
   Get-Process -Id <PID>
   ```

   Replace `<PID>` with the actual number from the previous command (it is a number, not a secret).

2. **If it's a stray/duplicate MySQL** you don't want, stop it. If it's a Windows service, stop that service (from an Administrator PowerShell), e.g. for the official one:

   ```powershell
   Stop-Service MySQL80
   ```

   For a non-service process you're certain you don't need, you can end it (this also needs an Administrator PowerShell, and `-Force` skips the confirmation prompt):

   ```powershell
   Stop-Process -Id <PID> -Force
   ```

   Then start the instance you actually want with `Start-Service MySQL80`.

3. **If you must keep both instances**, change one of them to a different port instead of killing it. Edit MySQL's config file `my.ini` (typically at `C:\ProgramData\MySQL\MySQL Server 8.0\my.ini`; you'll need to open your editor "as administrator" to save changes there), find the `port=3306` line under the `[mysqld]` section, change it (e.g. `port=3307`), then restart the service with `Stop-Service MySQL80` followed by `Start-Service MySQL80`. If you do this for the Smart F&B POS server, you must update the JDBC URL to match the new port, e.g. `jdbc:mysql://localhost:3307/smartfnb_pos`.

---

### 8. `caching_sha2` / old client errors

**Message (typical forms):**

```text
ERROR 2059 (HY000): Authentication plugin 'caching_sha2_password' cannot be loaded
java.sql.SQLException: Unable to load authentication plugin 'caching_sha2_password'
```

**Cause:** MySQL 8 defaults to the `caching_sha2_password` authentication plugin. An **old MySQL client or old JDBC driver** doesn't understand it and fails to log in. In a Java/Spring Boot project this almost always means an outdated MySQL connector dependency.

**Fix — pick the option that matches your tool:**

1. **For the Spring Boot app (recommended): update the JDBC driver.** Use the modern connector and let Maven manage the version (Spring Boot's parent BOM pins a current one). In `pom.xml`, depend on:

   ```xml
   <dependency>
     <groupId>com.mysql</groupId>
     <artifactId>mysql-connector-j</artifactId>
     <scope>runtime</scope>
   </dependency>
   ```

   This is the current artifact; if you still have the old `mysql:mysql-connector-java`, replace it. After changing the dependency, rebuild so the new jar is downloaded. On Windows the Maven wrapper script is `mvnw.cmd`, so from PowerShell run:

   ```powershell
   .\mvnw.cmd clean package
   ```

   (If you don't use the wrapper and have Maven installed globally, `mvn clean package` works too.) A current `mysql-connector-j` fully supports `caching_sha2_password`, so the error disappears. Confirm the driver class in your config is `com.mysql.cj.jdbc.Driver` (the `cj` connector), not the legacy `com.mysql.jdbc.Driver`.

2. **If the handshake still fails over an unencrypted local connection**, the driver may need permission to fetch the auth public key — add `allowPublicKeyRetrieval=true&useSSL=false` to the JDBC URL exactly as shown in [section 2](#2-public-key-retrieval-is-not-allowed).

3. **For a non-MySQL legacy tool that can't be upgraded** (last resort, dev only): you can switch a specific user to the older `mysql_native_password` plugin. Log in as `root` and run:

   ```sql
   ALTER USER 'smartfnb_app'@'localhost'
     IDENTIFIED WITH mysql_native_password BY '<your-strong-password>';
   FLUSH PRIVILEGES;
   ```

   `<your-strong-password>` is the real password for `smartfnb_app` — substitute the actual value. Prefer upgrading the client (option 1) over downgrading the auth plugin; keep `caching_sha2_password` where you can, as it's the more secure default. (Note: `mysql_native_password` is deprecated in MySQL 8.0 and slated for removal in a future major version, which is another reason to fix the client instead.)

---

## 10. Quick Reference Cheat Sheet

Keep this page open while you work. It collects the project's fixed values and the commands you will type most often. (A *command* is a line of text you type into a terminal or into the MySQL prompt and then press Enter.)

> **One terminal gotcha you must know first.** Windows has two main terminals: **PowerShell** and **Command Prompt** (also called *cmd*, the black `C:\>` window). Most commands here work in both. The **only** exception is backup/restore: those use the `>` and `<` redirection symbols, which behave differently. PowerShell's `>` saves files in a format (UTF-16 with a "BOM" marker) that **corrupts** a MySQL backup, and PowerShell does **not** support `<` at all (it errors with "The '<' operator is reserved for future use"). So run the backup/restore commands in **Command Prompt**, not PowerShell. Everything else on this page is fine in either terminal.

### Project key values

These never change for this project. Type them exactly as shown.

| What | Value |
|------|-------|
| Database (schema) name | `smartfnb_pos` |
| Application DB user | `smartfnb_app` |
| Host | `localhost` |
| Port | `3306` |
| JDBC URL | `jdbc:mysql://localhost:3306/smartfnb_pos` |
| JDBC driver class | `com.mysql.cj.jdbc.Driver` |
| Flyway migrations folder | `src/main/resources/db/migration` |
| Windows service name | `MySQL80` |
| Character set / collation | `utf8mb4` / `utf8mb4_0900_ai_ci` |
| MySQL `bin` folder (tools live here) | `C:\Program Files\MySQL\MySQL Server 8.0\bin` |

> A *schema* and a *database* mean the same thing in MySQL — one named container that holds your tables. The *JDBC URL* is the address string the Java app uses to find this database.

### Windows service control (Administrator terminal)

The MySQL server is a background Windows *service* named `MySQL80`. You start or stop it from a terminal. For `net start` / `net stop` to succeed you need an **Administrator** terminal: right-click PowerShell (or Command Prompt) and choose "Run as administrator".

```powershell
net start MySQL80    # start the MySQL server
net stop MySQL80     # stop the MySQL server
```

To check whether the service is currently running, use either of these:

```powershell
sc query MySQL80                 # works in PowerShell and Command Prompt
Get-Service MySQL80              # PowerShell only
```

If `mysql` is not recognized as a command, either add `C:\Program Files\MySQL\MySQL Server 8.0\bin` to your `PATH` (the list of folders Windows searches for programs), or call the full path directly.

In **PowerShell**, a quoted path must be launched with the `&` (call) operator:

```powershell
& "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -u root -p
```

In **Command Prompt**, just put the quoted path on its own:

```text
"C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -u root -p
```

### Connecting and exploring (run in a terminal)

`-u` sets the user; `-p` makes MySQL prompt you for that user's password (do not type the password on the command line). These work the same in PowerShell and Command Prompt.

| Goal | Command |
|------|---------|
| Connect as the `root` (admin) user | `mysql -u root -p` |
| Connect as the app user, straight into the project DB | `mysql -u smartfnb_app -p smartfnb_pos` |

### Inside the MySQL prompt (`mysql>`)

Once connected, the prompt changes to `mysql>`. Every command below is *SQL* and must end with a semicolon `;` before you press Enter. (SQL is the language MySQL understands.) The quit shortcuts (`\q`, `quit`, `exit`) are the exception — they do not need a semicolon.

| Goal | SQL |
|------|-----|
| List all databases | `SHOW DATABASES;` |
| Choose the project database | `USE smartfnb_pos;` |
| List tables in the chosen database | `SHOW TABLES;` |
| Show a table's columns/types | `DESCRIBE table_name;` |
| See which database is selected | `SELECT DATABASE();` |
| See the current logged-in user | `SELECT CURRENT_USER();` |
| Quit the MySQL prompt | `\q` (or `quit` / `exit`) |

Example session:

```sql
SHOW DATABASES;
USE smartfnb_pos;
SHOW TABLES;
DESCRIBE menu_items;
```

Then quit (no semicolon needed):

```text
\q
```

### Create the app user and grant access (run as root)

Run these once, at the `mysql>` prompt, while connected as `root`. Replace `<your-strong-password>` with a real password you choose — the angle brackets and the words inside them are a placeholder for a true secret, so do not type them literally. Use this same password later as the `DB_PASSWORD` environment variable the app reads.

```sql
CREATE USER 'smartfnb_app'@'localhost' IDENTIFIED BY '<your-strong-password>';
GRANT ALL PRIVILEGES ON smartfnb_pos.* TO 'smartfnb_app'@'localhost';
FLUSH PRIVILEGES;
```

> `GRANT ALL PRIVILEGES ON smartfnb_pos.*` gives the app user full rights on every table inside `smartfnb_pos` only — not on other databases. `FLUSH PRIVILEGES;` tells MySQL to reload its permission tables so the changes take effect immediately.

### Backup and restore (run in Command Prompt, NOT in PowerShell, and NOT inside `mysql>`)

`mysqldump` exports the database to a plain `.sql` text file. To restore, you feed that file back into `mysql`. These commands use the `>` (write-to-file) and `<` (read-from-file) symbols, so run them in **Command Prompt** — in PowerShell, `>` corrupts the backup file and `<` is not supported.

| Goal | Command |
|------|---------|
| Back up the project DB to a file | `mysqldump -u root -p smartfnb_pos > smartfnb_pos_backup.sql` |
| Restore the project DB from a file | `mysql -u root -p smartfnb_pos < smartfnb_pos_backup.sql` |

```text
REM Run these in Command Prompt (cmd.exe), not PowerShell.

REM Back up (creates smartfnb_pos_backup.sql in the current folder)
mysqldump -u root -p smartfnb_pos > smartfnb_pos_backup.sql

REM Restore (the database smartfnb_pos must already exist)
mysql -u root -p smartfnb_pos < smartfnb_pos_backup.sql
```

> If you would rather stay in PowerShell, avoid `>`/`<` and pass the file with a flag instead. For restore, use `Get-Content` piped in, or the `-e` "source" form:
>
> ```powershell
> # Back up: send mysqldump's output to a file in UTF-8 without a BOM
> & "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysqldump.exe" -u root -p smartfnb_pos |
>   Out-File -Encoding utf8 smartfnb_pos_backup.sql
>
> # Restore: read the file and pipe it into mysql
> Get-Content smartfnb_pos_backup.sql |
>   & "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -u root -p smartfnb_pos
> ```

> Restore overwrites matching tables with the backup's contents. The target database (`smartfnb_pos`) must exist before you restore into it; if it does not, create it first at the `mysql>` prompt with:
>
> ```sql
> CREATE DATABASE smartfnb_pos CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
> ```

---

## Appendix — Review Notes

This guide was drafted section-by-section and each section was independently reviewed for
MySQL 8.0 / Windows 11 correctness. Fixes applied during review:

- (concepts) JDBC URL diagram mislabeled 'jdbc:mysql' as 'engine', which collides with MySQL's storage-engine concept (InnoDB); relabeled it as the driver/protocol and added a clarifying note
- (concepts) Clarified that the mysql.exe command-line client is normally invoked as 'mysql'
- (concepts) Named the actual driver (MySQL Connector/J, class com.mysql.cj.jdbc.Driver) in the client list for accuracy and consistency with project conventions
- (concepts) Fixed two comma splices in the 'What MySQL is' and JDBC read-as sentences for clarity
- (install) Fixed inaccurate sample --version output: running mysql.exe via its full path with PowerShell's call operator (&) echoes the FULL PATH as the program name, not 'mysql' — verified on the installed MySQL 8.0.46
- (install) Explained that the '&' is PowerShell's call operator and why it is required (path contains spaces), which the draft never clarified for a beginner
- (install) Corrected download size/naming: removed unverifiable exact sizes (~2 MB / ~450 MB) and used MySQL's actual edition labels (web-community vs community offline)
- (install) Clarified the '8.0.xx' patch-number convention on first mention so beginners understand xx is just the changing patch release
- (install) Reordered the Type and Networking step: removed the firewall-prompt note from there and placed it correctly at the 'Apply Configuration' step, where the service first starts and the Windows Defender Firewall prompt actually appears
- (install) Removed the claim that mysql-connector-j 'and the app user' support caching_sha2_password and tightened it to the driver (the app user does not yet exist); defined caching_sha2_password as an authentication plugin
- (install) Defined newly introduced jargon for beginners: .msi file, Windows service, Microsoft Visual C++ Redistributable, PATH environment variable, authentication plugin
- (install) Clarified MySQL Router step: it appears in Product Configuration and can be skipped via Next/Finish; corrected the vague 'skip/cancel' wording
- (install) Tied the port 3306 confirmation to the project JDBC URL and the Flyway migration path to the smartfnb_pos schema for consistency with project conventions
- (install) Reworded 'store this password' angle-bracket explanation slightly and reinforced never committing secrets to Git
- (verify) Corrected the false implication that mysqlsh is reachable after adding the Server bin to PATH: mysqlsh and Workbench install in SEPARATE folders (verified: C:\Program Files\MySQL\MySQL Shell 8.0\bin and ...\MySQL Workbench 8.0), not the Server bin folder
- (verify) Step 3(c): changed 'mysqlsh --sql' to 'mysqlsh --sqlc' (verified flag exists) so the shell uses a classic session on port 3306 matching the project JDBC URL, instead of auto-detecting X Protocol on 33060
- (verify) Step 3(c) prompt example changed from 'localhost:33060+ ssl SQL >' (X Protocol) to 'localhost:3306 ssl SQL >' to match the classic 3306 connection now used
- (verify) Added a full-path launch command for mysqlsh since it is not on PATH by default; noted Start-menu launch as an alternative
- (verify) Fixed the PATH error-message example to the actual PowerShell wording ('mysql : The term ... is not recognized as the name of a cmdlet, function, script file, or operable program.')
- (verify) Clarified in Step 3(b) that the classic mysql client uses port 3306 (the same port as the project's jdbc:mysql://localhost:3306/smartfnb_pos URL)
- (verify) Clarified that MySQL Workbench is launched from the Start menu, not PowerShell
- (verify) Reordered quit options so 'exit'/'quit' (which work in both clients) come first and noted '\q' is specific to the classic mysql client; tightened the stuck-prompt tip to specify the classic CLI
- (verify) Added a concrete 8.0.46 example to the version-output note to reflect a current build
- (createdb) Clarified that '0900' refers to Unicode 9.0.0 rules and that utf8mb4_0900_ai_ci is the default collation for the utf8mb4 charset in MySQL 8.0 (the original 'MySQL 8.0's modern default' wording was slightly imprecise since the server-wide default is latin1/utf8mb4_general depending on config; the value is correct, the description is now exact)
- (createdb) Added a beginner warning that the password must be inside single quotes and must avoid single-quote and backslash characters, which would break the SQL statement or require escaping (a common beginner trap)
- (createdb) Noted the expected 'Query OK, 0 rows affected' output for CREATE USER, and that CREATE DATABASE's '1 row affected' / timing is normal and varies
- (createdb) Clarified that CREATE USER and a database-scoped GRANT take effect immediately, so FLUSH PRIVILEGES is a harmless habit rather than strictly required (accuracy refinement; kept the command)
- (createdb) Added the Flyway migration location (src/main/resources/db/migration / classpath:db/migration) into the Flyway/Hibernate note to match project conventions, and mentioned Flyway also needs foreign-key/REFERENCES capability covered by GRANT ALL
- (createdb) Noted that mysql.user also lists internal accounts (mysql.infoschema, mysql.session, mysql.sys) so a beginner isn't confused by extra rows
- (createdb) Clarified that QUIT; also exits and that the trailing semicolon is optional for EXIT/QUIT
- (createdb) Made explicit that SetEnvironmentVariable(...,'User') does not affect the current PowerShell session and that echo is the Write-Output alias
- (createdb) Expanded the optional PATH tip with concrete Windows 11 GUI steps for a true beginner
- (createdb) Widened the ASCII table borders in the SHOW GRANTS / SHOW DATABASES examples so the longer grant line is not visually truncated (cosmetic accuracy)
- (springboot) Fixed the run command: `./mvnw spring-boot:run` is the Unix shell script and fails in PowerShell on Windows — changed to `.\mvnw.cmd spring-boot:run`, with a note for Git Bash (`./mvnw`) and a fallback to system `mvn`.
- (springboot) Clarified the Hibernate dialect: removed the explicit `hibernate.dialect: org.hibernate.dialect.MySQLDialect` from the config block because Spring Boot 3.x / Hibernate 6 auto-detects it; added a note that if set, `MySQLDialect` is correct and `MySQL8Dialect` is deprecated.
- (springboot) Noted that `useSSL` is a legacy option in Connector/J 8.x (superseded by `sslMode`), kept for beginner readability, and corrected the production hint to `sslMode=REQUIRED`.
- (springboot) Clarified that `serverTimezone` is auto-detectable in Connector/J 8.x but pinning UTC still prevents the time-zone error.
- (springboot) Corrected the time-zone error table row to match the real driver message text (`The server time zone value ... is unrecognized`).
- (springboot) Added warning that `echo $env:DB_PASSWORD` prints the secret to screen.
- (springboot) Clarified the YAML `&` explanation (it is only special as the first character of a value, where it starts an anchor).
- (springboot) Clarified that the 'Migrating schema ... to version' log line appears on first run; on subsequent runs success looks like 'is up to date. No migration necessary.' so beginners don't think it failed.
- (springboot) Tightened the `<your-strong-password>` instruction to say replace the whole token including angle brackets, keep the quotes.
- (springboot) Minor wording: GUI Option C 'OK all dialogs' clarified to 'click OK on every dialog to save'.
- (flyway) Added the required Maven dependencies note: flyway-core PLUS flyway-mysql (since Flyway 9.0 MySQL support is a separate module; without flyway-mysql Flyway throws Unsupported Database against MySQL 8.0) — the draft never mentioned what actually makes Flyway run
- (flyway) Explained that Spring Boot only auto-runs Flyway when its libraries are on the classpath, addressing the common 'app starts but no migrations run' beginner failure
- (flyway) Added a beginner note that an AUTO_INCREMENT column in MySQL must be a key (satisfied by the PRIMARY KEY), since this is a common CREATE TABLE error
- (flyway) Added an explanation of the created_at DATETIME(6) DEFAULT CURRENT_TIMESTAMP(6) column, noting the precision numbers must match
- (flyway) Clarified that utf8mb4_0900_ai_ci is itself MySQL 8.0's default collation for utf8mb4, so the COLLATE clause keeps the schema consistent regardless of server defaults (the original implied it was non-default)
- (flyway) Added a reminder to create the db/migration folder if absent and that paths are case-sensitive on some systems
- (ops) PowerShell does not support the '<' input redirection operator (errors with "reserved for future use"); every restore/run-script command using `mysql ... < file.sql` was broken. Replaced with `mysql ... -e "source C:/..."` and a `cmd /c "... < ..."` fallback.
- (ops) Windows PowerShell '>' writes UTF-16 with a BOM, which corrupts the backup .sql file; replaced the `mysqldump ... > file.sql` redirect with mysqldump's own `--result-file=...` option (always correct UTF-8).
- (ops) mysqldump argument order: the database name must come AFTER options like --result-file; reordered the command accordingly.
- (ops) source path inside `-e "source ..."` must use forward slashes because MySQL treats backslash as an escape character; documented this.
- (ops) Scheduling section embedded the password directly on the command line via `-pYOURPASSWORD`, contradicting the project's no-secrets-on-command-line rule; replaced with a protected `--defaults-extra-file` option file and a proper Task Scheduler action (powershell.exe -File ...).
- (ops) Clarified the '&' call-operator explanation: it is needed when the program path is a quoted string, not literally 'whenever a path contains spaces'.
- (ops) services.msc: noted that Startup type is set via double-clicking the service (its Properties), where the option actually lives.
- (ops) Workbench step 6 referred to a 'SQL editor area'; clarified it is the query tab editing area.
- (ops) Restore Warning improved: recommend DROP DATABASE + recreate for a truly clean restore rather than just 'restore into a fresh one'.
- (ops) Added note that Flyway path maps to classpath:db/migration and that manual schema edits can also break app startup via ddl-auto=validate.
- (security) CRITICAL: restore command used `mysql.exe ... < file.sql`, but PowerShell does not support `<` input redirection (errors with 'The < operator is reserved for future use'). Replaced with `Get-Content file | mysql.exe`.
- (security) Password snippet was broken/misleading: Base64 of 18 bytes is exactly 24 chars so .Substring(0,24) was a no-op, and the 'URL-safe' comment was false (Base64 yields /, +, =). Replaced with a correct random-character generator.
- (security) Removed unnecessary `FLUSH PRIVILEGES` after GRANT (GRANT applies immediately; FLUSH is only needed after editing grant tables directly) and added a note explaining this.
- (security) Changed env-var example to single quotes ($env:DB_PASSWORD = '...') so PowerShell does not interpret $ or other special characters in the password; added a quoting note.
- (security) Clarified the DROP privilege is scoped to smartfnb_pos.* (cannot affect other databases) and added REFERENCES to the Flyway-needs list for consistency with the GRANT.
- (security) Added 'Run PowerShell as Administrator' note for Restart-Service MySQL80, which requires elevation.
- (security) Softened the inaccurate claim 'By default MySQL listens for connections on a network address' to a clearer statement about bind-address controlling the interface.
- (security) Added beginner aids: create C:\backups before mysqldump, locate the [mysqld] section before adding bind-address, explained the backtick line-continuation, and added a DROP DATABASE restore_test cleanup command.
- (security) Added driver-class-name (com.mysql.cj.jdbc.Driver) to the application.yml snippet to match project conventions and reinforced the Flyway migration path src/main/resources/db/migration.
- (troubleshooting) Section 8: `.\mvnw clean package` is wrong on Windows — the wrapper is `mvnw.cmd`; corrected to `.\mvnw.cmd clean package` and noted `mvn clean package` as an alternative.
- (troubleshooting) Section 1 step 3: changed `echo $env:DB_PASSWORD` (which prints the secret to the console) to `$env:DB_PASSWORD.Length`, a safer set/empty check; added a note that the variable is session-only and how to persist it with setx.
- (troubleshooting) Converted the pom.xml dependency snippets (Flyway and connector) from bare coordinates in `text` blocks to real, copy-pasteable `xml` <dependency> elements with correct hint; added runtime scope for the connector.
- (troubleshooting) Section 7: made the MY-010262 bind-error message realistic (the draft's 'No such file or directory' text was implausible for a port conflict) and added the MY-010119 Aborting line.
- (troubleshooting) Section 7: `Stop-Process -Id <PID>` now includes `-Force` and a note that it needs Administrator rights; switched the start/stop examples to PowerShell-native Start-Service/Stop-Service for consistency with the 'prefer PowerShell' rule.
- (troubleshooting) Section 3: clarified the relationship between the 2003 and (10061) codes; switched to Start-Service/Stop-Service (kept net start/stop as equivalents); added a concrete .err filename example and noted ProgramData is hidden.
- (troubleshooting) Section 6: added a note that `serverTimezone` is the supported/documented option and mentioned the newer `connectionTimeZone` equivalent without recommending it for beginners.
- (troubleshooting) Quick-lookup table: tidied the port-conflict row label to match the corrected section 7 message wording.
- (troubleshooting) Added a YAML caveat in the intro callout: the `&` in JDBC URLs must be quoted in application.yml, unlike application.properties.
- (troubleshooting) Section 4: softened the slightly inaccurate phrasing that utf8mb4_0900_ai_ci is the 'default' to 'MySQL 8's Unicode collation' (the server default is utf8mb4_0900_ai_ci, but it's clearer stated as a deliberate project choice).
- (troubleshooting) Section 8 option 3: added that mysql_native_password is deprecated in MySQL 8.0 to reinforce preferring the client upgrade.
- (cheatsheet) Critical: backup/restore commands were shown under a 'powershell' fence, but PowerShell's '>' writes UTF-16-with-BOM (verified: bytes FF FE...) which corrupts mysqldump output, and PowerShell does not support '<' (verified error: 'The < operator is reserved for future use'). Re-labeled them as Command Prompt commands and added a PowerShell-safe alternative using Out-File -Encoding utf8 and Get-Content piping.
- (cheatsheet) Added a clear up-front explanation of the PowerShell vs Command Prompt difference so a beginner knows which terminal to use for backup/restore.
- (cheatsheet) Clarified that the quit shortcuts (\q / quit / exit) do NOT need a trailing semicolon, unlike SQL statements (the draft implied every prompt command needs ';').
- (cheatsheet) Split the example session so '\q' is not inside a 'sql' code block ending with a semicolon expectation; placed quit in its own block.
- (cheatsheet) Added the MySQL bin folder path to the key-values table for completeness (tools like mysqldump live there).
- (cheatsheet) Added the PowerShell '&' call-operator note vs Command Prompt for running the full mysql.exe path, since the draft only showed the PowerShell form.
- (cheatsheet) Added 'sc query MySQL80' / 'Get-Service MySQL80' as a way to check service status, and noted Administrator is required for net start/stop in either terminal.
- (cheatsheet) Added 'SELECT CURRENT_USER();' as a handy extra and 'quit'/'exit' as alternatives to '\q'.
