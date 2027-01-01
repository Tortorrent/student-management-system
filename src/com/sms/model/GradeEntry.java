package com.sms.model;

import com.sms.util.InputValidator;

import java.time.LocalDate;

/**
 * Immutable grade entry pairing a subject, numeric score (0-100), and date recorded.
 */
public record GradeEntry(String subject, double score, LocalDate recordedDate) {

    public static final String DEFAULT_SUBJECT = "General";

    public GradeEntry {
        subject = InputValidator.validateSubject(subject);
        score = InputValidator.validateScore(score);
        recordedDate = InputValidator.validateDate(recordedDate);
    }

    public GradeEntry(String subject, double score) {
        this(subject, score, LocalDate.now());
    }

    public GradeEntry(double score) {
        this(DEFAULT_SUBJECT, score, LocalDate.now());
    }
}
