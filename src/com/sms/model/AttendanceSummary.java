package com.sms.model;

import java.util.OptionalDouble;

/**
 * Immutable aggregate summary of a student's attendance records.
 *
 * <p>Attendance percentage is computed as {@code (present + late) / (total - excused) * 100.0}.
 * Excused sessions are tracked in the total count but excluded from the denominator so approved
 * absences do not penalize a student's rate. When no countable sessions exist, the percentage is empty.
 */
public record AttendanceSummary(
        int totalSessions,
        int presentCount,
        int lateCount,
        int absentCount,
        int excusedCount,
        OptionalDouble attendancePercentage
) {

    public static AttendanceSummary empty() {
        return new AttendanceSummary(0, 0, 0, 0, 0, OptionalDouble.empty());
    }

    public int attendedCount() {
        return presentCount + lateCount;
    }

    public int countableSessions() {
        return totalSessions - excusedCount;
    }

    public String formattedPercentage() {
        return attendancePercentage.isPresent()
                ? String.format("%.1f%%", attendancePercentage.getAsDouble())
                : "N/A";
    }
}
