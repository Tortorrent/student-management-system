package com.sms.model;

import com.sms.exception.ValidationException;

import java.time.LocalDate;
import java.util.List;

import static com.sms.TestAssertions.assertDoubleEquals;
import static com.sms.TestAssertions.assertEquals;
import static com.sms.TestAssertions.assertFalse;
import static com.sms.TestAssertions.assertThrows;
import static com.sms.TestAssertions.assertTrue;

public class StudentModelTest {

    public void testValidStudentCreationAndNormalization() {
        Student student = new Student("  stu-1001 ", "  Elena Vance  ", 19);

        assertEquals("STU-1001", student.getStudentId(), "Student ID should normalize to uppercase");
        assertEquals("Elena Vance", student.getName(), "Student name should be trimmed");
        assertEquals(19, student.getAge(), "Student age should match");
        assertTrue(student.getAverageGrade().isEmpty(), "New student should have no average grade");
        assertEquals("N/A", student.getLetterGrade(), "Ungraded student should have N/A letter grade");
        assertEquals(0, student.getAttendanceSummary().totalSessions(), "New student should have zero attendance");
        assertTrue(student.getAttendanceSummary().attendancePercentage().isEmpty(),
                "Empty attendance percentage should be empty");
    }

    public void testStudentCreationRejectsInvalidInputs() {
        assertThrows(ValidationException.class, () -> new Student("", "Elena Vance", 19),
                "Blank ID must fail");
        assertThrows(ValidationException.class, () -> new Student("A1", "Elena Vance", 19),
                "ID shorter than 3 chars must fail");
        assertThrows(ValidationException.class, () -> new Student("STU 1001", "Elena Vance", 19),
                "ID with spaces must fail");
        assertThrows(ValidationException.class, () -> new Student("STU-1001", " ", 19),
                "Blank name must fail");
        assertThrows(ValidationException.class, () -> new Student("STU-1001", "12345", 19),
                "Numeric-only name must fail");
        assertThrows(ValidationException.class, () -> new Student("STU-1001", "Elena\nVance", 19),
                "Name with control characters must fail");
        assertThrows(ValidationException.class, () -> new Student("STU-1001", "Elena Vance", 4),
                "Age below minimum must fail");
        assertThrows(ValidationException.class, () -> new Student("STU-1001", "Elena Vance", 121),
                "Age above maximum must fail");
    }

    public void testGradeAdditionsAndAverageCalculation() {
        Student student = new Student("STU-1002", "Marcus Chen", 20);
        student.addGrade("Data Structures", 80.0, LocalDate.of(2026, 9, 10));
        student.addGrade("Algorithms", 90.0, LocalDate.of(2026, 9, 15));
        student.addGrade("Discrete Math", 100.0, LocalDate.of(2026, 9, 20));

        assertEquals(3, student.getGradeCount(), "Grade count should be 3");
        assertTrue(student.getAverageGrade().isPresent(), "Average should be present");
        assertDoubleEquals(90.0, student.getAverageGrade().getAsDouble(), 0.001, "Average should be 90.0");
        assertEquals("A", student.getLetterGrade(), "90.0 average should map to A");
    }

    public void testZeroGradeDistinctFromUngraded() {
        Student student = new Student("STU-1003", "Priya Patel", 21);
        assertTrue(student.getAverageGrade().isEmpty(), "Before grades, average must be empty");

        student.addGrade("Intro Quiz", 0.0, LocalDate.of(2026, 9, 10));
        assertTrue(student.getAverageGrade().isPresent(), "A 0.0 score must produce a present average");
        assertDoubleEquals(0.0, student.getAverageGrade().getAsDouble(), 0.001, "Average should be 0.0");
        assertEquals("F", student.getLetterGrade(), "0.0 average should map to F");
    }

    public void testGradeValidationRejectsInvalidScoresAndSubjects() {
        Student student = new Student("STU-1004", "Jordan Taylor", 18);

        assertThrows(ValidationException.class, () -> student.addGrade(-0.1), "Negative score must fail");
        assertThrows(ValidationException.class, () -> student.addGrade(100.1), "Score above 100 must fail");
        assertThrows(ValidationException.class, () -> student.addGrade(Double.NaN), "NaN score must fail");
        assertThrows(ValidationException.class, () -> student.addGrade(Double.POSITIVE_INFINITY),
                "Infinite score must fail");
        assertThrows(ValidationException.class, () -> student.addGrade("   ", 85.0),
                "Blank subject must fail");
        assertEquals(0, student.getGradeCount(), "Invalid grade attempts must not mutate student");
    }

    public void testAttendanceTrackingPercentageAndDateOverwrite() {
        Student student = new Student("STU-1005", "Noah Alvarez", 22);
        LocalDate d1 = LocalDate.of(2026, 9, 14);
        LocalDate d2 = LocalDate.of(2026, 9, 16);
        LocalDate d3 = LocalDate.of(2026, 9, 18);
        LocalDate d4 = LocalDate.of(2026, 9, 21);

        student.recordAttendance(d3, AttendanceStatus.ABSENT, "Missed lecture");
        student.recordAttendance(d1, AttendanceStatus.PRESENT, "On time");
        student.recordAttendance(d2, AttendanceStatus.LATE, "Traffic");
        student.recordAttendance(d4, AttendanceStatus.EXCUSED, "Clinic visit");

        AttendanceSummary summary = student.getAttendanceSummary();
        assertEquals(4, summary.totalSessions(), "Total sessions should be 4");
        assertEquals(1, summary.presentCount(), "Present count should be 1");
        assertEquals(1, summary.lateCount(), "Late count should be 1");
        assertEquals(1, summary.absentCount(), "Absent count should be 1");
        assertEquals(1, summary.excusedCount(), "Excused count should be 1");
        assertEquals(3, summary.countableSessions(), "Excused session should be excluded from denominator");
        assertTrue(summary.attendancePercentage().isPresent(), "Attendance percentage should be present");
        assertDoubleEquals(66.666, summary.attendancePercentage().getAsDouble(), 0.01,
                "2 attended out of 3 countable sessions should be 66.7%");

        // Re-recording the same date updates the status rather than creating duplicate entries
        student.recordAttendance(d3, AttendanceStatus.PRESENT, "Corrected roll call");
        AttendanceSummary updated = student.getAttendanceSummary();
        assertEquals(4, updated.totalSessions(), "Updating existing date should keep session count at 4");
        assertDoubleEquals(100.0, updated.attendancePercentage().getAsDouble(), 0.001,
                "3 attended out of 3 countable sessions should be 100%");

        // Records should be returned in chronological order
        List<AttendanceRecord> records = student.getAttendanceRecords();
        assertEquals(d1, records.get(0).date(), "First record should be earliest date");
        assertEquals(d4, records.get(3).date(), "Last record should be latest date");
    }

    public void testAllExcusedAttendanceReturnsEmptyPercentage() {
        Student student = new Student("STU-1006", "Maya Brooks", 20);
        student.recordAttendance(LocalDate.of(2026, 9, 14), AttendanceStatus.EXCUSED, "Approved leave");

        AttendanceSummary summary = student.getAttendanceSummary();
        assertEquals(1, summary.totalSessions(), "Total sessions should be 1");
        assertEquals(0, summary.countableSessions(), "Countable sessions should be 0");
        assertFalse(summary.attendancePercentage().isPresent(),
                "Percentage must be empty when all sessions are excused");
        assertEquals("N/A", summary.formattedPercentage(), "Formatted percentage should be N/A");
    }

    public void testCollectionsAreDefensivelyCopied() {
        Student student = new Student("STU-1007", "Liam Foster", 19);
        student.addGrade("Math", 88.0, LocalDate.of(2026, 9, 14));
        student.recordAttendance(LocalDate.of(2026, 9, 14), AttendanceStatus.PRESENT);

        assertThrows(UnsupportedOperationException.class,
                () -> student.getGrades().clear(),
                "getGrades() must return an unmodifiable list");
        assertThrows(UnsupportedOperationException.class,
                () -> student.getAttendanceRecords().clear(),
                "getAttendanceRecords() must return an unmodifiable list");
    }

    public void testAttendanceStatusParsingShortcuts() {
        assertEquals(AttendanceStatus.PRESENT, AttendanceStatus.fromInput("p"), "p -> PRESENT");
        assertEquals(AttendanceStatus.LATE, AttendanceStatus.fromInput("LATE"), "LATE -> LATE");
        assertEquals(AttendanceStatus.ABSENT, AttendanceStatus.fromInput(" a "), "a -> ABSENT");
        assertEquals(AttendanceStatus.EXCUSED, AttendanceStatus.fromInput("Excused"), "Excused -> EXCUSED");
        assertThrows(ValidationException.class, () -> AttendanceStatus.fromInput("UNKNOWN"),
                "Invalid status must fail");
    }
}
