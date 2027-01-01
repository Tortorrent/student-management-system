package com.sms.repository;

import com.sms.model.Student;

import java.util.ArrayList;
import java.util.List;

/**
 * Ephemeral in-memory repository used for unit tests and non-persistent sessions.
 */
public class InMemoryStudentRepository implements StudentRepository {

    private List<Student> storedStudents;

    public InMemoryStudentRepository() {
        this.storedStudents = new ArrayList<>();
    }

    public InMemoryStudentRepository(List<Student> initialStudents) {
        this.storedStudents = new ArrayList<>(initialStudents);
    }

    @Override
    public List<Student> loadAll() {
        return new ArrayList<>(storedStudents);
    }

    @Override
    public void saveAll(List<Student> students) {
        this.storedStudents = new ArrayList<>(students);
    }

    @Override
    public String describeTarget() {
        return "in-memory store";
    }
}
