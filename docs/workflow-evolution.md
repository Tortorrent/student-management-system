# Workflow evolution: baseline concept to upgraded system

This project started as a small console exercise built from a four-option flowchart and two Java files (`Student` and `StudentManagement`). Upgrading it into a maintainable repository meant fixing gaps in both the original control flow and the program structure.

## Baseline workflow (v1)

The original flowchart mapped out a four-branch menu loop:

```mermaid
flowchart TD
    Start(["START"]) --> Menu["Display Menu
    1. Add Student
    2. Add Grades
    3. Display All
    4. Exit"]
    Menu --> Choice{"User Choice?"}

    Choice -->|1| AddStu["Add Student"]
    AddStu --> EnterDetails["Enter Details"]
    EnterDetails --> SaveList["Save To List"]

    Choice -->|2| AddGrade["Add Grades"]
    AddGrade --> EnterGrade["Enter ID and Grade Info"]
    EnterGrade --> SaveList

    Choice -->|3| Display["Display All"]
    Display --> ShowList["Show list + Averages"]

    Choice -->|4| Exit["Exit"]
    Exit --> ExitMsg["Show Exit Message"]

    SaveList --> Back["Back To Menu"]
    ShowList --> Back
    Back --> EndNode(["END"])
    ExitMsg --> EndNode
```

### Gaps identified in the baseline

Reviewing the original flowchart alongside the v1 source files revealed five concrete issues:

1. Flow loop error in the original diagram: the `Back To Menu` box pointed downward to `END` instead of looping back to `Display Menu`.
2. Unhandled parsing exceptions: `Integer.parseInt` and `Double.parseDouble` had no error handling, so typing text for an age or score crashed the application immediately.
3. Missing domain validation: negative ages, grades above 100, blank names, and duplicate student IDs were accepted silently.
4. Incomplete scope: attendance tracking was part of the broader student record scope, yet v1 stored only grades.
5. Ephemeral state: all records lived in a single `ArrayList` and disappeared on exit.

## Upgraded workflow (v2)

The upgraded application adds validation loops, cancellation support, attendance tracking, search, roster analytics, and CSV persistence while keeping the interactive menu loop clear and predictable.

```mermaid
flowchart TD
    Start(["START"]) --> ParseArgs["Parse CLI Flags
    (--data, --in-memory, --empty)"]
    ParseArgs --> LoadRepo["Load Records via StudentRepository"]
    LoadRepo --> SeedCheck{"Empty roster and seeding enabled?"}
    SeedCheck -->|Yes| Seed["Seed 5 Synthetic Students"]
    SeedCheck -->|No| Menu
    Seed --> Menu["Display Main Menu (1-9)"]

    Menu --> ReadChoice["Read Menu Choice"]
    ReadChoice --> EofCheck{"EOF reached?"}
    EofCheck -->|Yes| EndNode(["END"])
    EofCheck -->|No| Branch{"Valid Option?"}

    Branch -->|Invalid| MenuErr["Print Error Message"] --> Menu

    Branch -->|1: Add Student| AddFlow["Prompt ID, Name, Age
    (validate + allow 'cancel')"]
    AddFlow --> DupCheck{"Duplicate ID?"}
    DupCheck -->|Yes| OpErr["Print Domain Error"] --> Menu
    DupCheck -->|No| Persist["Update Service & Auto-Save CSV"] --> Menu

    Branch -->|2: Record Grade| GradeFlow["Lookup ID -> Prompt Subject, Score, Date"]
    GradeFlow --> Found1{"Student exists?"}
    Found1 -->|No| OpErr
    Found1 -->|Yes| Persist

    Branch -->|3: Record Attendance| AttFlow["Lookup ID -> Prompt Date, Status, Note"]
    AttFlow --> Found2{"Student exists?"}
    Found2 -->|No| OpErr
    Found2 -->|Yes| Persist

    Branch -->|4: View Profile| Profile["Show Grades, Average, Attendance Log & Rate"] --> Menu
    Branch -->|5: Display All| Table["Render Formatted Roster Table"] --> Menu
    Branch -->|6: Search| Search["Filter by Partial ID or Name"] --> Menu
    Branch -->|7: Class Summary| Analytics["Compute Class Avg, Top Performer, Low Attendance"] --> Menu
    Branch -->|8: Remove Student| Remove["Lookup ID -> Confirm (y/N)"] --> Persist

    Branch -->|9: Save & Exit| SaveExit["Save Repository & Print Summary"] --> EndNode
```

## Summary of changes from v1 to v2

| Area | v1 baseline | v2 upgraded system |
| --- | --- | --- |
| Classes and layers | 2 flat classes in default package | Layered packages (`model`, `service`, `repository`, `cli`, `util`, `exception`) |
| Grade handling | Raw `double` list; empty average returned `0.0` | Immutable `GradeEntry` (subject, score, date); `OptionalDouble` average + letter grade |
| Attendance | Not implemented | Date-indexed `AttendanceRecord` (`PRESENT`, `LATE`, `ABSENT`, `EXCUSED`) + `AttendanceSummary` |
| Input handling | Unchecked `parseInt`/`parseDouble` crashes | Re-prompt loops with `cancel` support and strict date/number parsing |
| Persistence | In-memory only; lost on exit | `StudentRepository` abstraction with atomic RFC-4180 CSV storage |
| Testing | Manual console runs only | Automated unit and scripted CLI test runner (`com.sms.TestRunner`) + GitHub Actions CI |
