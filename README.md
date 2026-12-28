# College Meeting Tracker (v4)

**Institution:** GSSS Institute of Engineering and Technology for Women, Mysuru  
**Department:** CSE(AI&ML)  
**Database:** `college_meeting_tracker_v4` (MySQL)  
**Application Port:** `8082`  
**URL:** `http://localhost:8082`

A complete Java 17 + Spring Boot 3.3.5 + MySQL + Spring Data JPA + Spring Security full-stack web application for managing college meetings, agendas, discussion-based automatic task assignment, faculty final status tracking, **Minutes of Meeting (MoM)**, and **Action Taken Reports (ATR)** with A4 landscape PDF printing.

---

## Key Features

- **Role-Based Authentication & Backend Authorization** (Spring Security + BCrypt + Session):
  - **HOD:** Create/edit/delete meetings (with initial Agenda lines & auto-selected `CSE(AI&ML)`), add/edit/delete agendas, automatically assign tasks (to faculty or themselves), view all tasks, enter/edit any final status, view auto-generated MoM & print ATR PDF.
  - **FACULTY:** View meetings and agendas; view **only their own** assigned tasks on the combined **Agenda & Action Tracking** page; enter/edit **only their own** final status when completed; view MoM & ATR.
  - **PRINCIPAL:** View-only access across meetings, agendas, tasks, MoM, and ATR.
  - **SECRETARY:** View-only access across meetings, agendas, tasks, MoM, and ATR.
  - *(No Admin role, no Security role name — strictly `SECRETARY`.)*
- **Create Meeting → Auto Agenda → Combined Agenda & Action Tracking:**
  - Add agenda lines right inside **Create Meeting** (`CSE(AI&ML)` auto-selected, no HOD/Created By column or `(Auto)` label displayed).
  - Saved agenda lines load automatically in the unified **Agenda & Action Tracking** page (`workspace.html`), where HOD can click **Edit** to write Discussion, Action Planned, and select In-Charge, then click **Assign Task**.
  - Duplicate prevention ensures **at most one task per agenda** (enforced in both service logic and MySQL `UNIQUE KEY`).
  - Editing an agenda **after** task assignment automatically synchronizes Discussion, Action Planned, and In-Charge **without overwriting** the faculty member's saved Final Status.
  - **Final Status** is a free-text entry editable by the assigned Faculty and HOD when completed (no `PENDING` / `IN PROGRESS` / `COMPLETED` dropdowns or terms).
- **Automatic Reports:**
  - **MoM** is automatically generated from the meeting details and discussions recorded in the meeting (no PDF button on MoM).
  - **ATR** is formatted with the official `Department of CSE(AI&ML)` header and **exact 5 columns**: `#`, `Agenda / Ref.`, `Discussion`, `Action Planned & In-Charge`, `Final Status`, with **Print / Save as PDF** in A4 Landscape.

---

## Tech Stack

| Layer | Technology |
| --- | --- |
| Frontend | HTML5, CSS3, Vanilla JavaScript |
| Backend | Java 17, Spring Boot 3.3.5 |
| Security | Spring Security 6, `BCryptPasswordEncoder`, Session Auth |
| Persistence | Spring Data JPA, Hibernate (`ddl-auto=update`) |
| Database | MySQL (`college_meeting_tracker_v4`) |
| Build Tool | Maven |
| IDE | Visual Studio Code (`.vscode/` preconfigured) |

---

## Demo Login Accounts

All passwords are stored as BCrypt hashes and seeded automatically on startup by `DataInitializer` (without creating duplicates or overwriting existing records):

| Role | Name | Email | Password |
| --- | --- | --- | --- |
| `HOD` | Dr. Manjuprasad B | `hod@college.com` | `Manju@123` |
| `FACULTY` | Dr. Aprita Shankar S I | `faculty1@college.com` | `Aprita@123` |
| `FACULTY` | Ranjani Pradeep | `faculty2@college.com` | `Ranjani@123` |
| `FACULTY` | Dr. Chaya P | `faculty3@college.com` | `Chaya@123` |
| `FACULTY` | Geetha AL | `faculty4@college.com` | `Geetha@123` |
| `PRINCIPAL` | Dr. Shivkumar | `principal@college.com` | `Shivkumar@123` |
| `SECRETARY` | Anupama B Pandit | `security@college.com` | `Anupama@123` |

*(Note: The Secretary account uses the requested email `security@college.com` with role `SECRETARY`.)*

---

## Prerequisites

- **Java 17** or newer (`java -version`)
- **Apache Maven 3.8+** (`mvn -version`)
- **MySQL 8.0+** running locally on port `3306`
- **Visual Studio Code** with *Extension Pack for Java* and *Spring Boot Extension Pack* (recommended)

---

## Database Setup

1. Start your MySQL server.
2. Hibernate (`spring.jpa.hibernate.ddl-auto=update`) automatically creates the `college_meeting_tracker_v4` database and all four tables (`users`, `meetings`, `agenda_items`, `action_items`) on first launch.
3. Optionally, you can run the reference SQL script first:
   ```sql
   SOURCE database/schema.sql;
   ```
4. Configure your MySQL credentials **outside public source code** using environment variables (recommended):
   - **Windows PowerShell:**
     ```powershell
     $env:DB_USERNAME="root"
     $env:DB_PASSWORD="your_mysql_password"
     ```
   - **macOS / Linux:**
     ```bash
     export DB_USERNAME=root
     export DB_PASSWORD=your_mysql_password
     ```
   - Or update `src/main/resources/application.properties` (or create a git-ignored `application-local.properties`).

---

## Running the Project

### Fastest Option A: Zero-Setup Mode (No MySQL Needed)
Runs with a persistent local file database in MySQL compatibility mode (`./data/college_meeting_tracker_v4.mv.db`), so your data is saved across restarts with **zero setup**:
- **Windows:** Double-click `run-demo.bat`
- **macOS / Linux:** `./run-demo.sh`
- **Terminal:** `mvn spring-boot:run -Pdemo`

### Fastest Option B: One-Click MySQL Mode
Connects to your local MySQL server (`college_meeting_tracker_v4` created automatically). On the first run it prompts for your MySQL password and saves it locally in `.env` (ignored by Git) so you never have to type it again:
- **Windows:** Double-click `run.bat`
- **macOS / Linux:** `./run.sh`

### Option 1: Terminal (Maven)

```bash
cd College_Meeting_Tracker_v4
mvn clean
mvn spring-boot:run
```

Then open **`http://localhost:8082`** in your browser.

### Option 2: Visual Studio Code

1. Open the `College_Meeting_Tracker_v4` folder in VS Code.
2. Update `DB_PASSWORD` in `.vscode/launch.json` with your local MySQL password (do not commit real passwords).
3. Press **`F5`** (or select **Run and Debug → Run College Meeting Tracker (Port 8082)**).
4. Open **`http://localhost:8082`**.

---

## Running Automated Tests

The test suite uses an isolated in-memory H2 database in MySQL compatibility mode (test scope only) so you can verify everything without modifying your MySQL data:

```bash
mvn clean test
```

Tests verify:
- Demo account BCrypt seeding and `SECRETARY` role assignment (no `ADMIN` or `SECURITY` roles)
- Invalid credentials & unauthenticated API protection (`401`)
- HOD-only meeting & agenda CRUD (`403` for other roles)
- Strict meeting type & department validation
- Exact automatic mapping from Agenda → Action Item
- Duplicate task assignment prevention (`409 Conflict`)
- Faculty isolation (view & update only own tasks; `403` on others)
- Principal & Secretary view-only enforcement (`403` on writes)
- Agenda edit synchronization preserving Faculty Final Status
- Dynamic MoM and 5-column ATR report generation

---

## Project Structure

```text
College_Meeting_Tracker_v4/
├── .vscode/
│   ├── extensions.json
│   ├── launch.json
│   └── settings.json
├── database/
│   └── schema.sql
├── pom.xml
├── README.md
└── src/
    ├── main/
    │   ├── java/com/college/meetingtracker/
    │   │   ├── MeetingTrackerApplication.java
    │   │   ├── config/        (SecurityConfig, DataInitializer)
    │   │   ├── controller/    (Auth, User, Meeting, Agenda, ActionItem, Report, Dashboard, GlobalExceptionHandler)
    │   │   ├── dto/           (Request & Response records)
    │   │   ├── model/         (Role, User, Meeting, AgendaItem, ActionItem)
    │   │   ├── repository/    (User, Meeting, AgendaItem, ActionItem)
    │   │   └── service/       (Auth, User, Meeting, Agenda, ActionItem, Report, Dashboard)
    │   └── resources/
    │       ├── application.properties
    │       └── static/
    │           ├── index.html      (Login)
    │           ├── dashboard.html  (Dashboard)
    │           ├── meetings.html   (Meetings CRUD + Filters)
    │           ├── workspace.html  (Agenda + Assign Task)
    │           ├── actions.html    (Action Tracking + Final Status)
    │           ├── mom.html        (Minutes of Meeting)
    │           ├── atr.html        (5-Column Action Taken Report)
    │           ├── favicon.svg
    │           ├── css/style.css
    │           └── js/app.js
    └── test/
        ├── java/com/college/meetingtracker/MeetingTrackerIntegrationTest.java
        └── resources/application-test.properties
```

---

## Allowed Values

- **Meeting Types:**
  - `Principal + HOD Meeting`
  - `HOD + Faculty Meeting`
  - `Principal + HOD + Secretary Meeting`
- **Departments:**
  - `CSE`, `CSE (AI & ML)`, `AIDS`, `ECE`, `EEE`
- **Task Statuses:**
  - `PENDING` (initial), `IN PROGRESS`, `COMPLETED`

---

## API Overview

| Method | Endpoint | Access | Description |
| --- | --- | --- | --- |
| `POST` | `/api/auth/login` | Public | Authenticate and create session |
| `POST` | `/api/auth/logout` | Public | Invalidate session |
| `GET` | `/api/auth/me` | Authenticated | Get logged-in user profile |
| `GET` | `/api/dashboard/summary` | All Roles | KPI counts and recent meetings |
| `GET` | `/api/users/assignable` | All Roles | HOD & Faculty list for In-Charge |
| `GET` | `/api/meetings` | All Roles | List/search/filter meetings |
| `POST` | `/api/meetings` | HOD | Create meeting |
| `PUT` | `/api/meetings/{id}` | HOD | Update meeting |
| `DELETE` | `/api/meetings/{id}` | HOD | Delete meeting |
| `GET` | `/api/agendas/meeting/{meetingId}` | All Roles | List saved agendas for meeting |
| `POST` | `/api/agendas` | HOD | Save agenda item |
| `PUT` | `/api/agendas/{id}` | HOD | Update agenda (syncs linked task) |
| `DELETE` | `/api/agendas/{id}` | HOD | Delete agenda item |
| `POST` | `/api/actions/assign/{agendaId}` | HOD | Auto-create task from agenda |
| `GET` | `/api/actions` | All Roles | List/filter tasks (Faculty: own only) |
| `GET` | `/api/actions/meeting/{meetingId}` | All Roles | List tasks for a meeting |
| `GET` | `/api/actions/faculty/{facultyId}` | HOD/Principal/Secretary/Self | List tasks for a faculty member |
| `PUT`/`PATCH` | `/api/actions/{id}/status` | HOD / Assigned Faculty | Update status & final status |
| `GET` | `/api/reports/mom/{meetingId}` | All Roles | Generate dynamic MoM JSON |
| `GET` | `/api/reports/atr/{meetingId}` | All Roles | Generate dynamic 5-column ATR JSON |

---

## Troubleshooting

- **MySQL Access Denied:** Verify `DB_USERNAME` and `DB_PASSWORD` match your local MySQL root/user credentials.
- **Port 8082 Already in Use:** Stop any previous Spring Boot instance or set `SERVER_PORT=8083`.
- **Blank Print Preview:** Use the **Print / Save as PDF** button on MoM/ATR after the report finishes loading; allow popups for `localhost:8082` if your browser blocks the dedicated print window.
