package com.sms.model;

import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;

/**
 * Aggregate metrics across the full student roster.
 */
public record ClassReport(
        int totalStudents,
        int gradedStudents,
        OptionalDouble classAverageGrade,
        Optional<Student> topStudent,
        OptionalDouble averageAttendancePercentage,
        double lowAttendanceThreshold,
        List<Student> lowAttendanceStudents
) {
    public ClassReport {
        lowAttendanceStudents = List.copyOf(lowAttendanceStudents);
    }
}
