package com.tastetrack.repository;

import com.tastetrack.model.ResidentRecord;
import java.util.List;
import java.util.Optional;

public interface ResidentRecordRepository extends Repository<ResidentRecord> {
    Optional<ResidentRecord> findByStudentId(String studentId);

    List<ResidentRecord> findByHostelId(String hostelId);
}
