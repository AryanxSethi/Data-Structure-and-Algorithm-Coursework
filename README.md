# MangaFlow

MangaFlow is a Java Swing coursework project for managing a manga production
pipeline. It covers redraw/cleaning, two quality-control checks, translation,
final administrator sign-off, team assignment, progress tracking, search and
sorting, validation, activity history, and local persistence.

The application uses only the Java Standard Library (`java.base` and
`java.desktop`). There is no external database server, JavaFX, Maven, Gradle,
or third-party library dependency.

## Run the release jar

1. Install Java 17 or newer.
2. Download `MangaFlow.jar` from the repository's **GitHub Releases** page.
3. Run:

```powershell
java -jar MangaFlow.jar
```

No Ant installation or project folder is required for the release jar. The
login screen is expected to appear first.

## Build and test from source

Requirements: JDK 17 or newer and Apache Ant 1.10+.

```powershell
git clone https://github.com/AryanxSethi/Data-Structure-and-Algorithm-Coursework.git
cd Data-Structure-and-Algorithm-Coursework
ant clean test
ant run
```

`ant test` runs the custom service/data-structure test runner. `ant smoke`
constructs the Swing screens and dialogs without changing your real data.
`ant jar` creates `dist\MangaFlow.jar`.

## Demo accounts

| Role | Username | Password |
|---|---|---|
| Administrator | `admin` | `admin123` |
| Cleaner | `clean1` | `clean123` |
| Cleaner | `clean2` | `clean123` |
| Translator | `trans1` | `trans123` |
| Quality checker | `qc1` | `qc123` |
| Quality checker | `qc2` | `qc123` |

Accounts are created and managed by the administrator from the Users screen.
Passwords are stored in the database as salted SHA-256 hashes. The plain-text
`login-details.txt` export exists only to help assess the demo; it must not be
committed or shared publicly.

## Application data

Runtime data is independent of the repository and of the folder from which
Java is launched.

| Platform | Default data folder |
|---|---|
| Windows | `%USERPROFILE%\.mangaflow` |
| Linux / macOS | `~/.mangaflow` |

The folder contains:

- `data/mangaflow.dat` — the serialized application database and its backup;
- `login-details.txt` — the generated demo credential list.

The database is created with demo data on first launch. Delete the whole
`.mangaflow` folder to reset the application. To use a different folder:

```powershell
java -Dmangaflow.home="D:\MangaFlowData" -jar MangaFlow.jar
```

Earlier development builds stored data in the project directory. Those files
are not read automatically after this change; copy them into the new data
folder manually if you need to preserve old local data.

## Evaluation walkthrough

1. Launch the application and sign in as the administrator.
2. The dashboard shows welcome text, five KPI cards, a horizontally scrollable
   carousel of the five most recently created books, pending approvals, the
   workflow pipeline, and recent activity.
3. Open **Projects**; create or edit a project. Required fields and a positive
   page count are validated. Use the search modes:
   - exact title and exact deadline use binary search;
   - title contains, description, notes, assignee, and all-fields use linear
     search.
4. Use the sort controls to order by title, deadline, page count, or progress
   in ascending or descending order. Sorting is implemented with merge sort and
   reports the number of comparisons performed.
5. Open a project, assign users to a stage, and follow the five-stage workflow.
   A stage becomes available only when the previous stage has been approved.
   Rework requests reopen a stage, and users may undo a submission before the
   administrator approves it.
6. Sign in as an assigned cleaner, translator, or quality checker and open
   **My tasks**. Submit work, view team progress, or undo before approval.
7. Sign back in as the administrator to approve stages, request rework, and
   inspect the activity history. All completed actions are persisted locally.
8. Open **Users** to add, edit, or remove accounts and see the current
   credential-file location.

## Architecture

The project follows a Model–View–Controller structure:

- `com.mangaflow.model` — serializable domain entities and enums;
- `com.mangaflow.service` — persistence, validation, search, sorting, workflow,
  dashboard aggregation, seed data, and algorithms;
- `com.mangaflow.controller` — application wiring and actions exposed to the UI;
- `com.mangaflow.view` — Swing frames, panels, dialogs, and custom components;
- `com.mangaflow.service.structures` — activity stack, approval queue, and
  recent-projects queue;
- `com.mangaflow.util` — password hashing and application path resolution.

The central `AppContext` loads the database, creates the services and
controllers, and saves data after mutations.

## Coursework requirement coverage

| Requirement | Implementation |
|---|---|
| Dynamic Swing/JFrame system | `LoginFrame`, `MainFrame`, admin/user dashboard panels |
| MVC and multiple classes/packages | `model`, `service`, `controller`, `view` packages |
| JLabel, JTextArea, JTextField, JComboBox, JProgressBar, JTable | Used across login, dashboard, CRUD, and task screens |
| Stack, queue, list/ArrayList/LinkedList | `ActivityStack`, `PendingApprovalsQueue`, `RecentProjectsQueue`, model collections |
| At least five records on dashboard open | Five KPI cards and five recent books from `RecentProjectsQueue` |
| Admin dashboard welcome and statistics | Admin dashboard header, KPI row, carousel, approvals, pipeline |
| Admin CRUD for users and projects | `AdminController`, project and user panels/dialogs |
| User home and own-task page | `UserDashboardPanel`, `MyTasksPanel` |
| Search and binary/linear algorithms | `SearchService` exact-title/deadline binary search; field linear search |
| Sorting with comparison reporting | `SortService` merge sort and `SortResult` |
| Validation and exception handling | `ValidationService`, `NumberFormatException`, `IOException`, persistence errors |
| File input/output | `PersistenceService` binary save/atomic replace and backup |
| Comments for clarity | Javadocs and targeted algorithm/workflow comments throughout source |
| Report and two-machine testing | Separate coursework deliverables, not part of the runtime |

## Testing notes

The custom test runner covers seed data, authentication and user CRUD, project
validation and CRUD, the full workflow, rework/undo, workflow guards, merge sort
and binary/linear search, queues and stack, dashboard aggregation, persistence,
credential export, and application-home bootstrap behavior.

The current build passes all 12 test groups and the Swing smoke test.
`ant smoke` skips automatically when no graphical display is available. It uses
a temporary application home, so it does not modify the user's real MangaFlow
data. A dependency check on the release jar reports only `java.base` and
`java.desktop`.

## Troubleshooting

- **`java` is not recognised** — install JDK 17+ and add its `bin` folder to
  `PATH`.
- **`ant` is not recognised** — install Apache Ant and add its `bin` folder to
  `PATH`.
- **The application cannot save data** — make sure the application-data folder
  is writable, or run with `-Dmangaflow.home` pointing to a writable folder.
- **A damaged database is detected** — the startup dialog offers fresh demo
  data; the old file is quarantined in the data folder.
- **Headless test environment** — the unit tests still run; the UI smoke test
  reports `[SKIP]` because no display is available.
