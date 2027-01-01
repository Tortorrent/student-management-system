package com.sms.model;

import com.sms.util.InputValidator;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.TreeMap;

/**
 * Core domain entity representing a student, their recorded grades, and their attendance history.
 */
public class Student {

    private final String studentId;
    private String name;
    private int age;
    private final List<GradeEntry> grades;
    private final Map<LocalDate, AttendanceRecord> attendanceByDate;

    public Student(String studentId, String name, int age) {
        this.studentId = InputValidator.normalizeAndValidateStudentId(studentId);
        this.name = InputValidator.validateName(name);
        this.age = InputValidator.validateAge(age);
        this.grades = new ArrayList<>();
        this.attendanceByDate = new TreeMap<>();
    }

    public String getStudentId() {
        return studentId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = InputValidator.validateName(name);
    }

    public int getAge() {
        return age;
    }

    public void setAge(int age) {
        this.age = InputValidator.validateAge(age);
    }

    public void addGrade(double score) {
        addGrade(GradeEntry.DEFAULT_SUBJECT, score, LocalDate.now());
    }

    public void addGrade(String subject, double score) {
        addGrade(subject, score, LocalDate.now());
    }

    public void addGrade(String subject, double score, LocalDate recordedDate) {
        grades.add(new GradeEntry(subject, score, recordedDate));
    }

    public List<GradeEntry> getGrades() {
        return Collections.unmodifiableList(new ArrayList<>(grades));
    }

    public int getGradeCount() {
        return grades.size();
    }

    /**
     * Computes the arithmetic mean of all recorded grades, or empty if no grades exist.
     */
    public OptionalDouble getAverageGrade() {
        if (grades.isEmpty()) {
            return OptionalDouble.empty();
        }
        double total = 0.0;
        for (GradeEntry entry : grades) {
            total += entry.score();
        }
        return OptionalDouble.of(total / grades.size());
    }

    /**
     * Maps the current average grade to a standard letter scale (A-F), or N/A if ungraded.
     */
    public String getLetterGrade() {
        OptionalDouble average = getAverageGrade();
        if (average.isEmpty()) {
            return "N/A";
        }
        double score = average.getAsDouble();
        if (score >= 90.0) {
            return "A";
        }
        if (score >= 80.0) {
            return "B";
        }
        if (score >= 70.0) {
            return "C";
        }
        if (score >= 60.0) {
            return "D";
        }
        return "F";
    }

    public void recordAttendance(LocalDate date, AttendanceStatus status) {
        recordAttendance(date, status, "");
    }

    /**
     * Records or updates attendance for the specified date.
     * Recording again for the same date replaces the prior entry rather than creating duplicates.
     */
    public void recordAttendance(LocalDate date, AttendanceStatus status, String note) {
        AttendanceRecord record = new AttendanceRecord(date, status, note);
        attendanceByDate.put(record.date(), record);
    }

    public Optional<AttendanceRecord> getAttendanceOn(LocalDate date) {
        if (date == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(attendanceByDate.get(date));
    }

    public List<AttendanceRecord> getAttendanceRecords() {
        return Collections.unmodifiableList(new ArrayList<>(attendanceByDate.values()));
    }

    public AttendanceSummary getAttendanceSummary() {
        if (attendanceByDate.isEmpty()) {
            return AttendanceSummary.empty();
        }

        int present = 0;
        int late = 0;
        int absent = 0;
        int excused = 0;

        for (AttendanceRecord record : attendanceByDate.values()) {
            switch (record.status()) {
                case PRESENT -> present++;
                case LATE -> late++;
                case ABSENT -> absent++;
                case EXCUSED -> excused++;
            }
        }

        int total = attendanceByDate.size();
        int countable = total - excused;
        OptionalDouble percentage = countable == 0
                ? OptionalDouble.empty()
                : OptionalDouble.of(((double) (present + late) / countable) * 100.0);

        return new AttendanceSummary(total, present, late, absent, excused, percentage);
    }

    public String formattedAverage() {
        OptionalDouble average = getAverageGrade();
        return average.isPresent() ? String.format("%.2f", average.getAsDouble()) : "N/A";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Student other)) {
            return false;
        }
        return studentId.equals(other.studentId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(studentId);
    }

    @Override
    public String toString() {
        AttendanceSummary attendance = getAttendanceSummary();
        return String.format(
                "ID: %s | Name: %s | Age: %d | Avg Grade: %s (%s) | Attendance: %s (%d/%d)",
                studentId,
                name,
                age,
                formattedAverage(),
                getLetterGrade(),
                attendance.formattedPercentage(),
                attendance.attendedCount(),
                attendance.countableSessions());
    }
}
