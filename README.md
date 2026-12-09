# Student Management System

A desktop application for managing student records, built with **Java Swing** and **MySQL**.
It was developed as a B.Tech final-year mini project and demonstrates a clean, layered
architecture (MVC + DAO) with a modern, custom-designed interface.

![Dashboard](docs/screenshots/home.png)

**Live project page:** https://dinesh010106.github.io/student-management-system/

---

## Table of contents

1. [Features](#features)
2. [Screenshots](#screenshots)
3. [Technology stack](#technology-stack)
4. [Project structure](#project-structure)
5. [Architecture](#architecture)
6. [Getting started](#getting-started)
7. [How to use](#how-to-use)
8. [Validation rules](#validation-rules)
9. [Testing](#testing)
10. [Troubleshooting](#troubleshooting)
11. [Future scope](#future-scope)

---

## Features

**Student records**
- Create, read, update and delete student records (full CRUD)
- Automatic ID generation (`STU0001`, `STU0002`, ...) with duplicate prevention
- Search by ID, name or email
- Filter by department and year of study (combinable with search)
- Sortable table (click any column header)
- Export the current view to CSV (opens correctly in Excel)
- Confirmation dialog before deleting a record

**Data quality**
- Field-by-field validation with live feedback while typing
- All validation errors reported at once, not one at a time
- Phone numbers normalised (`+91 98765-43210` → `9876543210`)
- Email addresses normalised to lowercase
- Duplicate ID check before the insert reaches MySQL
- Database `CHECK` constraint on year of study as a second line of defence

**Interface**
- Dashboard with live statistics (total, departments, gender split)
- Recent-students table and quick actions
- Dark sidebar navigation with a live database status indicator
- Non-blocking toast notifications for success and error messages
- Custom design system: colours, typography, rounded buttons, cards, 18 vector icons
- Handles a stopped MySQL service gracefully — the window stays open and explains why

---

## Screenshots

| Dashboard | Student records |
|---|---|
| ![Dashboard](docs/screenshots/home.png) | ![Student list](docs/screenshots/students.png) |

| Registration form | Toast notification |
|---|---|
| ![Add student](docs/screenshots/add.png) | ![Toast](docs/screenshots/students-toast.png) |

---

## Technology stack

| Layer | Technology |
|---|---|
| Language | Java 17+ (developed and tested on JDK 27) |
| GUI | Java Swing, custom design system |
| Look and feel | [FlatLaf 3.8](https://www.formdev.com/flatlaf/) |
| Database | MySQL 8.0 (InnoDB, UTF-8) |
| Database access | JDBC with MySQL Connector/J 9.5 |
| Architecture | MVC + DAO, service layer with `Result<T>` |
| Build | Plain `javac` (no Maven/Gradle required) |
| IDE support | VS Code (config included) |

---

## Project structure

```
StudentManagementSystem/
├── src/sms/
│   ├── Main.java                      entry point and dependency wiring
│   ├── model/
│   │   ├── Student.java               entity (fields, getters/setters)
│   │   └── Gender.java                enum
│   ├── database/
│   │   ├── DBConnection.java          the only class that knows the JDBC URL
│   │   ├── db.properties              real credentials (NOT in Git)
│   │   └── db.properties.example      template to copy
│   ├── dao/
│   │   ├── StudentDAO.java            storage interface
│   │   ├── MySqlStudentDAO.java       JDBC implementation
│   │   └── DataAccessException.java   wraps SQLException
│   ├── service/
│   │   ├── StudentService.java        business rules, validation, ID generation
│   │   └── Result.java                success/failure wrapper
│   ├── util/
│   │   └── Validator.java             all field rules in one place
│   └── view/
│       ├── Dashboard.java             main window, navigation, statistics
│       ├── StudentForm.java           add/edit form
│       ├── StudentList.java           records table, search, export
│       └── components/                design system
│           ├── Theme.java             colours, fonts, FlatLaf setup
│           ├── Icons.java             vector icons drawn at runtime
│           ├── RoundedButton.java     button with variants
│           ├── CardPanel.java         rounded card
│           ├── StatCard.java          dashboard metric tile
│           ├── Toast.java             animated notification
│           ├── TableStyle.java        table look and renderers
│           └── Sidebar.java           navigation rail
├── lib/
│   ├── mysql-connector-j-9.5.0.jar
│   └── flatlaf-3.8.jar
├── sql/
│   └── schema.sql                     database, table, indexes, sample rows
├── docs/
│   ├── screenshots/                   images used in this README
│   └── TEST_CASES.md                  test case document
├── .vscode/                           VS Code run configuration
├── .gitignore
├── run.bat                            compile + run in one step
└── README.md
```

---

## Architecture

```
        User
         │
         ▼
┌──────────────────┐   calls   ┌───────────────────┐   calls   ┌──────────────────┐
│   view  (Swing)  │ ────────► │  service          │ ────────► │  dao             │
│  Dashboard       │           │  StudentService   │           │  StudentDAO      │
│  StudentForm     │ ◄──────── │  Result<T>        │ ◄──────── │  MySqlStudentDAO │
│  StudentList     │  results  │  Validator rules  │  students │                  │
└──────────────────┘           └───────────────────┘           └────────┬─────────┘
                                                                        │ JDBC
                                                                        ▼
                                                               ┌──────────────────┐
                                                               │  MySQL 8.0       │
                                                               │  student_manage- │
                                                               │  ment.students   │
                                                               └──────────────────┘
```

**Rules the code follows**

- The view never writes SQL and never sees a `Connection`.
- The service never touches Swing and never throws — every outcome is a `Result<T>`.
- The DAO never validates and never shows messages — it only reads and writes.
- `Main` is the only place where objects are created and wired together.
- All business numbers (minimum age, year range, name length) live in `Validator`.

Replacing MySQL with another database would mean writing one new DAO class.

---

## Getting started

### Prerequisites

| Requirement | Version used | Check with |
|---|---|---|
| JDK | 17 or newer (27 tested) | `java -version` |
| MySQL Server | 8.0 | `mysql --version` |

### 1. Get the project

```bash
git clone https://github.com/Dinesh010106/student-management-system.git
cd student-management-system
```

### 2. Create the database

Open a terminal in the project folder:

```bash
mysql -u root -p < sql/schema.sql
```

Or open `sql/schema.sql` in MySQL Workbench and execute it.
This creates the database `student_management`, the `students` table, indexes,
and five sample rows.

Verify:

```sql
USE student_management;
SELECT COUNT(*) FROM students;
```

### 3. Configure the connection

Copy the template and set your MySQL password:

```powershell
# Windows PowerShell
Copy-Item src\sms\database\db.properties.example src\sms\database\db.properties
```

```bash
# macOS / Linux
cp src/sms/database/db.properties.example src/sms/database/db.properties
```

Edit `src/sms/database/db.properties`:

```properties
db.url=jdbc:mysql://localhost:3306/student_management?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Kolkata&characterEncoding=UTF-8
db.user=root
db.password=YOUR_PASSWORD
```

> `db.properties` is listed in `.gitignore`. Never commit real credentials.

### 4. Run

**Windows:** double-click `run.bat`, or from a terminal:

```powershell
.\run.bat
```

**VS Code:** open the folder and press **F5** (the launch configuration is included).

**Manual:**

```bash
javac -encoding UTF-8 -cp "lib/*" -d out $(find src -name "*.java" | tr '\n' ' ')
java -cp "out;lib/*" sms.Main        # Windows: use ; as the separator
```

`run.bat` does three things: compile every source file, copy `db.properties`
into `out/`, then launch `sms.Main`.

---

## How to use

1. **Dashboard** — totals, department count, gender split, the six most recent
   students, and a live database status indicator.
2. **Add Student** — the ID is generated for you. Fill in the fields; each one
   validates as you type. Press **Save Student**.
3. **Students** — search by ID, name or email, filter by department and year,
   click a column header to sort. Select a row to enable **Edit** and **Delete**,
   or double-click it. **Export CSV** writes the visible rows to `data/`.
4. **Edit** — opens the same form in a dialog with the ID locked.
5. **Delete** — always asks for confirmation first.

Message conventions:

| Colour | Meaning |
|---|---|
| Green toast | operation succeeded |
| Red toast | something failed; the message says what to fix |
| Amber sidebar block | MySQL is unreachable |

---

## Validation rules

| Field | Rule |
|---|---|
| Full name | Required, 2–100 characters, letters plus space `.` `'` `-` |
| Date of birth | Required, not in the future, age 15–100 (`dd-MM-yyyy`, `dd/MM/yyyy` or `yyyy-MM-dd`) |
| Gender | Must be selected |
| Email | Required, `name@domain.tld` format, maximum 120 characters |
| Phone | Required, exactly 10 digits after normalisation |
| Department | Required, maximum 60 characters |
| Year of study | 1–5 (enforced in Java **and** by a MySQL `CHECK` constraint) |
| Address | Required, 10–255 characters |

---

## Testing

The application was tested at every layer, not only through the interface:

| Layer | What was tested | Result |
|---|---|---|
| Model | construction, nulls, formatting | passed |
| DAO | all 9 operations against real MySQL (insert, duplicate, update, search, delete) | passed |
| Service | 18 validation and business-rule cases | 18 / 18 |
| GUI | add, edit, delete, search and filters driven through the real form | passed |
| Layout | automated clipping audit at 1300 × 840 | 0 clipped components |
| Startup | `run.bat` end-to-end, empty stderr | passed |

The full test case document is in [`docs/TEST_CASES.md`](docs/TEST_CASES.md).

---

## Troubleshooting

| Symptom | Cause | Fix |
|---|---|---|
| "Database unavailable" dialog | MySQL service is stopped | Start the **MySQL80** service (`services.msc`) |
| `Access denied for user 'root'` | Wrong password in `db.properties` | Fix `db.password` |
| `Unknown database 'student_management'` | Schema not imported | Run `mysql -u root -p < sql/schema.sql` |
| `db.properties not found` | Template not copied | Copy `db.properties.example` to `db.properties` |
| `Communications link failure` | MySQL not running or wrong port | Check the service and port 3306 |
| Console shows `Select C:\Windows\system32\cmd.exe` and the app freezes | Windows QuickEdit paused the console | Press `Esc` in the console; disable QuickEdit in console properties |
| `COMPILATION FAILED` | Java errors | Read the first error in the console |
| F5 does nothing in VS Code | Java extension still starting | Wait for the progress bar, or run *Java: Clean Java Language Server Workspace* |

Logs from the service layer are printed to the console, prefixed with
`[StudentService]` or `[DBConnection]`.

---

## Future scope

- Login screen with roles (admin / staff)
- Attendance and marks modules
- Photo upload for each student
- PDF report cards
- Web version using Spring Boot (the service and DAO layers are reusable)
- Cloud-hosted MySQL so the desktop app works from any computer

---

## Author

**Dinesh T**
B.Tech — Final Year Mini Project

> Add your college name and project guide here before submitting the report.
#   - s t u d e n t - m a n a g e m e n t - s y s t e m  
 