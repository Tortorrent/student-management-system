package com.sms.model;

import com.sms.exception.ValidationException;

import java.util.Locale;

/**
 * Possible attendance statuses for a student on a given session date.
 */
public enum AttendanceStatus {
    PRESENT("Present", true, true),
    LATE("Late", true, true),
    ABSENT("Absent", false, true),
    EXCUSED("Excused", false, false);

    private final String displayLabel;
    private final boolean countsAsAttended;
    private final boolean countsTowardRate;

    AttendanceStatus(String displayLabel, boolean countsAsAttended, boolean countsTowardRate) {
        this.displayLabel = displayLabel;
        this.countsAsAttended = countsAsAttended;
        this.countsTowardRate = countsTowardRate;
    }

    public String getDisplayLabel() {
        return displayLabel;
    }

    public boolean countsAsAttended() {
        return countsAsAttended;
    }

    public boolean countsTowardRate() {
        return countsTowardRate;
    }

    /**
     * Parses full status names (PRESENT, LATE, ABSENT, EXCUSED) or single-letter shortcuts (P, L, A, E).
     */
    public static AttendanceStatus fromInput(String rawInput) {
        if (rawInput == null || rawInput.isBlank()) {
            throw new ValidationException("Attendance status cannot be blank. Use PRESENT (P), LATE (L), ABSENT (A), or EXCUSED (E).");
        }
        String normalized = rawInput.trim().toUpperCase(Locale.ROOT);
        return switch (normalized) {
            case "P", "PRESENT" -> PRESENT;
            case "L", "LATE" -> LATE;
            case "A", "ABSENT" -> ABSENT;
            case "E", "EXCUSED" -> EXCUSED;
            default -> throw new ValidationException(
                    "Unknown attendance status '" + rawInput.trim() + "'. Use PRESENT (P), LATE (L), ABSENT (A), or EXCUSED (E).");
        };
    }
}
