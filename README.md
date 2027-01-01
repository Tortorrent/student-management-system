# Student Management System

A zero-dependency Java 17+ console application for managing student records, course grades, automatic averages, and session attendance, backed by atomic RFC-4180 CSV persistence and an automated unit test suite.

## Background and evolution

This project began as an early console assignment with two flat Java classes (`Student` and `StudentManagement`) and a four-option menu flowchart. In that first version, student records lived in a single `ArrayList`, attendance was missing, invalid numeric input crashed the program with an unhandled `NumberFormatException`, and all data vanished on exit.

This repository is the full engineering refactor of that baseline. It keeps the original domain scope (student records, grades, attendance, and automatic averages) and rebuilds it with separated layers, strict domain invariants, persistent CSV storage, and automated tests covering both business logic and interactive CLI input handling.

A side-by-side diagram of the original flowchart and the upgraded workflow is in [docs/workflow-evolution.md](docs/workflow-evolution.md).

## What it does

- Manages student profiles (`STU-1001` style normalized IDs, validated names, and age bounds from 5 to 120) with duplicate-ID protection.
- Records dated course grades (`0.0` to `100.0`), calculates arithmetic averages automatically via `OptionalDouble` (distinguishing ungraded students from a `0.0` score), and maps averages to A-F letter grades.
- Tracks session attendance by date with four statuses (`PRESENT`, `LATE`, `ABSENT`, `EXCUSED`), optional notes, chronological ordering, and automatic attendance percentages. Re-recording a date updates that session cleanly without creating duplicates.
- Computes roster-wide analytics, including total and graded student counts, class average grade, top performer, mean attendance rate, and low-attendance alerts (below 75%).
- Validates every input at both the CLI and domain boundaries so bad numbers, malformed calendar dates (such as `2026-02-30`), unknown student IDs, and abrupt EOF never crash the app.
- Persists all records, grades, and attendance logs to a single human-readable RFC-4180 CSV file with atomic temp-file replacement, or runs ephemerally with `--in-memory`.
- Ships with 21 automated tests across model, service, repository, and scripted CLI suites, plus a GitHub Actions CI workflow running on JDK 17 and JDK 21.

## Architecture overview

The codebase uses a four-layer package structure under `src/com/sms`:

| Layer | Package | Responsibility |
| --- | --- | --- |
| Presentation | `com.sms.cli` | Menu loop, validated input prompts, cancellation (`cancel`), and table formatting. Accepts `BufferedReader` and `PrintStream` via constructor injection for automated testing. |
| Application | `com.sms.service` | Coordinates CRUD operations, duplicate detection, search, class analytics, sample seeding, and repository saves. |
| Domain | `com.sms.model` | `Student` aggregate and immutable Java `record` types (`GradeEntry`, `AttendanceRecord`, `AttendanceSummary`, `ClassReport`) plus `AttendanceStatus`. |
| Persistence | `com.sms.repository` | `StudentRepository` interface with `CsvStudentRepository` (atomic RFC-4180 CSV) and `InMemoryStudentRepository` (tests and ephemeral runs). |
| Support | `com.sms.util`, `com.sms.exception` | Shared `InputValidator` rules and typed domain/storage exceptions (`ValidationException`, `StudentNotFoundException`, `DuplicateStudentException`, `StorageException`). |

```mermaid
flowchart LR
    Main["Main"] --> UI["ConsoleUI"]
    Main --> Service["StudentService"]
    Main --> Repo["StudentRepository"]
    UI --> Service
    UI --> Validator["InputValidator"]
    Service --> Model["Domain Models"]
    Service --> Repo
    Repo --> Csv["CsvStudentRepository"]
    Repo --> Mem["InMemoryStudentRepository"]
```

For full class details, validation constraints, attendance percentage math, and the CSV schema, see [docs/architecture.md](docs/architecture.md).

## Screenshots

| Roster Table & Class Analytics (`run.bat memory`) | Student Profile & Automated Tests (`run.bat test`) |
| --- | --- |
| ![Roster table and class summary analytics in the Student Management System console](docs/screenshots/cli-roster-analytics.png) | ![Student profile view and 21 passing automated tests in the Student Management System console](docs/screenshots/cli-profile-tests.png) |

## Repository structure

```text
student-management-system/
├── .github/workflows/ci.yml       # JDK 17 & 21 build + test workflow
├── data/
│   └── sample-students.csv        # Synthetic starter dataset (STU-1001..STU-1005)
├── docs/
│   ├── architecture.md            # OOP design, invariants, and CSV format
│   └── workflow-evolution.md      # Baseline v1 vs upgraded v2 flowcharts
├── src/com/sms/                   # Application source files
├── tests/com/sms/                 # Zero-dependency unit and CLI test suites
├── Makefile                       # Linux/macOS build, test, run, clean targets
├── run.bat                        # Windows batch launcher (run, test, build, clean)
├── LICENSE
└── README.md
```

## Quick start

Prerequisites: JDK 17 or newer (`javac` and `java` on `PATH`). No Maven, Gradle, or third-party JARs are required.

### Using Make (Linux / macOS)

```bash
# Compile with strict -Xlint:all -Werror and run all 21 tests
make test

# Launch the interactive CLI (creates data/students.csv seeded with synthetic sample data on first run)
make run

# Launch without writing to disk
make run-memory
```

### Using run.bat (Windows)

```bat
REM Compile with strict -Xlint:all -Werror and run all 21 tests
run.bat test

REM Compile and launch the interactive CLI (default when run with no arguments)
run.bat

REM Launch without writing to disk
run.bat memory
```

### Using javac and java directly (Linux / macOS / Windows)

Linux / macOS:

```bash
mkdir -p out/main out/test
javac --release 17 -Xlint:all -Werror -d out/main $(find src -name "*.java")
javac --release 17 -Xlint:all -Werror -cp out/main -d out/test $(find tests -name "*.java")

# Run the test suite
java -cp out/main:out/test com.sms.TestRunner

# Run the interactive application
java -cp out/main com.sms.Main
```

Windows PowerShell:

```powershell
New-Item -ItemType Directory -Force -Path out\main, out\test | Out-Null
javac --release 17 -Xlint:all -Werror -d out\main (Get-ChildItem -Recurse src -Filter *.java | ForEach-Object FullName)
javac --release 17 -Xlint:all -Werror -cp out\main -d out\test (Get-ChildItem -Recurse tests -Filter *.java | ForEach-Object FullName)

# Run the test suite
java -cp "out\main;out\test" com.sms.TestRunner

# Run the interactive application
java -cp out\main com.sms.Main
```

### CLI flags

```text
--data <path>   Use a custom CSV file path (default: data/students.csv)
--in-memory     Run without reading or writing files
--empty         Start with an empty roster instead of seeding sample records
-h, --help      Print usage instructions
```

## Sample CLI walkthrough

The snippet below shows a real session using the built-in synthetic dataset (`STU-1001` through `STU-1005`):

```text
============================================================
                Student Management System
============================================================
Storage: in-memory store
Loaded students: 5
Tip: Type 'cancel' at any prompt to return to the main menu.

------------------------- Main Menu ------------------------
  1. Add Student
  2. Record Grade
  3. Record Attendance
  4. View Student Profile
  5. Display All Students
  6. Search Students
  7. Class Summary & Analytics
  8. Remove Student
  9. Save & Exit
------------------------------------------------------------
Choose an option (1-9): 5

--- All Students ---
+------------+----------------------+-----+--------+----------+-------+-------------+
| ID         | Name                 | Age | Grades | Average  | Grade | Attendance  |
+------------+----------------------+-----+--------+----------+-------+-------------+
| STU-1001   | Elena Vance          |  19 |      2 |    90.25 | A     |      100.0% |
| STU-1002   | Marcus Chen          |  20 |      2 |    81.25 | B     |       66.7% |
| STU-1003   | Priya Patel          |  21 |      2 |    93.25 | A     |      100.0% |
| STU-1004   | Jordan Taylor        |  18 |      2 |    73.75 | C     |       50.0% |
| STU-1005   | Noah Alvarez         |  22 |      2 |    87.00 | B     |       75.0% |
+------------+----------------------+-----+--------+----------+-------+-------------+

Choose an option (1-9): 4

--- Student Profile ---
Student ID: STU-1001
ID:         STU-1001
Name:       Elena Vance
Age:        19
Average:    90.25 (A)
Attendance: 100.0% (Present: 3, Late: 1, Absent: 0, Excused: 0)

Grades (2):
  - Data Structures         88.50  (2026-09-14)
  - Discrete Math           92.00  (2026-09-21)

Attendance Log (4):
  - 2026-09-14  Present  - On time
  - 2026-09-16  Present
  - 2026-09-18  Late     - Bus delay
  - 2026-09-21  Present

Choose an option (1-9): 7

--- Class Summary & Analytics ---
Total Students:      5
Graded Students:     5
Class Average Grade: 85.10
Top Performer:       Priya Patel (STU-1003) - 93.25 (A)
Avg Attendance Rate: 78.3%
Low Attendance (<75%):
  - Marcus Chen (STU-1002): 66.7% (2/3 attended, 1 absent)
  - Jordan Taylor (STU-1004): 50.0% (2/4 attended, 2 absent)
```

### Example test run output

```text
=== StudentModelTest ===
  [PASS] testAllExcusedAttendanceReturnsEmptyPercentage
  [PASS] testAttendanceStatusParsingShortcuts
  [PASS] testAttendanceTrackingPercentageAndDateOverwrite
  [PASS] testCollectionsAreDefensivelyCopied
  [PASS] testGradeAdditionsAndAverageCalculation
  [PASS] testGradeValidationRejectsInvalidScoresAndSubjects
  [PASS] testStudentCreationRejectsInvalidInputs
  [PASS] testValidStudentCreationAndNormalization
  [PASS] testZeroGradeDistinctFromUngraded

=== StudentServiceTest ===
  [PASS] testAddFindUpdateAndRemoveStudent
  [PASS] testClassReportOnEmptyAndPopulatedRoster
  [PASS] testDuplicateStudentIdIsRejected
  [PASS] testMissingStudentIdThrowsNotFound
  [PASS] testSearchByIdAndName
  [PASS] testSeedSampleDataOnlyWhenEmpty

=== CsvStudentRepositoryTest ===
  [PASS] testMalformedCsvThrowsStorageException
  [PASS] testMissingFileReturnsEmptyList
  [PASS] testSampleCsvFixtureLoadsCleanly
  [PASS] testSaveAndLoadRoundTripWithSpecialCharacters

=== ConsoleUITest ===
  [PASS] testBadInputNeverCrashesAndRecoversCleanly
  [PASS] testMissingStudentAndGracefulEofExit

------------------------------------------------------------
Test Summary: 21 passed, 0 failed, 21 total
------------------------------------------------------------
```

## Roadmap

- Weighted grade categories (assignments, labs, midterm, final exam) and per-course GPA calculation.
- Bulk CSV import/export commands from inside the interactive menu.
- Optional SQLite implementation of `StudentRepository` for larger rosters and concurrent access.
- Optional REST API or lightweight web interface reusing `StudentService` without changing domain code.
