# Architecture and OOP design

This document describes how the upgraded Student Management System is structured and why the original two-class console prototype was split into dedicated layers.

## Design goals

The original baseline kept student data, collection state, `Scanner` I/O, and hardcoded starter records inside two classes (`Student` and `StudentManagement`). That layout worked for a small classroom demo, but it made validation hard to reuse, prevented automated testing, and left the app vulnerable to `NumberFormatException` crashes on invalid input.

The upgraded architecture has four clear boundaries:

1. Domain models enforce invariants on construction and mutation.
2. Services coordinate business operations, duplicate checks, search, and roster analytics.
3. Repositories hide storage mechanics behind a small interface.
4. The console UI handles prompts, formatting, and input recovery without owning business rules.

## Package layout

```text
src/com/sms/
├── Main.java                 # CLI flags, dependency wiring, startup seeding
├── cli/
│   └── ConsoleUI.java        # Interactive menu, input loops, table formatting
├── exception/
│   ├── DuplicateStudentException.java
│   ├── StorageException.java
│   ├── StudentNotFoundException.java
│   └── ValidationException.java
├── model/
│   ├── AttendanceRecord.java # Immutable date + status + note entry
│   ├── AttendanceStatus.java # PRESENT, LATE, ABSENT, EXCUSED enum
│   ├── AttendanceSummary.java# Computed counts and attendance percentage
│   ├── ClassReport.java      # Roster-wide grade and attendance metrics
│   ├── GradeEntry.java       # Immutable subject + score + recorded date
│   └── Student.java          # Aggregate entity for records, grades, attendance
├── repository/
│   ├── CsvStudentRepository.java      # RFC-4180 CSV persistence with atomic writes
│   ├── InMemoryStudentRepository.java # Ephemeral store for tests and --in-memory mode
│   └── StudentRepository.java         # Persistence interface
├── service/
│   ├── SampleDataSeeder.java # Synthetic starter records (STU-1001..STU-1005)
│   └── StudentService.java   # Application operations and class reporting
└── util/
    └── InputValidator.java   # Shared validation and strict date/number parsing
```

## Layer responsibilities

```mermaid
flowchart LR
    Main["Main (Wiring & Flags)"] --> UI["ConsoleUI (CLI Layer)"]
    Main --> Service["StudentService (Application Logic)"]
    Main --> Repo["StudentRepository (Interface)"]
    UI --> Service
    UI --> Validator["InputValidator"]
    Service --> Model["Domain Models (Student, GradeEntry, AttendanceRecord)"]
    Service --> Repo
    Repo --> Csv["CsvStudentRepository"]
    Repo --> Mem["InMemoryStudentRepository"]
```

### Domain models (`com.sms.model`)

- `Student` owns its identity (`studentId`), profile fields (`name`, `age`), grade list, and attendance map. It exposes unmodifiable copies from `getGrades()` and `getAttendanceRecords()` so external callers cannot mutate internal state.
- `Student.getAverageGrade()` returns `OptionalDouble`. In the original version, an ungraded student returned `0.0`, which looked identical to a student who scored `0.0`. Returning `OptionalDouble.empty()` removes that ambiguity and prints `N/A` in reports.
- `Student` stores attendance in a `TreeMap<LocalDate, AttendanceRecord>`. Entries stay ordered chronologically, and recording a second entry for the same date updates that day's record cleanly instead of leaving duplicates.
- `GradeEntry`, `AttendanceRecord`, `AttendanceSummary`, and `ClassReport` are Java `record` types. They are immutable value objects with validation in their compact constructors.

### Attendance percentage formula

Attendance percentage is defined as:

```text
attendancePercentage = (presentCount + lateCount) / (totalSessions - excusedCount) * 100.0
```

Excused sessions are included in `totalSessions` and `excusedCount`, but excluded from the denominator so approved absences do not pull a student's percentage down. If a student has zero sessions or every recorded session is excused, `attendancePercentage` returns `OptionalDouble.empty()` and displays as `N/A`.

### Validation and exceptions (`com.sms.util`, `com.sms.exception`)

`InputValidator` centralizes all rules:

| Field | Rule |
| --- | --- |
| Student ID | 3-20 characters, normalized to uppercase, matching `^[A-Z0-9][A-Z0-9_-]{2,19}$` |
| Name | 2-80 characters, trimmed, at least one letter, no control characters |
| Age | Whole number from 5 to 120 |
| Grade score | Finite number from 0.0 to 100.0 |
| Subject | 1-60 characters, non-blank, no control characters |
| Date | Strict ISO-8601 calendar date (`YYYY-MM-DD`, rejects dates like `2026-02-30`) |
| Attendance status | `PRESENT` (`P`), `LATE` (`L`), `ABSENT` (`A`), or `EXCUSED` (`E`) |
| Attendance note | Optional, up to 120 characters, no control characters |

Failures raise typed exceptions (`ValidationException`, `StudentNotFoundException`, `DuplicateStudentException`, `StorageException`). `ConsoleUI` catches them at the boundary and prints actionable messages without terminating the session.

### Persistence (`com.sms.repository`)

`StudentService` depends on the `StudentRepository` interface. Unit tests inject `InMemoryStudentRepository`, while normal runs use `CsvStudentRepository`.

`CsvStudentRepository` stores all records in one RFC-4180 CSV file with five columns:

```csv
record_type,student_id,field_1,field_2,field_3
STUDENT,STU-1001,Elena Vance,19,
GRADE,STU-1001,Data Structures,88.50,2026-09-14
ATTENDANCE,STU-1001,2026-09-14,PRESENT,On time
```

Choosing a typed-row CSV layout keeps the repository dependency-free (no external JSON library required), opens cleanly in spreadsheets, and avoids fragile nested delimiters. Values containing commas or double quotes are escaped per RFC 4180. Writes go to a sibling temporary file first and move into place to prevent truncated files if a write fails mid-operation.

### Testable CLI (`com.sms.cli`)

`ConsoleUI` takes a `BufferedReader` and `PrintStream` through its constructor instead of binding directly to `System.in` and `System.out`. That design lets `ConsoleUITest` feed scripted interactive sessions (including invalid numbers, malformed dates, missing IDs, and abrupt EOF) and verify exact recovery behavior automatically.
