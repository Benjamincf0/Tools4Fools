# Start the demo

From the repository root, run:

```sh
node demo/start.mjs
```

Use this demo command when you want seeded data. The ordinary backend and frontend startup commands use their usual database configuration.

Wait for the three demo links to appear. The launcher opens three Google Chrome tabs: Yaroslav's manager Discounts tab, an employee Rentals tab, and Hamza's customer Reviews tab. They sign in automatically to separate sessions. If a tab does not open, use its printed link in Chrome. Keep that terminal open; press Ctrl+C to stop the demo servers. Stop an existing demo from this checkout before starting another one. The launcher chooses available localhost ports, so use its printed addresses rather than assuming port 5173.

Each run creates a **new, separate local PostgreSQL database**, starts the backend and frontend, and seeds demo accounts, four tools, an active bulk discount, a future workshop, a picked-up rental and a rental awaiting pickup. The customer can review the picked-up tool immediately, and the employee can demonstrate pickup on the other rental. It does not clear or change the normal `hardware_store_manager` database. Each run also has its own browser cart and selected dates. A new run starts with fresh data, so run it on the day of the presentation. Demo passwords are public and must only be used locally.

## One-time laptop setup

Install Java 27, Node.js (see `frontend/package.json`), and PostgreSQL with `createdb` on the PATH. Start PostgreSQL before running the demo. The PostgreSQL account must be allowed to create databases. The first run also installs frontend packages using `npm ci` and may need network access for Gradle and npm dependencies.

By default the launcher connects to PostgreSQL at `localhost:5432` as `postgres` with password `123456`, matching the project's default local configuration. If that account cannot create databases and `PGUSER` is not set, it also tries the current operating-system username. If your settings differ, set `PGHOST`, `PGPORT`, `PGUSER`, and `PGPASSWORD` before running it; `PGHOST` must refer to localhost. For example, in PowerShell:

```powershell
$env:PGUSER = 'postgres'
$env:PGPASSWORD = 'your-local-postgres-password'
node demo/start.mjs
```

The launcher prints its database name, which begins with `ecse321_demo_`. Demo databases remain after shutdown so your rehearsal data is not silently deleted. If you want to clean them up later, stop the demo and delete only the specific database name printed by the launcher, for example with `dropdb -h localhost -U postgres <printed-database-name>`. Do not run the project's database tests against a demo database: they clear its tables.

The manager tab uses `127.0.0.1`, the employee tab uses `localhost.`, and the customer tab uses `localhost`: keep these addresses as printed so their sessions remain separate. The launcher uses a unique local session cookie for each run. If needed, log in manually as `demo_manager`, `demo_customer` or `demo_employee` with password `DemoPass321!`. The prepared rental begins on the day the launcher runs in Montreal. The prepared workshop is four days later. Payments are simulated.

`seed.mjs` is used automatically by the launcher against the newly started local backend. If run separately, it expects a fresh demo database with a bootstrapped `demo_manager`; it refuses to seed an existing inventory or employee list and does not erase records.
