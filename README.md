# Athenaeum — Library Management System

An advanced library management system written in **plain Java 17+**, with **three
interfaces over one backend**: a browser UI, a Swing desktop UI, and a console UI.

It has **no external dependencies at all**: no Maven, no Gradle, no Spring, no Tomcat,
no MySQL, no JAR files to download. If you have a JDK installed, it runs.

---
## 1. How to run it

### Browser interface (recommended)

**Windows** — double-click `run-web.bat`
**macOS / Linux** — `./run-web.sh`


It compiles the project, starts a small web server and opens
**http://localhost:8080** in your browser. Keep the terminal window open while you
use it; press Ctrl+C there to stop the server. To use a different port:
`run-web.bat 8081`.

### Desktop interface

**Windows** — double-click `run.bat`
**macOS / Linux** — `./run.sh`

The script compiles the source on first run and then starts the application.
On first launch it also creates a demo library (26 titles, 12 members, ~90 loans,
reservations and fines) so every screen has real data in it.

### Sign in with

| Email | Password | Role |
|---|---|---|
| `admin@library.edu` | `library123` | Administrator (everything) |
| `librarian@library.edu` | `library123` | Librarian (no audit trail or settings) |
| `pranav.menon@student.edu` | `library123` | Member (catalogue only) |

### Doing it manually instead

If the scripts do not work, run these directly.

**Windows PowerShell** (in the project folder):

```powershell
mkdir out
javac -d out (Get-ChildItem -Recurse src -Filter *.java).FullName
java -cp out com.library.LibraryApplication
```

**Windows Command Prompt:**

```

mkdir out
dir /s /b src\*.java > sources.txt
javac -d out @sources.txt
java -cp out com.library.LibraryApplication
```

**macOS / Linux:**

```bash
mkdir out
javac -d out $(find src -name "*.java")
java -cp out com.library.LibraryApplication
```

Only the last line is needed on later runs.

### Command line options

| Command | What it does |
|---|---|
| `./run-web.sh` or `run-web.bat` | Browser interface at localhost:8080 |
| `./run.sh --web 8081` | Browser interface on another port |
| `./run.sh` or `run.bat` | Desktop interface (Swing) |
| `./run.sh --console` | Text interface (same features, works over SSH) |
| `./run.sh --seed` | Wipe and rebuild the demo data |
| `./run.sh --reset` | Empty every table |
| `./run.sh --help` | Usage |
| `./test.sh` or `test.bat` | Run the 44-check test suite |

**Requirement:** JDK 17 or newer (`java -version` to check). Nothing else.

---

## 2. What was added to the original project

The starting point was a skeleton: a few entity classes, empty DAO stubs, a
MySQL connection helper and a README describing features that were not
implemented. Everything below is new.

### Architecture

```
src/com/library/
├── LibraryApplication.java   entry point (GUI / console / seed / reset)
├── AppContext.java           composition root — wires every repository and service
├── model/                    16 domain classes and enums
├── repository/               generic CRUD layer + CSV storage engine
├── service/                  10 services holding all business rules
├── security/                 PBKDF2 hashing, role-based access control
├── exception/                6 typed exceptions
├── util/                     dates, money, IDs, validation, logging
├── web/                      HTTP server, REST router, JSON codec (no framework)
├── ui/swing/                 design system, shell, 8 pages, 4 dialogs, 8 components
├── ui/console/               full text interface over the same services
└── test/                     custom test runner + 44 assertions
```

```
web/                          browser front end (HTML, CSS, vanilla JS — no build step)
├── index.html
├── styles.css
└── app.js
```

Layered strictly: **UI → service → repository → storage**. The UI never touches
storage, and the services never touch Swing or HTTP — which is why the *same*
business logic drives all three interfaces. The web layer adds no rules of its own:
every endpoint delegates to the services the desktop app already used.

### Functional additions

**Authentication & security**
- PBKDF2-HMAC-SHA256 password hashing, 120,000 iterations, per-account random salt
- Constant-time verification, account lockout after 5 failed attempts, unlock by staff
- Three roles and 16 fine-grained permissions checked at a single choke point
- Password strength meter and change-password flow

**Catalogue**
- Full CRUD with **ISBN-10 and ISBN-13 check-digit validation** (not just length)
- Multi-copy inventory: total copies, available copies, issued copies derived
- Authors, genres, tags, shelf location, language, page count, price, reference-only flag
- **Scored multi-field search** — an exact title match outranks a publisher that merely
  contains the word — with filters (genre, author, language, availability, year range),
  five sort orders and pagination
- "Readers also borrowed" recommendations computed from loan history
- CSV import (with a per-line error report) and CSV export

**Members**
- Four categories — Student, Faculty, Staff, Visitor — each with its own borrowing
  limit, loan period, fine rate, renewal allowance and grace period
- Membership expiry and renewal, activation/deactivation with safety checks
- Directory with search and five filters

**Circulation — the core**
- Issue with **eight rules checked live as you type**: account active, membership not
  expired, not reference-only, under the borrowing limit, fines under ₹200, not already
  holding the title, a copy on the shelf, and no reservation being held for someone else
- Return with automatic fine calculation, plus lost and damaged handling
- Renewal with per-category limits, blocked when overdue or when someone is waiting
- **Fines**: days late beyond the grace period × the category rate, capped at the
  book's replacement price
- Loan register with four filters and a full audit of who issued and who received

**Reservations**
- FIFO queue per title with positions that renumber themselves
- Automatic promotion of the next person when a copy is returned, with a 3-day
  pickup window and expiry sweep

**Fines & payments**
- Collection with four payment methods, receipts, and part payments spread across
  a member's unpaid loans oldest-first
- Waivers (administrator only) with a recorded reason

**Notifications**
- In-app notification centre with an unread badge in the top bar
- A background `ScheduledExecutorService` raises due-soon, overdue and
  membership-expiry alerts, de-duplicated so the same alert is never sent twice

**Reports & analytics**
- Eight KPIs and six charts, all painted by hand with Java2D (no charting library):
  line, dual-series line, vertical bar, horizontal bar and donut
- Circulation trend, most borrowed titles, busiest readers, members by category,
  loan outcomes, genre distribution, and acquisition suggestions driven by unmet demand
- Derived metrics: stock utilisation, on-time return rate, average loan length,
  collection value

**Operations**
- Immutable audit trail — every write records actor, action, entity and detail
- Timestamped backup and restore of the whole data store
- Rotating log file under `logs/`
- Atomic writes: every table is written to a temp file and moved into place, so an
  interrupted save can never corrupt the data

### UI/UX rebuild

The original had default Swing widgets. This version has a design system:

- **Custom design tokens** — one palette, type scale and radius set in `Theme.java`
- **Light and dark themes** with a live toggle in the top bar
- **Hand-drawn vector icons** (`Icons.java`) — 24 icons as Java2D paths, so there are
  no image assets and every icon inherits the current theme colour
- **Custom components**: rounded cards with soft shadows, four button weights with
  hover/press states, inputs with placeholders and focus rings, status pills,
  initials avatars, KPI tiles, fading toast notifications, slim scrollbars
- **Styled tables**: zebra rows, soft headers, coloured status pills, sortable columns
- Sidebar navigation filtered by role, top bar with global search and notification bell
- Keyboard shortcuts: `Ctrl/Cmd+1..7` to switch pages, `Ctrl/Cmd+R` to refresh
- Empty states, inline validation, and live eligibility feedback on the issue desk

### The web interface

- **`com.sun.net.httpserver`** — the HTTP server bundled with the JDK, so the web
  front end costs zero dependencies. No Spring Boot, no Tomcat, no `npm install`.
- **Hand-written JSON codec** (`web/Json.java`) — writer plus a recursive-descent parser
- **~30 REST endpoints** covering every feature of the desktop app
- **Cookie sessions** with random tokens, HttpOnly and SameSite=Strict
- **Single-page front end** in vanilla JavaScript — no framework, no build step, so the
  source is readable and the folder can simply be opened
- **Charts redrawn as SVG in the browser** — line, dual-series line, bar, horizontal bar
  and donut, matching the desktop charts
- Same palette and design tokens as the Swing theme, plus a dark mode, responsive
  layout, live search, modals, toasts and the same keyboard shortcuts

### Testing

`./test.sh` runs 44 assertions across seven suites — validation, hashing, catalogue
and search, circulation rules, reservations, fines, and reporting/persistence —
including a restart check that proves data survives a reload.

```
44 passed, 0 failed
```

---

## 3. Storage

Data lives in `./data/` as UTF-8 CSV files — one per table (`books.csv`,
`members.csv`, `loans.csv`, …). Records are cached in memory and written through on
every change.

This was chosen over MySQL deliberately: the project runs anywhere with zero setup,
and the files are readable and diffable. The `Repository<T>` base class isolates all
persistence, so swapping in a JDBC implementation means writing one subclass per
entity and changing nothing else.

Folders created at runtime: `data/` (records), `logs/` (log file),
`exports/` (CSV exports), `backups/` (snapshots).

---

## 4. Where to look first

| To see | Open |
|---|---|
| All the business rules | `service/CirculationService.java` |
| Search scoring | `service/CatalogService.java` |
| The design system | `ui/swing/Theme.java` |
| Charts drawn from scratch | `ui/swing/component/ChartPanel.java` |
| Password security | `security/PasswordHasher.java` |
| How everything is wired | `AppContext.java` |
| The REST API | `web/ApiRouter.java` |
| The browser front end | `web/app.js` |

---

## 5. Troubleshooting

**"javac is not recognized"** — install a JDK, not just a JRE. Get Temurin JDK 21 from
adoptium.net, then close and reopen your terminal or VS Code so the PATH refreshes.

**`run.bat` fails with `0xfffffffe` or does nothing** — run the manual PowerShell commands
in section 1 instead.

**`chmod: not recognized` on Windows** — `chmod` is a macOS/Linux command. Skip it.

**Nothing appears in a browser** — this is a desktop application, not a website. Do not use
Live Server. The app opens in its own window.

**Permission denied on `./run.sh`** — run `chmod +x run.sh test.sh` first.

**Want to start over** — delete the `data` folder, or run `./run.sh --seed`.

**No display / running over SSH** — use `./run.sh --console`; it detects a headless
machine and falls back to the text interface automatically. The browser interface
also works over SSH if you forward port 8080.

**"Port 8080 is already in use"** — start it on another port: `run-web.bat 8081`,
then open http://localhost:8081.

**The browser shows a directory listing instead of the app** — you opened the folder
with Live Server or a file:// path. The app must be served by its own Java server:
run `run-web.bat` and open the address it prints.

---

### Author

**Pranav Machireddy** — B.Tech Computer Science and Engineering, Amrita Vishwa Vidyapeetham  
[Portfolio](https://pranav-machireddy.netlify.app) · [LinkedIn](https://www.linkedin.com/in/pranav-machireddy-554163311) · [GitHub](https://github.com/Pranava-M)
