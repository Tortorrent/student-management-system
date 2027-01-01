package com.sms.exception;

/**
 * Thrown when a requested student record cannot be found.
 */
public class StudentNotFoundException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final String studentId;

    public StudentNotFoundException(String studentId) {
        super("No student found with ID: " + studentId);
        this.studentId = studentId;
    }

    public String getStudentId() {
        return studentId;
    }
}
