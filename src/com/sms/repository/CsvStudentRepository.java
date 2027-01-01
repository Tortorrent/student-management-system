package com.sms.repository;

import com.sms.exception.StorageException;
import com.sms.exception.ValidationException;
import com.sms.model.AttendanceRecord;
import com.sms.model.AttendanceStatus;
import com.sms.model.GradeEntry;
import com.sms.model.Student;
import com.sms.util.InputValidator;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Zero-dependency RFC-4180 CSV repository storing students, grades, and attendance records
 * in a single human-readable file.
 *
 * <p>Schema: {@code record_type,student_id,field_1,field_2,field_3}
 * <ul>
 *   <li>{@code STUDENT,STU-1001,Elena Vance,19,}</li>
 *   <li>{@code GRADE,STU-1001,Data Structures,88.5,2026-09-14}</li>
 *   <li>{@code ATTENDANCE,STU-1001,2026-09-14,PRESENT,On time}</li>
 * </ul>
 */
public class CsvStudentRepository implements StudentRepository {

    private static final String HEADER = "record_type,student_id,field_1,field_2,field_3";
    private static final int EXPECTED_COLUMNS = 5;

    private final Path filePath;

    public CsvStudentRepository(Path filePath) {
        if (filePath == null) {
            throw new IllegalArgumentException("CSV file path cannot be null.");
        }
        this.filePath = filePath;
    }

    public Path getFilePath() {
        return filePath;
    }

    @Override
    public List<Student> loadAll() {
        if (!Files.exists(filePath)) {
            return new ArrayList<>();
        }

        Map<String, Student> studentsById = new LinkedHashMap<>();

        try (BufferedReader reader = Files.newBufferedReader(filePath, StandardCharsets.UTF_8)) {
            String line;
            int lineNumber = 0;
            boolean headerChecked = false;

            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (line.isBlank()) {
                    continue;
                }

                List<String> fields = parseCsvLine(line, lineNumber);
                if (!headerChecked) {
                    headerChecked = true;
                    if (isHeaderRow(fields)) {
                        continue;
                    }
                }

                if (fields.size() != EXPECTED_COLUMNS) {
                    throw new StorageException(
                            "Malformed CSV at line " + lineNumber + ": expected " + EXPECTED_COLUMNS
                                    + " columns, found " + fields.size() + ".");
                }

                applyRecord(fields, studentsById, lineNumber);
            }
        } catch (IOException ex) {
            throw new StorageException("Failed to read student data from " + filePath + ": " + ex.getMessage(), ex);
        }

        return new ArrayList<>(studentsById.values());
    }

    @Override
    public void saveAll(List<Student> students) {
        Path parent = filePath.toAbsolutePath().getParent();
        try {
            if (parent != null) {
                Files.createDirectories(parent);
            }

            Path tempFile = Files.createTempFile(parent, "sms-", ".csv.tmp");
            try (BufferedWriter writer = Files.newBufferedWriter(tempFile, StandardCharsets.UTF_8)) {
                writer.write(HEADER);
                writer.newLine();

                for (Student student : students) {
                    writeRow(writer, "STUDENT", student.getStudentId(), student.getName(),
                            String.valueOf(student.getAge()), "");

                    for (GradeEntry grade : student.getGrades()) {
                        writeRow(writer, "GRADE", student.getStudentId(), grade.subject(),
                                String.format(Locale.ROOT, "%.2f", grade.score()),
                                grade.recordedDate().toString());
                    }

                    for (AttendanceRecord record : student.getAttendanceRecords()) {
                        writeRow(writer, "ATTENDANCE", student.getStudentId(), record.date().toString(),
                                record.status().name(), record.note());
                    }
                }
            }

            try {
                Files.move(tempFile, filePath,
                        StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(tempFile, filePath, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException ex) {
            throw new StorageException("Failed to save student data to " + filePath + ": " + ex.getMessage(), ex);
        }
    }

    @Override
    public String describeTarget() {
        return "CSV file (" + filePath + ")";
    }

    private void applyRecord(List<String> fields, Map<String, Student> studentsById, int lineNumber) {
        String recordType = fields.get(0).trim().toUpperCase(Locale.ROOT);
        String rawId = fields.get(1);

        try {
            String studentId = InputValidator.normalizeAndValidateStudentId(rawId);
            switch (recordType) {
                case "STUDENT" -> {
                    if (studentsById.containsKey(studentId)) {
                        throw new StorageException(
                                "Duplicate STUDENT record for ID '" + studentId + "' at line " + lineNumber + ".");
                    }
                    String name = fields.get(2);
                    int age = InputValidator.parseAge(fields.get(3));
                    studentsById.put(studentId, new Student(studentId, name, age));
                }
                case "GRADE" -> {
                    Student student = requireStudent(studentsById, studentId, lineNumber, "GRADE");
                    String subject = fields.get(2);
                    double score = InputValidator.parseScore(fields.get(3));
                    LocalDate recordedDate = InputValidator.parseDate(fields.get(4));
                    student.addGrade(subject, score, recordedDate);
                }
                case "ATTENDANCE" -> {
                    Student student = requireStudent(studentsById, studentId, lineNumber, "ATTENDANCE");
                    LocalDate date = InputValidator.parseDate(fields.get(2));
                    AttendanceStatus status = InputValidator.parseAttendanceStatus(fields.get(3));
                    String note = fields.get(4);
                    student.recordAttendance(date, status, note);
                }
                default -> throw new StorageException(
                        "Unknown record type '" + fields.get(0) + "' at line " + lineNumber + ".");
            }
        } catch (ValidationException ex) {
            throw new StorageException("Invalid data at line " + lineNumber + ": " + ex.getMessage(), ex);
        }
    }

    private Student requireStudent(Map<String, Student> studentsById, String studentId, int lineNumber, String type) {
        Student student = studentsById.get(studentId);
        if (student == null) {
            throw new StorageException(
                    type + " record at line " + lineNumber + " references unknown student ID '" + studentId + "'.");
        }
        return student;
    }

    private boolean isHeaderRow(List<String> fields) {
        return !fields.isEmpty() && "record_type".equalsIgnoreCase(fields.get(0).trim());
    }

    private void writeRow(BufferedWriter writer, String... columns) throws IOException {
        for (int i = 0; i < columns.length; i++) {
            if (i > 0) {
                writer.write(',');
            }
            writer.write(escapeCsvField(columns[i]));
        }
        writer.newLine();
    }

    static String escapeCsvField(String value) {
        String safe = value == null ? "" : value;
        boolean needsQuotes = safe.indexOf(',') >= 0
                || safe.indexOf('"') >= 0
                || safe.indexOf('\n') >= 0
                || safe.indexOf('\r') >= 0;
        if (!needsQuotes) {
            return safe;
        }
        return "\"" + safe.replace("\"", "\"\"") + "\"";
    }

    static List<String> parseCsvLine(String line, int lineNumber) {
        List<String> result = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (inQuotes) {
                if (ch == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        current.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    current.append(ch);
                }
            } else {
                if (ch == ',') {
                    result.add(current.toString());
                    current.setLength(0);
                } else if (ch == '"' && current.isEmpty()) {
                    inQuotes = true;
                } else {
                    current.append(ch);
                }
            }
        }

        if (inQuotes) {
            throw new StorageException("Unclosed quoted field at line " + lineNumber + ".");
        }

        result.add(current.toString());
        return result;
    }
}
