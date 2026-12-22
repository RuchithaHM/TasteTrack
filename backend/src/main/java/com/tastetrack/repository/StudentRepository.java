package com.tastetrack.repository;

import com.tastetrack.model.AccountStatus;
import com.tastetrack.model.Student;
import java.util.List;
import java.util.Optional;

public interface StudentRepository extends Repository<Student> {
    Optional<Student> findByStudentId(String studentId);

    List<Student> findByHostelId(String hostelId);

    List<Student> findByHostelIdAndStatus(String hostelId, AccountStatus status);
}
