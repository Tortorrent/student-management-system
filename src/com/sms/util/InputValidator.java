package com.sms.util;

import com.sms.exception.ValidationException;
import com.sms.model.AttendanceStatus;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Centralized validation and parsing helpers for domain models and CLI input.
 */
public final class InputValidator {

    public static final int MIN_AGE = 5;
    public static final int MAX_AGE = 120;
    public static final double MIN_GRADE = 0.0;
    public static final double MAX_GRADE = 100.0;
    public static final int MIN_NAME_LENGTH = 2;
    public static final int MAX_NAME_LENGTH = 80;
    public static final int MAX_SUBJECT_LENGTH = 60;
    public static final int MAX_NOTE_LENGTH = 120;

    private static final Pattern STUDENT_ID_PATTERN = Pattern.compile("^[A-Z0-9][A-Z0-9_-]{2,19}$");
    private static final DateTimeFormatter STRICT_ISO_DATE =
            DateTimeFormatter.ofPattern("uuuu-MM-dd").withResolverStyle(ResolverStyle.STRICT);

    private InputValidator() {
    }

    public static String normalizeAndValidateStudentId(String rawId) {
        if (rawId == null || rawId.isBlank()) {
            throw new ValidationException("Student ID cannot be blank.");
        }
        String normalized = rawId.trim().toUpperCase(Locale.ROOT);
        if (!STUDENT_ID_PATTERN.matcher(normalized).matches()) {
            throw new ValidationException(
                    "Student ID must be 3-20 characters using letters, digits, hyphens, or underscores (for example, STU-1001).");
        }
        return normalized;
    }

    public static String validateName(String rawName) {
        if (rawName == null || rawName.isBlank()) {
            throw new ValidationException("Student name cannot be blank.");
        }
        String trimmed = rawName.trim();
        rejectControlCharacters(trimmed, "Student name");
        if (trimmed.length() < MIN_NAME_LENGTH || trimmed.length() > MAX_NAME_LENGTH) {
            throw new ValidationException(
                    "Student name must be between " + MIN_NAME_LENGTH + " and " + MAX_NAME_LENGTH + " characters.");
        }
        boolean hasLetter = trimmed.chars().anyMatch(Character::isLetter);
        if (!hasLetter) {
            throw new ValidationException("Student name must contain at least one letter.");
        }
        return trimmed;
    }

    public static int validateAge(int age) {
        if (age < MIN_AGE || age > MAX_AGE) {
            throw new ValidationException(
                    "Student age must be between " + MIN_AGE + " and " + MAX_AGE + ".");
        }
        return age;
    }

    public static int parseAge(String rawAge) {
        if (rawAge == null || rawAge.isBlank()) {
            throw new ValidationException("Age cannot be blank.");
        }
        try {
            int parsed = Integer.parseInt(rawAge.trim());
            return validateAge(parsed);
        } catch (NumberFormatException ex) {
            throw new ValidationException("Age must be a whole number between " + MIN_AGE + " and " + MAX_AGE + ".");
        }
    }

    public static double validateScore(double score) {
        if (Double.isNaN(score) || Double.isInfinite(score)) {
            throw new ValidationException("Grade score must be a valid finite number.");
        }
        if (score < MIN_GRADE || score > MAX_GRADE) {
            throw new ValidationException(
                    "Grade score must be between " + (int) MIN_GRADE + " and " + (int) MAX_GRADE + ".");
        }
        return score;
    }

    public static double parseScore(String rawScore) {
        if (rawScore == null || rawScore.isBlank()) {
            throw new ValidationException("Grade score cannot be blank.");
        }
        try {
            double parsed = Double.parseDouble(rawScore.trim());
            return validateScore(parsed);
        } catch (NumberFormatException ex) {
            throw new ValidationException("Grade score must be a number between 0 and 100.");
        }
    }

    public static String validateSubject(String rawSubject) {
        if (rawSubject == null || rawSubject.isBlank()) {
            throw new ValidationException("Subject name cannot be blank.");
        }
        String trimmed = rawSubject.trim();
        rejectControlCharacters(trimmed, "Subject name");
        if (trimmed.length() > MAX_SUBJECT_LENGTH) {
            throw new ValidationException(
                    "Subject name cannot exceed " + MAX_SUBJECT_LENGTH + " characters.");
        }
        return trimmed;
    }

    public static LocalDate validateDate(LocalDate date) {
        if (date == null) {
            throw new ValidationException("Date cannot be null.");
        }
        return date;
    }

    public static LocalDate parseDate(String rawDate) {
        if (rawDate == null || rawDate.isBlank()) {
            throw new ValidationException("Date cannot be blank. Expected format: YYYY-MM-DD.");
        }
        try {
            return LocalDate.parse(rawDate.trim(), STRICT_ISO_DATE);
        } catch (DateTimeParseException ex) {
            throw new ValidationException("Invalid date '" + rawDate.trim() + "'. Use YYYY-MM-DD (for example, 2026-09-14).");
        }
    }

    public static AttendanceStatus parseAttendanceStatus(String rawStatus) {
        return AttendanceStatus.fromInput(rawStatus);
    }

    public static String validateNote(String rawNote) {
        if (rawNote == null || rawNote.isBlank()) {
            return "";
        }
        String trimmed = rawNote.trim();
        rejectControlCharacters(trimmed, "Note");
        if (trimmed.length() > MAX_NOTE_LENGTH) {
            throw new ValidationException("Note cannot exceed " + MAX_NOTE_LENGTH + " characters.");
        }
        return trimmed;
    }

    private static void rejectControlCharacters(String value, String fieldName) {
        for (int i = 0; i < value.length(); i++) {
            if (Character.isISOControl(value.charAt(i))) {
                throw new ValidationException(fieldName + " cannot contain control characters or line breaks.");
            }
        }
    }
}
