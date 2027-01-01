package com.sms.model;

import com.sms.exception.ValidationException;
import com.sms.util.InputValidator;

import java.time.LocalDate;

/**
 * Immutable attendance entry for a single date.
 */
public record AttendanceRecord(LocalDate date, AttendanceStatus status, String note) {

    public AttendanceRecord {
        InputValidator.validateDate(date);
        if (status == null) {
            throw new ValidationException("Attendance status cannot be null.");
        }
        note = InputValidator.validateNote(note);
    }

    public AttendanceRecord(LocalDate date, AttendanceStatus status) {
        this(date, status, "");
    }
}
