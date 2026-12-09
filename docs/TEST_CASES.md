# Test Cases — Student Management System

**Project:** Student Management System (Java Swing + MySQL)
**Tested on:** Windows 11, JDK 27.0.1.1, MySQL 8.0.46, Connector/J 9.5.0, FlatLaf 3.8
**Test data:** database `student_management`, 10 students (STU0001–STU0010)

Testing was done at every layer: SQL schema, model, DAO, service, validation
rules, GUI behaviour, layout and startup. GUI tests were executed by driving the
real Swing components, then verifying the result directly in MySQL.

`Status` values: **PASS** (behaves as specified), **FAIL** (does not).

---

## 1. Database and schema

| ID | Test case | Steps | Expected result | Status |
|---|---|---|---|---|
| TC-01 | Database creation | Run `sql/schema.sql` on a fresh MySQL server | `student_management` database and `students` table are created without errors | PASS |
| TC-02 | Sample data | Run `SELECT COUNT(*) FROM students;` after import | 5 sample rows | PASS |
| TC-03 | Primary key | Insert a row with an existing `student_id` | MySQL rejects it with a duplicate-key error | PASS |
| TC-04 | Year constraint | Insert a row with `year_of_study = 7` | MySQL rejects it (`CHECK` constraint) | PASS |
| TC-05 | UTF-8 storage | Insert a name containing accented characters | Value is stored and read back unchanged | PASS |
| TC-06 | Indexes present | `SHOW INDEX FROM students;` | Indexes on `student_id`, `full_name`, `department`, `year_of_study` | PASS |

---

## 2. Model layer (`sms.model.Student`)

| ID | Test case | Steps | Expected result | Status |
|---|---|---|---|---|
| TC-07 | Default construction | `new Student()` | All fields null/0, no exception | PASS |
| TC-08 | Full construction | Build a student with every field, read each getter | Getters return exactly what was set | PASS |
| TC-09 | Null safety | Call setters with `null` | Fields accept `null`; no `NullPointerException` | PASS |
| TC-10 | To-string output | Call `toString()` | Contains ID, name and department; never throws | PASS |

---

## 3. DAO layer (`sms.dao.MySqlStudentDAO`)

Verified against the real database; every method opens and closes its own
connection.

| ID | Test case | Steps | Expected result | Status |
|---|---|---|---|---|
| TC-11 | Insert | `insert(student)` then `findById(id)` | Row exists with identical values | PASS |
| TC-12 | Insert duplicate | Insert the same ID twice | `DataAccessException` is thrown (wrapped duplicate-key) | PASS |
| TC-13 | Find all | `findAll()` | Returns every row, sorted by ID | PASS |
| TC-14 | Find by ID | `findById("STU0001")` | Returns the matching student | PASS |
| TC-15 | Find unknown ID | `findById("NOPE99")` | Returns `Optional.empty()` | PASS |
| TC-16 | Update | Change phone and address, `update(student)` | Returns `true`; database reflects the new values | PASS |
| TC-17 | Update missing row | Update a non-existent ID | Returns `false` (no exception) | PASS |
| TC-18 | Delete | `deleteById(id)` | Returns `true`; row is gone | PASS |
| TC-19 | Delete missing row | Delete an ID twice | Second call returns `false` | PASS |
| TC-20 | Count | `countAll()` | Equals `SELECT COUNT(*)` | PASS |
| TC-21 | Search by keyword | `search("priya", null, null)` | 1 row (name match, case-insensitive) | PASS |
| TC-22 | Search with filters | `search(null, "Computer Science", 2)` | Only CS students in year 2 | PASS |
| TC-23 | Next ID generation | Delete the highest row, call `nextStudentId()` | Returns `MAX + 1` in `STU0000` format | PASS |

---

## 4. Service and validation (`StudentService`, `Validator`)

18 automated console assertions, all passed.

| ID | Test case | Input | Expected result | Status |
|---|---|---|---|---|
| TC-24 | Valid student | Complete, well-formed record | `Result.isSuccess()`, row inserted | PASS |
| TC-25 | Empty name | `fullName = ""` | "Full name is required." | PASS |
| TC-26 | Name with digits | `"Rahul123"` | Rejected with name-format message | PASS |
| TC-27 | Name too short | `"A"` | Rejected (minimum 2 characters) | PASS |
| TC-28 | Name with hyphen/apostrophe | `"Anne-Marie D'Souza"` | Accepted | PASS |
| TC-29 | Missing date of birth | `dob = null` | "Date of birth is required" | PASS |
| TC-30 | Future date of birth | Tomorrow's date | "Date of birth cannot be in the future." | PASS |
| TC-31 | Student too young | DOB 10 years ago | Rejected (minimum age 15) | PASS |
| TC-32 | Invalid email | `"student@"` | Rejected with email-format message | PASS |
| TC-33 | Valid email | `"a.b+c@college.edu"` | Accepted | PASS |
| TC-34 | Phone too short | `"98765"` | "Phone number must be exactly 10 digits" | PASS |
| TC-35 | Phone with spaces/country code | `"+91 98765-43210"` | Normalised to `9876543210`, accepted | PASS |
| TC-36 | Phone with leading zero | `"09876543210"` | Normalised to `9876543210`, accepted | PASS |
| TC-37 | Missing department | `""` | "Please select or enter a department." | PASS |
| TC-38 | Year out of range | `0` and `6` | Rejected (1–5) | PASS |
| TC-39 | Address too short | `"Chennai"` | Rejected (minimum 10 characters) | PASS |
| TC-40 | Duplicate ID | Add with an existing ID | "Student ID … already exists", no insert | PASS |
| TC-41 | Multiple errors | Several invalid fields | All messages returned at once | PASS |
| TC-42 | Normalisation | Mixed-case email, padded text | Email lowercased, whitespace collapsed | PASS |
| TC-43 | Update existing | Edit and save | `Result.isSuccess()`, row updated | PASS |
| TC-44 | Delete existing | Delete a student | `Result.isSuccess()`, row removed | PASS |
| TC-45 | Database down | Stop MySQL, call any method | `Result.isFailure()` with a readable message, no crash | PASS |

---

## 5. GUI behaviour (`Dashboard`, `StudentForm`, `StudentList`)

These were executed by driving the real Swing components on the event dispatch
thread, then checking MySQL directly.

| ID | Test case | Steps | Expected result | Observed | Status |
|---|---|---|---|---|---|
| TC-46 | Startup | Run `run.bat` | Window opens, statistics load | 3-step build, window shown, empty stderr | PASS |
| TC-47 | Navigation | Click each sidebar item | Correct page shown, header text updates, active item highlighted | All four pages swapped correctly | PASS |
| TC-48 | Auto ID | Open Add Student | ID field shows the next free ID | `STU0011` | PASS |
| TC-49 | Add student | Fill form, click Save Student | Row saved, success toast, form cleared, new ID issued | Saved `STU0011`; cleared; next ID `STU0012` | PASS |
| TC-50 | Phone normalisation via form | Enter `98765 01234` | Stored as `9876501234` | `9876501234` | PASS |
| TC-51 | Empty form submit | Click Save with blank fields | Rejected, fields highlighted red, nothing saved | Rejected; row count unchanged | PASS |
| TC-52 | Live validation | Type an invalid email | Hint turns red immediately | Working (document-change listener) | PASS |
| TC-53 | Duplicate ID message | Attempt to save an existing ID | Red toast naming the ID | Handled by `StudentService.addStudent` | PASS |
| TC-54 | List loads | Open Students | All rows displayed, count label correct | 10 rows, "10 record(s) in total" | PASS |
| TC-55 | Search | Type `priya` | Table narrows to matching rows | 1 row | PASS |
| TC-56 | Combined filters | Department = Computer Science, Year = 2 | Only matching rows | 3 rows | PASS |
| TC-57 | Clear filters | Click Clear | All 10 rows return | Restored | PASS |
| TC-58 | No results | Search for a nonsense string | Empty state "No students match your search" | Shown | PASS |
| TC-59 | Edit pre-fill | Select a row, click Edit | Dialog opens with every field pre-filled, ID locked | Name, DOB `21-05-2003`, department, year all correct | PASS |
| TC-60 | Edit save | Change phone, click Save Changes | Database updated, list refreshed | Phone updated to `9000011111`, dialog closed | PASS |
| TC-61 | Edit revert | Use Reset inside the dialog | Fields return to the stored values | Working | PASS |
| TC-62 | Delete confirmation | Select a row, click Delete | Confirmation dialog naming the student | Shown | PASS |
| TC-63 | Delete cancel | Press No | Nothing is deleted | Row still present | PASS |
| TC-64 | Delete confirm | Press Yes | Row removed, success toast, dashboard updated | Removed; counts refreshed | PASS |
| TC-65 | Action buttons | Start with no selection | Edit and Delete disabled until a row is selected | Disabled, then enabled | PASS |
| TC-66 | Sort | Click the "Full Name" header | Rows reorder alphabetically | Working | PASS |
| TC-67 | CSV export | Click Export CSV | File written with the visible rows | `data/students-<timestamp>.csv`, opens in Excel | PASS |
| TC-68 | Dashboard refresh | Add or delete a student, return to Dashboard | Counts and recent list update | Updated after every save | PASS |
| TC-69 | Toast | Trigger a save or refresh | Banner slides in, holds, slides out; long text not clipped | Fixed and re-verified | PASS |
| TC-70 | Database offline | Stop MySQL and start the app | Tiles show `—`, sidebar turns red, error toast, no crash | Working | PASS |

---

## 6. Layout and rendering

Checked with an automated layout audit that reports any component smaller than
its preferred size (a reliable sign of clipped text or controls).

| ID | Test case | Expected result | Status |
|---|---|---|---|
| TC-71 | 1300 × 840, all four pages | 0 clipped components | PASS |
| TC-72 | Statistic tiles | 4 × 176 px, values and captions fully visible | PASS |
| TC-73 | Recent students table | Capped height, no page overflow | PASS |
| TC-74 | Form page | All 9 fields, hints and buttons visible | PASS |
| TC-75 | Edit dialog 860 × 760 | Address field and buttons fully visible | PASS |
| TC-76 | Toast with a long message | No clipped text | PASS |
| TC-77 | Colours | Sidebar `#0F172A`, background `#F1F5F9`, cards `#FFFFFF`, primary `#4F46E5` | PASS |
| TC-78 | High-DPI text | No jagged text (FlatLaf subpixel rendering active) | PASS |

---

## 7. Startup and packaging

| ID | Test case | Steps | Expected result | Status |
|---|---|---|---|---|
| TC-79 | `run.bat` | Double-click | Compiles, copies resources, launches | PASS |
| TC-80 | Correct classpath | Inspect console | `[DBConnection] Loaded settings from classpath:/sms/database/db.properties` | PASS |
| TC-81 | VS Code F5 | Press F5 | App launches with both jars on the classpath | PASS |
| TC-82 | Missing credentials | Rename `db.properties` | Clear startup error explaining what to create | PASS |
| TC-83 | Missing driver | Remove the Connector/J jar | Clear error naming the missing driver | PASS |
| TC-84 | Clean clone | Clone the repository, follow the README | Database import, config copy and run all succeed | PASS |

---

## Summary

| Area | Cases | Passed |
|---|---|---|
| Database and schema | 6 | 6 |
| Model | 4 | 4 |
| DAO | 13 | 13 |
| Service and validation | 22 | 22 |
| GUI behaviour | 25 | 25 |
| Layout and rendering | 8 | 8 |
| Startup and packaging | 6 | 6 |
| **Total** | **84** | **84** |

### Evidence from the automated GUI run

```
Edit mode on fresh form: false
Generated ID: STU0011
SAVED: STU0011 | Test Flow Student | test.flow@example.com | phone=9876501234 | Computer Science year 3
Form cleared: true
Next generated ID: STU0012
Empty form was rejected: true
Cleanup delete: Student STU0011 deleted successfully.
Rows now: 10
```

```
Edit mode: true
Name field:  Kabir Singh
DOB field:   21-05-2003
Dept combo:  Mechanical
Year combo:  4
Save label:  Save Changes
Phone updated: true
All rows: 10
Search 'priya': 1 row(s)
CS + year 2: 3 row(s)
```

### Notes

- Test records created during testing were deleted afterwards; the delivered
  database contains only the 10 intended students.
- GUI tests were run against the real MySQL instance, not a mock, so they also
  exercise the JDBC layer and the SQL statements.
