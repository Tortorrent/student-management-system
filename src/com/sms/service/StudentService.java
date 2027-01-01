package com.sms.service;

import com.sms.exception.DuplicateStudentException;
import com.sms.exception.StudentNotFoundException;
import com.sms.exception.ValidationException;
import com.sms.model.AttendanceStatus;
import com.sms.model.AttendanceSummary;
import com.sms.model.ClassReport;
import com.sms.model.Student;
import com.sms.repository.StudentRepository;
import com.sms.util.InputValidator;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;

/**
 * Application service coordinating student lifecycle operations, grade and attendance recording,
 * roster analytics, and persistence through a {@link StudentRepository}.
 */
public class StudentService {

    public static final double DEFAULT_LOW_ATTENDANCE_THRESHOLD = 75.0;

    private final StudentRepository repository;
    private final Map<String, Student> studentsById;

    public StudentService(StudentRepository repository) {
        if (repository == null) {
            throw new IllegalArgumentException("StudentRepository cannot be null.");
        }
        this.repository = repository;
        this.studentsById = new LinkedHashMap<>();
        reload();
    }

    public final void reload() {
        studentsById.clear();
        for (Student student : repository.loadAll()) {
            studentsById.put(student.getStudentId(), student);
        }
    }

    public void save() {
        repository.saveAll(getAllStudents());
    }

    public String describeStorage() {
        return repository.describeTarget();
    }

    public int seedSampleDataIfEmpty() {
        if (!studentsById.isEmpty()) {
            return 0;
        }
        List<Student> samples = SampleDataSeeder.createSampleStudents();
        for (Student student : samples) {
            studentsById.put(student.getStudentId(), student);
        }
        save();
        return samples.size();
    }

    public Student addStudent(String studentId, String name, int age) {
        Student student = new Student(studentId, name, age);
        if (studentsById.containsKey(student.getStudentId())) {
            throw new DuplicateStudentException(student.getStudentId());
        }
        studentsById.put(student.getStudentId(), student);
        save();
        return student;
    }

    public Student updateStudent(String studentId, String newName, int newAge) {
        Student student = getStudentById(studentId);
        String validatedName = InputValidator.validateName(newName);
        int validatedAge = InputValidator.validateAge(newAge);
        student.setName(validatedName);
        student.setAge(validatedAge);
        save();
        return student;
    }

    public Student addGrade(String studentId, String subject, double score, LocalDate recordedDate) {
        Student student = getStudentById(studentId);
        student.addGrade(subject, score, recordedDate);
        save();
        return student;
    }

    public Student addGrade(String studentId, double score) {
        Student student = getStudentById(studentId);
        student.addGrade(score);
        save();
        return student;
    }

    public Student recordAttendance(String studentId, LocalDate date, AttendanceStatus status, String note) {
        Student student = getStudentById(studentId);
        student.recordAttendance(date, status, note);
        save();
        return student;
    }

    public Student removeStudent(String studentId) {
        String normalizedId = InputValidator.normalizeAndValidateStudentId(studentId);
        Student removed = studentsById.remove(normalizedId);
        if (removed == null) {
            throw new StudentNotFoundException(normalizedId);
        }
        save();
        return removed;
    }

    public Student getStudentById(String studentId) {
        String normalizedId = InputValidator.normalizeAndValidateStudentId(studentId);
        Student student = studentsById.get(normalizedId);
        if (student == null) {
            throw new StudentNotFoundException(normalizedId);
        }
        return student;
    }

    public Optional<Student> findStudentById(String studentId) {
        if (studentId == null || studentId.isBlank()) {
            return Optional.empty();
        }
        String normalized = studentId.trim().toUpperCase(Locale.ROOT);
        return Optional.ofNullable(studentsById.get(normalized));
    }

    public List<Student> getAllStudents() {
        List<Student> list = new ArrayList<>(studentsById.values());
        list.sort(Comparator.comparing(Student::getStudentId));
        return list;
    }

    public int getStudentCount() {
        return studentsById.size();
    }

    public List<Student> searchStudents(String rawQuery) {
        if (rawQuery == null || rawQuery.isBlank()) {
            return getAllStudents();
        }
        String query = rawQuery.trim().toLowerCase(Locale.ROOT);
        List<Student> matches = new ArrayList<>();
        for (Student student : getAllStudents()) {
            if (student.getStudentId().toLowerCase(Locale.ROOT).contains(query)
                    || student.getName().toLowerCase(Locale.ROOT).contains(query)) {
                matches.add(student);
            }
        }
        return matches;
    }

    public ClassReport generateClassReport() {
        return generateClassReport(DEFAULT_LOW_ATTENDANCE_THRESHOLD);
    }

    public ClassReport generateClassReport(double lowAttendanceThreshold) {
        if (Double.isNaN(lowAttendanceThreshold)
                || lowAttendanceThreshold < 0.0
                || lowAttendanceThreshold > 100.0) {
            throw new ValidationException("Low attendance threshold must be between 0 and 100.");
        }

        List<Student> all = getAllStudents();
        int gradedCount = 0;
        double sumOfAverages = 0.0;
        Student topStudent = null;
        double topAverage = -1.0;

        int attendanceTrackedCount = 0;
        double sumOfAttendanceRates = 0.0;
        List<Student> lowAttendanceStudents = new ArrayList<>();

        for (Student student : all) {
            OptionalDouble avg = student.getAverageGrade();
            if (avg.isPresent()) {
                double value = avg.getAsDouble();
                gradedCount++;
                sumOfAverages += value;
                if (value > topAverage) {
                    topAverage = value;
                    topStudent = student;
                }
            }

            AttendanceSummary summary = student.getAttendanceSummary();
            OptionalDouble rate = summary.attendancePercentage();
            if (rate.isPresent()) {
                double percentage = rate.getAsDouble();
                attendanceTrackedCount++;
                sumOfAttendanceRates += percentage;
                if (percentage < lowAttendanceThreshold) {
                    lowAttendanceStudents.add(student);
                }
            }
        }

        OptionalDouble classAverage = gradedCount == 0
                ? OptionalDouble.empty()
                : OptionalDouble.of(sumOfAverages / gradedCount);

        OptionalDouble averageAttendance = attendanceTrackedCount == 0
                ? OptionalDouble.empty()
                : OptionalDouble.of(sumOfAttendanceRates / attendanceTrackedCount);

        return new ClassReport(
                all.size(),
                gradedCount,
                classAverage,
                Optional.ofNullable(topStudent),
                averageAttendance,
                lowAttendanceThreshold,
                lowAttendanceStudents);
    }
}
