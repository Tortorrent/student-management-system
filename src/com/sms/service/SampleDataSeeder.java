package com.sms.service;

import com.sms.model.AttendanceStatus;
import com.sms.model.Student;

import java.time.LocalDate;
import java.util.List;

/**
 * Generates clean, synthetic sample student records for demonstrations and first-run initialization.
 */
public final class SampleDataSeeder {

    private SampleDataSeeder() {
    }

    public static List<Student> createSampleStudents() {
        Student s1 = new Student("STU-1001", "Elena Vance", 19);
        s1.addGrade("Data Structures", 88.5, LocalDate.of(2026, 9, 14));
        s1.addGrade("Discrete Math", 92.0, LocalDate.of(2026, 9, 21));
        s1.recordAttendance(LocalDate.of(2026, 9, 14), AttendanceStatus.PRESENT, "On time");
        s1.recordAttendance(LocalDate.of(2026, 9, 16), AttendanceStatus.PRESENT, "");
        s1.recordAttendance(LocalDate.of(2026, 9, 18), AttendanceStatus.LATE, "Bus delay");
        s1.recordAttendance(LocalDate.of(2026, 9, 21), AttendanceStatus.PRESENT, "");

        Student s2 = new Student("STU-1002", "Marcus Chen", 20);
        s2.addGrade("Data Structures", 78.0, LocalDate.of(2026, 9, 14));
        s2.addGrade("Software Engineering", 84.5, LocalDate.of(2026, 9, 21));
        s2.recordAttendance(LocalDate.of(2026, 9, 14), AttendanceStatus.PRESENT, "");
        s2.recordAttendance(LocalDate.of(2026, 9, 16), AttendanceStatus.ABSENT, "Unreported");
        s2.recordAttendance(LocalDate.of(2026, 9, 18), AttendanceStatus.EXCUSED, "Medical appointment");
        s2.recordAttendance(LocalDate.of(2026, 9, 21), AttendanceStatus.PRESENT, "");

        Student s3 = new Student("STU-1003", "Priya Patel", 21);
        s3.addGrade("Algorithms", 95.0, LocalDate.of(2026, 9, 14));
        s3.addGrade("Database Systems", 91.5, LocalDate.of(2026, 9, 21));
        s3.recordAttendance(LocalDate.of(2026, 9, 14), AttendanceStatus.PRESENT, "");
        s3.recordAttendance(LocalDate.of(2026, 9, 16), AttendanceStatus.PRESENT, "");
        s3.recordAttendance(LocalDate.of(2026, 9, 18), AttendanceStatus.PRESENT, "");
        s3.recordAttendance(LocalDate.of(2026, 9, 21), AttendanceStatus.PRESENT, "");

        Student s4 = new Student("STU-1004", "Jordan Taylor", 18);
        s4.addGrade("Intro to Java", 71.0, LocalDate.of(2026, 9, 14));
        s4.addGrade("Discrete Math", 76.5, LocalDate.of(2026, 9, 21));
        s4.recordAttendance(LocalDate.of(2026, 9, 14), AttendanceStatus.ABSENT, "");
        s4.recordAttendance(LocalDate.of(2026, 9, 16), AttendanceStatus.ABSENT, "");
        s4.recordAttendance(LocalDate.of(2026, 9, 18), AttendanceStatus.PRESENT, "");
        s4.recordAttendance(LocalDate.of(2026, 9, 21), AttendanceStatus.LATE, "Arrived 10m late");

        Student s5 = new Student("STU-1005", "Noah Alvarez", 22);
        s5.addGrade("Operating Systems", 89.0, LocalDate.of(2026, 9, 14));
        s5.addGrade("Computer Networks", 85.0, LocalDate.of(2026, 9, 21));
        s5.recordAttendance(LocalDate.of(2026, 9, 14), AttendanceStatus.PRESENT, "");
        s5.recordAttendance(LocalDate.of(2026, 9, 16), AttendanceStatus.PRESENT, "");
        s5.recordAttendance(LocalDate.of(2026, 9, 18), AttendanceStatus.PRESENT, "");
        s5.recordAttendance(LocalDate.of(2026, 9, 21), AttendanceStatus.ABSENT, "");

        return List.of(s1, s2, s3, s4, s5);
    }
}
