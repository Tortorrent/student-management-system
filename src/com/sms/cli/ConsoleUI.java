package com.sms.cli;

import com.sms.exception.DuplicateStudentException;
import com.sms.exception.StorageException;
import com.sms.exception.StudentNotFoundException;
import com.sms.exception.ValidationException;
import com.sms.model.AttendanceRecord;
import com.sms.model.AttendanceStatus;
import com.sms.model.AttendanceSummary;
import com.sms.model.ClassReport;
import com.sms.model.GradeEntry;
import com.sms.model.Student;
import com.sms.service.StudentService;
import com.sms.util.InputValidator;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintStream;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

/**
 * Interactive console presentation layer.
 * Handles menu navigation, safe input parsing, and formatted output without leaking
 * business logic or crashing on malformed user input.
 */
public class ConsoleUI {

    private static final String CANCEL_KEYWORD = "cancel";

    private final StudentService service;
    private final BufferedReader reader;
    private final PrintStream out;

    public ConsoleUI(StudentService service, BufferedReader reader, PrintStream out) {
        this.service = service;
        this.reader = reader;
        this.out = out;
    }

    public void run() {
        out.println("============================================================");
        out.println("                Student Management System                   ");
        out.println("============================================================");
        out.println("Storage: " + service.describeStorage());
        out.println("Loaded students: " + service.getStudentCount());
        out.println("Tip: Type 'cancel' at any prompt to return to the main menu.");

        boolean running = true;
        while (running) {
            printMenu();
            String choice = readLine("Choose an option (1-9): ");
            if (choice == null) {
                out.println("\nInput stream closed. Exiting.");
                break;
            }

            switch (choice.trim()) {
                case "1" -> handleAddStudent();
                case "2" -> handleRecordGrade();
                case "3" -> handleRecordAttendance();
                case "4" -> handleViewStudentProfile();
                case "5" -> handleDisplayAllStudents();
                case "6" -> handleSearchStudents();
                case "7" -> handleClassSummary();
                case "8" -> handleRemoveStudent();
                case "9" -> {
                    handleExit();
                    running = false;
                }
                default -> out.println("[Error] Invalid menu option. Enter a number from 1 to 9.");
            }
        }
    }

    private void printMenu() {
        out.println();
        out.println("------------------------- Main Menu ------------------------");
        out.println("  1. Add Student");
        out.println("  2. Record Grade");
        out.println("  3. Record Attendance");
        out.println("  4. View Student Profile");
        out.println("  5. Display All Students");
        out.println("  6. Search Students");
        out.println("  7. Class Summary & Analytics");
        out.println("  8. Remove Student");
        out.println("  9. Save & Exit");
        out.println("------------------------------------------------------------");
    }

    private void handleAddStudent() {
        out.println("\n--- Add Student ---");
        String id = promptValidated("Student ID (e.g., STU-1006): ", InputValidator::normalizeAndValidateStudentId);
        if (id == null) {
            return;
        }
        String name = promptValidated("Full Name: ", InputValidator::validateName);
        if (name == null) {
            return;
        }
        Integer age = promptValidated("Age (5-120): ", InputValidator::parseAge);
        if (age == null) {
            return;
        }

        try {
            Student created = service.addStudent(id, name, age);
            out.println("[OK] Added student " + created.getStudentId() + " (" + created.getName() + ").");
        } catch (DuplicateStudentException | ValidationException | StorageException ex) {
            out.println("[Error] " + ex.getMessage());
        }
    }

    private void handleRecordGrade() {
        out.println("\n--- Record Grade ---");
        String id = promptValidated("Student ID: ", InputValidator::normalizeAndValidateStudentId);
        if (id == null) {
            return;
        }

        if (service.findStudentById(id).isEmpty()) {
            out.println("[Error] No student found with ID: " + id);
            return;
        }

        String subject = promptValidatedWithDefault(
                "Subject [default: General]: ",
                GradeEntry.DEFAULT_SUBJECT,
                InputValidator::validateSubject);
        if (subject == null) {
            return;
        }

        Double score = promptValidated("Score (0-100): ", InputValidator::parseScore);
        if (score == null) {
            return;
        }

        LocalDate date = promptDateWithDefault("Date (YYYY-MM-DD) [default: today]: ", LocalDate.now());
        if (date == null) {
            return;
        }

        try {
            Student updated = service.addGrade(id, subject, score, date);
            out.printf(Locale.ROOT,
                    "[OK] Recorded %.2f in %s for %s. Updated average: %s (%s).%n",
                    score, subject, updated.getStudentId(), updated.formattedAverage(), updated.getLetterGrade());
        } catch (StudentNotFoundException | ValidationException | StorageException ex) {
            out.println("[Error] " + ex.getMessage());
        }
    }

    private void handleRecordAttendance() {
        out.println("\n--- Record Attendance ---");
        String id = promptValidated("Student ID: ", InputValidator::normalizeAndValidateStudentId);
        if (id == null) {
            return;
        }

        if (service.findStudentById(id).isEmpty()) {
            out.println("[Error] No student found with ID: " + id);
            return;
        }

        LocalDate date = promptDateWithDefault("Session Date (YYYY-MM-DD) [default: today]: ", LocalDate.now());
        if (date == null) {
            return;
        }

        AttendanceStatus status = promptValidated(
                "Status (PRESENT/P, LATE/L, ABSENT/A, EXCUSED/E): ",
                InputValidator::parseAttendanceStatus);
        if (status == null) {
            return;
        }

        String note = promptValidatedWithDefault("Note (optional): ", "", InputValidator::validateNote);
        if (note == null) {
            return;
        }

        try {
            Student updated = service.recordAttendance(id, date, status, note);
            AttendanceSummary summary = updated.getAttendanceSummary();
            out.printf(Locale.ROOT,
                    "[OK] Marked %s as %s on %s. Attendance rate: %s (%d/%d).%n",
                    updated.getStudentId(),
                    status.getDisplayLabel(),
                    date,
                    summary.formattedPercentage(),
                    summary.attendedCount(),
                    summary.countableSessions());
        } catch (StudentNotFoundException | ValidationException | StorageException ex) {
            out.println("[Error] " + ex.getMessage());
        }
    }

    private void handleViewStudentProfile() {
        out.println("\n--- Student Profile ---");
        String id = promptValidated("Student ID: ", InputValidator::normalizeAndValidateStudentId);
        if (id == null) {
            return;
        }

        try {
            Student student = service.getStudentById(id);
            printStudentProfile(student);
        } catch (StudentNotFoundException ex) {
            out.println("[Error] " + ex.getMessage());
        }
    }

    private void handleDisplayAllStudents() {
        out.println("\n--- All Students ---");
        List<Student> students = service.getAllStudents();
        if (students.isEmpty()) {
            out.println("No student records found.");
            return;
        }
        printStudentTable(students);
    }

    private void handleSearchStudents() {
        out.println("\n--- Search Students ---");
        String query = readLine("Enter Student ID or Name keyword: ");
        if (query == null || isCancel(query)) {
            out.println("Cancelled.");
            return;
        }

        List<Student> matches = service.searchStudents(query);
        if (matches.isEmpty()) {
            out.println("No students matched '" + query.trim() + "'.");
            return;
        }
        out.println("Found " + matches.size() + " matching student(s):");
        printStudentTable(matches);
    }

    private void handleClassSummary() {
        out.println("\n--- Class Summary & Analytics ---");
        ClassReport report = service.generateClassReport();
        if (report.totalStudents() == 0) {
            out.println("No students enrolled yet.");
            return;
        }

        out.println("Total Students:      " + report.totalStudents());
        out.println("Graded Students:     " + report.gradedStudents());
        out.println("Class Average Grade: " + (report.classAverageGrade().isPresent()
                ? String.format(Locale.ROOT, "%.2f", report.classAverageGrade().getAsDouble())
                : "N/A"));

        if (report.topStudent().isPresent()) {
            Student top = report.topStudent().get();
            out.printf(Locale.ROOT, "Top Performer:       %s (%s) - %s (%s)%n",
                    top.getName(), top.getStudentId(), top.formattedAverage(), top.getLetterGrade());
        } else {
            out.println("Top Performer:       N/A");
        }

        out.println("Avg Attendance Rate: " + (report.averageAttendancePercentage().isPresent()
                ? String.format(Locale.ROOT, "%.1f%%", report.averageAttendancePercentage().getAsDouble())
                : "N/A"));

        out.printf(Locale.ROOT, "Low Attendance (<%.0f%%): ", report.lowAttendanceThreshold());
        if (report.lowAttendanceStudents().isEmpty()) {
            out.println("None");
        } else {
            out.println();
            for (Student student : report.lowAttendanceStudents()) {
                AttendanceSummary summary = student.getAttendanceSummary();
                out.printf(Locale.ROOT, "  - %s (%s): %s (%d/%d attended, %d absent)%n",
                        student.getName(),
                        student.getStudentId(),
                        summary.formattedPercentage(),
                        summary.attendedCount(),
                        summary.countableSessions(),
                        summary.absentCount());
            }
        }
    }

    private void handleRemoveStudent() {
        out.println("\n--- Remove Student ---");
        String id = promptValidated("Student ID to remove: ", InputValidator::normalizeAndValidateStudentId);
        if (id == null) {
            return;
        }

        if (service.findStudentById(id).isEmpty()) {
            out.println("[Error] No student found with ID: " + id);
            return;
        }

        String confirm = readLine("Confirm removal of " + id + " (y/N): ");
        if (confirm == null || !confirm.trim().equalsIgnoreCase("y")) {
            out.println("Removal cancelled.");
            return;
        }

        try {
            Student removed = service.removeStudent(id);
            out.println("[OK] Removed student " + removed.getStudentId() + " (" + removed.getName() + ").");
        } catch (StudentNotFoundException | StorageException ex) {
            out.println("[Error] " + ex.getMessage());
        }
    }

    private void handleExit() {
        try {
            service.save();
            out.println("[OK] Data saved to " + service.describeStorage() + ". Goodbye.");
        } catch (StorageException ex) {
            out.println("[Error] Could not save before exit: " + ex.getMessage());
        }
    }

    private void printStudentTable(List<Student> students) {
        String divider = "+------------+----------------------+-----+--------+----------+-------+-------------+";
        out.println(divider);
        out.printf("| %-10s | %-20s | %-3s | %-6s | %-8s | %-5s | %-11s |%n",
                "ID", "Name", "Age", "Grades", "Average", "Grade", "Attendance");
        out.println(divider);

        for (Student student : students) {
            AttendanceSummary attendance = student.getAttendanceSummary();
            out.printf(Locale.ROOT, "| %-10s | %-20s | %3d | %6d | %8s | %-5s | %11s |%n",
                    truncate(student.getStudentId(), 10),
                    truncate(student.getName(), 20),
                    student.getAge(),
                    student.getGradeCount(),
                    student.formattedAverage(),
                    student.getLetterGrade(),
                    attendance.formattedPercentage());
        }
        out.println(divider);
    }

    private void printStudentProfile(Student student) {
        AttendanceSummary attendance = student.getAttendanceSummary();
        out.println("ID:         " + student.getStudentId());
        out.println("Name:       " + student.getName());
        out.println("Age:        " + student.getAge());
        out.println("Average:    " + student.formattedAverage() + " (" + student.getLetterGrade() + ")");
        out.printf(Locale.ROOT,
                "Attendance: %s (Present: %d, Late: %d, Absent: %d, Excused: %d)%n",
                attendance.formattedPercentage(),
                attendance.presentCount(),
                attendance.lateCount(),
                attendance.absentCount(),
                attendance.excusedCount());

        out.println("\nGrades (" + student.getGradeCount() + "):");
        if (student.getGrades().isEmpty()) {
            out.println("  No grades recorded yet.");
        } else {
            for (GradeEntry entry : student.getGrades()) {
                out.printf(Locale.ROOT, "  - %-22s %6.2f  (%s)%n",
                        entry.subject(), entry.score(), entry.recordedDate());
            }
        }

        List<AttendanceRecord> records = student.getAttendanceRecords();
        out.println("\nAttendance Log (" + records.size() + "):");
        if (records.isEmpty()) {
            out.println("  No attendance recorded yet.");
        } else {
            for (AttendanceRecord record : records) {
                if (record.note().isEmpty()) {
                    out.printf("  - %s  %s%n",
                            record.date(), record.status().getDisplayLabel());
                } else {
                    out.printf("  - %s  %-8s - %s%n",
                            record.date(), record.status().getDisplayLabel(), record.note());
                }
            }
        }
    }

    private <T> T promptValidated(String prompt, Function<String, T> parser) {
        while (true) {
            String raw = readLine(prompt);
            if (raw == null || isCancel(raw)) {
                out.println("Cancelled.");
                return null;
            }
            try {
                return parser.apply(raw);
            } catch (ValidationException ex) {
                out.println("[Error] " + ex.getMessage());
            }
        }
    }

    private <T> T promptValidatedWithDefault(String prompt, T defaultValue, Function<String, T> parser) {
        while (true) {
            String raw = readLine(prompt);
            if (raw == null || isCancel(raw)) {
                out.println("Cancelled.");
                return null;
            }
            if (raw.isBlank()) {
                return defaultValue;
            }
            try {
                return parser.apply(raw);
            } catch (ValidationException ex) {
                out.println("[Error] " + ex.getMessage());
            }
        }
    }

    private LocalDate promptDateWithDefault(String prompt, LocalDate defaultDate) {
        return promptValidatedWithDefault(prompt, defaultDate, InputValidator::parseDate);
    }

    private String readLine(String prompt) {
        out.print(prompt);
        out.flush();
        try {
            return reader.readLine();
        } catch (IOException ex) {
            out.println("\n[Error] Failed to read input: " + ex.getMessage());
            return null;
        }
    }

    private boolean isCancel(String raw) {
        return CANCEL_KEYWORD.equalsIgnoreCase(raw.trim());
    }

    private static String truncate(String value, int maxLength) {
        if (value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength - 3) + "...";
    }
}
