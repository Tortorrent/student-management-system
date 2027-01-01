package com.sms.repository;

import com.sms.model.Student;

import java.util.List;

/**
 * Persistence boundary for loading and saving student records.
 */
public interface StudentRepository {

    List<Student> loadAll();

    void saveAll(List<Student> students);

    String describeTarget();
}
