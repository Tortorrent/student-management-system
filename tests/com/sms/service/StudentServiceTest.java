package com.sms.service;

import com.sms.exception.DuplicateStudentException;
import com.sms.exception.StudentNotFoundException;
import com.sms.exception.ValidationException;
import com.sms.model.AttendanceStatus;
import com.sms.model.ClassReport;
import com.sms.model.Student;
import com.sms.repository.InMemoryStudentRepository;

import java.time.LocalDate;
import java.util.List;

import static com.sms.TestAssertions.assertDoubleEquals;
import static com.sms.TestAssertions.assertEquals;
import static com.sms.TestAssertions.assertFalse;
import static com.sms.TestAssertions.assertThrows;
import static com.sms.TestAssertions.assertTrue;

public class StudentServiceTest {

    public void testAddFindUpdateAndRemoveStudent() {
        StudentService service = new StudentService(new InMemoryStudentRepository());
        Student added = service.addStudent("stu-2001", "Elena Vance", 19);

        assertEquals("STU-2001", added.getStudentId(), "Added student ID should be normalized");
        assertEquals(1, service.getStudentCount(), "Roster size should be 1");

        Student fetched = service.getStudentById("stu-2001");
        assertEquals("Elena Vance", fetched.getName(), "Lookup should be case-insensitive");

        service.updateStudent("STU-2001", "Elena K. Vance", 20);
        assertEquals("Elena K. Vance", service.getStudentById("STU-2001").getName(), "Name should update");
        assertEquals(20, service.getStudentById("STU-2001").getAge(), "Age should update");

        service.removeStudent("STU-2001");
        assertEquals(0, service.getStudentCount(), "Roster should be empty after removal");
        assertTrue(service.findStudentById("STU-2001").isEmpty(), "Removed student should not be found");
    }

    public void testDuplicateStudentIdIsRejected() {
        StudentService service = new StudentService(new InMemoryStudentRepository());
        service.addStudent("STU-2001", "Elena Vance", 19);

        assertThrows(DuplicateStudentException.class,
                () -> service.addStudent("stu-2001", "Another Student", 21),
                "Duplicate ID with different case must throw DuplicateStudentException");
    }

    public void testMissingStudentIdThrowsNotFound() {
        StudentService service = new StudentService(new InMemoryStudentRepository());

        assertThrows(StudentNotFoundException.class,
                () -> service.getStudentById("STU-9999"),
                "Lookup of missing ID must throw");
        assertThrows(StudentNotFoundException.class,
                () -> service.addGrade("STU-9999", "Math", 90.0, LocalDate.of(2026, 9, 14)),
                "Adding grade to missing ID must throw");
        assertThrows(StudentNotFoundException.class,
                () -> service.recordAttendance("STU-9999", LocalDate.of(2026, 9, 14), AttendanceStatus.PRESENT, ""),
                "Recording attendance for missing ID must throw");
        assertThrows(StudentNotFoundException.class,
                () -> service.removeStudent("STU-9999"),
                "Removing missing ID must throw");
    }

    public void testSearchByIdAndName() {
        StudentService service = new StudentService(new InMemoryStudentRepository());
        service.addStudent("STU-1001", "Elena Vance", 19);
        service.addStudent("STU-1002", "Marcus Chen", 20);
        service.addStudent("STU-1003", "Priya Patel", 21);

        List<Student> byName = service.searchStudents("chen");
        assertEquals(1, byName.size(), "Search by last name should return 1 match");
        assertEquals("STU-1002", byName.get(0).getStudentId(), "Matched student should be STU-1002");

        List<Student> byId = service.searchStudents("1003");
        assertEquals(1, byId.size(), "Search by partial ID should return 1 match");
        assertEquals("Priya Patel", byId.get(0).getName(), "Matched student should be Priya Patel");

        List<Student> noMatch = service.searchStudents("nonexistent");
        assertTrue(noMatch.isEmpty(), "Unknown keyword should return empty list");
    }

    public void testClassReportOnEmptyAndPopulatedRoster() {
        StudentService service = new StudentService(new InMemoryStudentRepository());

        ClassReport emptyReport = service.generateClassReport();
        assertEquals(0, emptyReport.totalStudents(), "Empty roster total should be 0");
        assertFalse(emptyReport.classAverageGrade().isPresent(), "Empty roster has no class average");
        assertFalse(emptyReport.topStudent().isPresent(), "Empty roster has no top student");
        assertFalse(emptyReport.averageAttendancePercentage().isPresent(), "Empty roster has no attendance rate");

        service.addStudent("STU-1001", "Elena Vance", 19);
        service.addStudent("STU-1002", "Marcus Chen", 20);
        service.addStudent("STU-1003", "Jordan Taylor", 18);

        service.addGrade("STU-1001", "Java", 90.0, LocalDate.of(2026, 9, 14));
        service.addGrade("STU-1002", "Java", 80.0, LocalDate.of(2026, 9, 14));
        // STU-1003 intentionally ungraded

        service.recordAttendance("STU-1001", LocalDate.of(2026, 9, 14), AttendanceStatus.PRESENT, "");
        service.recordAttendance("STU-1001", LocalDate.of(2026, 9, 16), AttendanceStatus.PRESENT, "");

        service.recordAttendance("STU-1002", LocalDate.of(2026, 9, 14), AttendanceStatus.ABSENT, "");
        service.recordAttendance("STU-1002", LocalDate.of(2026, 9, 16), AttendanceStatus.PRESENT, "");

        ClassReport report = service.generateClassReport(75.0);
        assertEquals(3, report.totalStudents(), "Total students should be 3");
        assertEquals(2, report.gradedStudents(), "Graded students should be 2");
        assertDoubleEquals(85.0, report.classAverageGrade().getAsDouble(), 0.001, "Class average should be 85.0");
        assertEquals("STU-1001", report.topStudent().orElseThrow().getStudentId(), "Top student should be STU-1001");
        assertDoubleEquals(75.0, report.averageAttendancePercentage().getAsDouble(), 0.001,
                "Average attendance of 100% and 50% should be 75.0%");
        assertEquals(1, report.lowAttendanceStudents().size(), "One student should fall below 75%");
        assertEquals("STU-1002", report.lowAttendanceStudents().get(0).getStudentId(),
                "STU-1002 should be flagged for low attendance");

        assertThrows(ValidationException.class, () -> service.generateClassReport(-5.0),
                "Negative threshold must fail");
    }

    public void testSeedSampleDataOnlyWhenEmpty() {
        StudentService service = new StudentService(new InMemoryStudentRepository());
        int firstSeed = service.seedSampleDataIfEmpty();
        assertEquals(5, firstSeed, "Should seed 5 sample students when empty");
        assertEquals(5, service.getStudentCount(), "Roster should contain 5 students");

        int secondSeed = service.seedSampleDataIfEmpty();
        assertEquals(0, secondSeed, "Should not seed again when roster already has data");
    }
}
