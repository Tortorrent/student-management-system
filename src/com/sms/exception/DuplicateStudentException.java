package com.sms.exception;

/**
 * Thrown when attempting to register a student with an ID that already exists.
 */
public class DuplicateStudentException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final String studentId;

    public DuplicateStudentException(String studentId) {
        super("A student with ID '" + studentId + "' already exists.");
        this.studentId = studentId;
    }

    public String getStudentId() {
        return studentId;
    }
}
