package com.sms.repository;

import com.sms.exception.StorageException;
import com.sms.model.AttendanceStatus;
import com.sms.model.Student;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static com.sms.TestAssertions.assertDoubleEquals;
import static com.sms.TestAssertions.assertEquals;
import static com.sms.TestAssertions.assertThrows;
import static com.sms.TestAssertions.assertTrue;

public class CsvStudentRepositoryTest {

    public void testSaveAndLoadRoundTripWithSpecialCharacters() throws IOException {
        Path tempDir = Files.createTempDirectory("sms-repo-test-");
        Path csvPath = tempDir.resolve("students.csv");

        try {
            CsvStudentRepository repository = new CsvStudentRepository(csvPath);

            Student s1 = new Student("STU-3001", "Vance, Elena", 19);
            s1.addGrade("Data Structures, Part \"A\"", 91.25, LocalDate.of(2026, 9, 14));
            s1.recordAttendance(LocalDate.of(2026, 9, 14), AttendanceStatus.LATE, "Train delayed, \"line 2\"");

            Student s2 = new Student("STU-3002", "Marcus Chen", 20);

            repository.saveAll(List.of(s1, s2));
            List<Student> loaded = repository.loadAll();

            assertEquals(2, loaded.size(), "Two students should load back");

            Student loaded1 = loaded.get(0);
            assertEquals("STU-3001", loaded1.getStudentId(), "Student ID should round-trip");
            assertEquals("Vance, Elena", loaded1.getName(), "Comma in name should round-trip");
            assertEquals(1, loaded1.getGradeCount(), "Grade count should round-trip");
            assertEquals("Data Structures, Part \"A\"", loaded1.getGrades().get(0).subject(),
                    "Commas and quotes in subject should round-trip");
            assertDoubleEquals(91.25, loaded1.getGrades().get(0).score(), 0.001, "Score should round-trip");
            assertEquals("Train delayed, \"line 2\"", loaded1.getAttendanceRecords().get(0).note(),
                    "Commas and quotes in attendance note should round-trip");

            Student loaded2 = loaded.get(1);
            assertEquals("STU-3002", loaded2.getStudentId(), "Second student should round-trip");
            assertTrue(loaded2.getGrades().isEmpty(), "Empty grades should stay empty");
            assertTrue(loaded2.getAttendanceRecords().isEmpty(), "Empty attendance should stay empty");
        } finally {
            Files.deleteIfExists(csvPath);
            Files.deleteIfExists(tempDir);
        }
    }

    public void testMissingFileReturnsEmptyList() throws IOException {
        Path tempDir = Files.createTempDirectory("sms-missing-test-");
        Path missingPath = tempDir.resolve("does-not-exist.csv");
        try {
            CsvStudentRepository repository = new CsvStudentRepository(missingPath);
            assertTrue(repository.loadAll().isEmpty(), "Non-existent file should load as empty list");
        } finally {
            Files.deleteIfExists(tempDir);
        }
    }

    public void testMalformedCsvThrowsStorageException() throws IOException {
        Path tempDir = Files.createTempDirectory("sms-bad-csv-");
        Path badColumns = tempDir.resolve("bad-columns.csv");
        Path orphanGrade = tempDir.resolve("orphan-grade.csv");
        Path unclosedQuote = tempDir.resolve("unclosed-quote.csv");

        try {
            Files.writeString(badColumns, "record_type,student_id,field_1,field_2,field_3\nSTUDENT,STU-1001,OnlyThree\n",
                    StandardCharsets.UTF_8);
            assertThrows(StorageException.class, () -> new CsvStudentRepository(badColumns).loadAll(),
                    "Row with wrong column count must throw StorageException");

            Files.writeString(orphanGrade,
                    "record_type,student_id,field_1,field_2,field_3\nGRADE,STU-9999,Math,90,2026-09-14\n",
                    StandardCharsets.UTF_8);
            assertThrows(StorageException.class, () -> new CsvStudentRepository(orphanGrade).loadAll(),
                    "Grade referencing missing student must throw StorageException");

            Files.writeString(unclosedQuote,
                    "record_type,student_id,field_1,field_2,field_3\nSTUDENT,STU-1001,\"Unclosed,19,\n",
                    StandardCharsets.UTF_8);
            assertThrows(StorageException.class, () -> new CsvStudentRepository(unclosedQuote).loadAll(),
                    "Unclosed quote must throw StorageException");
        } finally {
            Files.deleteIfExists(badColumns);
            Files.deleteIfExists(orphanGrade);
            Files.deleteIfExists(unclosedQuote);
            Files.deleteIfExists(tempDir);
        }
    }

    public void testSampleCsvFixtureLoadsCleanly() {
        Path samplePath = Path.of("data", "sample-students.csv");
        assertTrue(Files.exists(samplePath), "data/sample-students.csv fixture should exist");
        CsvStudentRepository repository = new CsvStudentRepository(samplePath);
        List<Student> students = repository.loadAll();
        assertEquals(5, students.size(), "Sample CSV fixture should contain 5 synthetic students");
    }
}
