package com.sms.cli;

import com.sms.model.Student;
import com.sms.repository.InMemoryStudentRepository;
import com.sms.service.StudentService;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;

import static com.sms.TestAssertions.assertContains;
import static com.sms.TestAssertions.assertDoubleEquals;
import static com.sms.TestAssertions.assertEquals;

public class ConsoleUITest {

    public void testBadInputNeverCrashesAndRecoversCleanly() {
        StudentService service = new StudentService(new InMemoryStudentRepository());

        String scriptedInput = String.join("\n",
                "99",                 // invalid menu choice
                "1",                  // Add Student
                "bad id!",            // invalid ID format
                "STU-5001",           // valid ID
                "   ",                // blank name
                "Samira Khan",        // valid name
                "not-a-number",       // non-numeric age (formerly NumberFormatException crash)
                "200",                // out-of-range age
                "20",                 // valid age
                "2",                  // Record Grade
                "STU-5001",           // student ID
                "Algorithms",         // subject
                "ninety",             // non-numeric score
                "105",                // out-of-range score
                "92.5",               // valid score
                "2026-02-30",         // invalid calendar date
                "2026-09-14",         // valid date
                "3",                  // Record Attendance
                "STU-5001",           // student ID
                "2026-09-14",         // date
                "MAYBE",              // invalid status
                "L",                  // valid shorthand status (LATE)
                "Traffic delay",      // note
                "4",                  // View Student Profile
                "STU-5001",
                "9"                   // Save & Exit
        ) + "\n";

        String output = runScriptedSession(service, scriptedInput);

        assertContains(output, "[Error] Invalid menu option", "Should reject invalid menu choice");
        assertContains(output, "[Error] Age must be a whole number", "Should catch non-numeric age cleanly");
        assertContains(output, "[Error] Grade score must be a number", "Should catch non-numeric grade cleanly");
        assertContains(output, "[Error] Invalid date", "Should catch invalid calendar date cleanly");
        assertContains(output, "[Error] Unknown attendance status", "Should catch invalid attendance status");
        assertContains(output, "[OK] Added student STU-5001", "Should add student after recovery");
        assertContains(output, "Algorithms", "Profile view should include recorded subject");
        assertContains(output, "100.0%", "Profile view should show attendance rate");

        Student saved = service.getStudentById("STU-5001");
        assertEquals("Samira Khan", saved.getName(), "Student should be stored");
        assertDoubleEquals(92.5, saved.getAverageGrade().orElseThrow(), 0.001, "Grade should be recorded");
        assertEquals(1, saved.getAttendanceRecords().size(), "Attendance should be recorded");
    }

    public void testMissingStudentAndGracefulEofExit() {
        StudentService service = new StudentService(new InMemoryStudentRepository());

        String scriptedInput = String.join("\n",
                "2",          // Record Grade
                "STU-9999",   // missing student
                "3",          // Record Attendance
                "STU-9999",   // missing student
                "5"           // Display All (empty)
        ); // intentionally no exit choice to test EOF handling

        String output = runScriptedSession(service, scriptedInput);

        assertContains(output, "[Error] No student found with ID: STU-9999",
                "Missing student lookup should report clean error");
        assertContains(output, "No student records found.",
                "Display all on empty roster should print friendly message");
        assertContains(output, "Input stream closed. Exiting.",
                "EOF should exit cleanly without exception");
    }

    private String runScriptedSession(StudentService service, String input) {
        BufferedReader reader = new BufferedReader(new StringReader(input));
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        PrintStream out = new PrintStream(buffer, true, StandardCharsets.UTF_8);

        ConsoleUI ui = new ConsoleUI(service, reader, out);
        ui.run();

        return buffer.toString(StandardCharsets.UTF_8);
    }
}
